"""Asynchronous HTTP client abstraction supporting httpx with stdlib fallback."""

import asyncio
import json
import logging
import ssl
import urllib.error
import urllib.parse
import urllib.request
from typing import Any, Dict, Optional, Tuple

logger = logging.getLogger("telegram_monitor.http")

# Check if httpx is available
try:
    import httpx
    HAS_HTTPX = True
except ImportError:
    HAS_HTTPX = False


class HttpResponse:
    """Standardized HTTP response wrapper."""

    def __init__(self, status_code: int, content: bytes, headers: Optional[Dict[str, str]] = None):
        self.status_code = status_code
        self.content = content
        self.headers = headers or {}
        self._text: Optional[str] = None
        self._json: Optional[Any] = None

    @property
    def text(self) -> str:
        if self._text is None:
            self._text = self.content.decode("utf-8", errors="replace")
        return self._text

    def json(self) -> Any:
        if self._json is None:
            self._json = json.loads(self.text)
        return self._json

    @property
    def is_success(self) -> bool:
        return 200 <= self.status_code < 300


class AsyncHttpClient:
    """Asynchronous HTTP client interface with connection pooling and timeouts."""

    def __init__(self, default_timeout: float = 10.0):
        self.default_timeout = default_timeout
        self._httpx_client: Optional[Any] = None

        if HAS_HTTPX:
            self._httpx_client = httpx.AsyncClient(
                timeout=httpx.Timeout(default_timeout),
                follow_redirects=True,
                limits=httpx.Limits(max_keepalive_connections=20, max_connections=50)
            )
            logger.debug("AsyncHttpClient initialized using httpx engine")
        else:
            logger.debug("AsyncHttpClient initialized using standard library asyncio engine")

    async def get(
        self,
        url: str,
        params: Optional[Dict[str, Any]] = None,
        headers: Optional[Dict[str, str]] = None,
        timeout: Optional[float] = None
    ) -> HttpResponse:
        """Send asynchronous GET request."""
        effective_timeout = timeout if timeout is not None else self.default_timeout

        if self._httpx_client is not None:
            res = await self._httpx_client.get(url, params=params, headers=headers, timeout=effective_timeout)
            return HttpResponse(
                status_code=res.status_code,
                content=res.content,
                headers=dict(res.headers)
            )
        else:
            return await asyncio.to_thread(self._sync_get, url, params, headers, effective_timeout)

    async def post(
        self,
        url: str,
        json_data: Optional[Dict[str, Any]] = None,
        data: Optional[bytes] = None,
        headers: Optional[Dict[str, str]] = None,
        timeout: Optional[float] = None
    ) -> HttpResponse:
        """Send asynchronous POST request."""
        effective_timeout = timeout if timeout is not None else self.default_timeout
        request_headers = dict(headers or {})

        if self._httpx_client is not None:
            res = await self._httpx_client.post(
                url,
                json=json_data,
                content=data,
                headers=request_headers,
                timeout=effective_timeout
            )
            return HttpResponse(
                status_code=res.status_code,
                content=res.content,
                headers=dict(res.headers)
            )
        else:
            return await asyncio.to_thread(
                self._sync_post, url, json_data, data, request_headers, effective_timeout
            )

    def _sync_get(
        self,
        url: str,
        params: Optional[Dict[str, Any]],
        headers: Optional[Dict[str, str]],
        timeout: float
    ) -> HttpResponse:
        if params:
            query = urllib.parse.urlencode(params)
            url = f"{url}?{query}" if "?" not in url else f"{url}&{query}"

        req = urllib.request.Request(url, headers=headers or {}, method="GET")
        return self._execute_sync(req, timeout)

    def _sync_post(
        self,
        url: str,
        json_data: Optional[Dict[str, Any]],
        data: Optional[bytes],
        headers: Dict[str, str],
        timeout: float
    ) -> HttpResponse:
        if json_data is not None:
            body = json.dumps(json_data).encode("utf-8")
            if "Content-Type" not in headers:
                headers["Content-Type"] = "application/json"
        elif data is not None:
            body = data
        else:
            body = b""

        req = urllib.request.Request(url, data=body, headers=headers, method="POST")
        return self._execute_sync(req, timeout)

    def _execute_sync(self, req: urllib.request.Request, timeout: float) -> HttpResponse:
        ctx = ssl.create_default_context()
        try:
            with urllib.request.urlopen(req, timeout=timeout, context=ctx) as response:
                content = response.read()
                resp_headers = {k: v for k, v in response.getheaders()}
                return HttpResponse(status_code=response.status, content=content, headers=resp_headers)
        except urllib.error.HTTPError as e:
            content = e.read() if hasattr(e, "read") else b""
            resp_headers = {k: v for k, v in e.headers.items()} if hasattr(e, "headers") else {}
            return HttpResponse(status_code=e.code, content=content, headers=resp_headers)

    async def close(self) -> None:
        """Close underlying client connections cleanly."""
        if self._httpx_client is not None:
            await self._httpx_client.aclose()
            self._httpx_client = None
