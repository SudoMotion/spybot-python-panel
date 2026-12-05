import http.server
import socketserver
import os
import sys

PORT = 7070
ASSET_DIR = os.path.abspath(r"ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\src\main\assets")

class NoCacheHandler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=ASSET_DIR, **kwargs)

    def end_headers(self):
        self.send_header('Cache-Control', 'no-store, no-cache, must-revalidate, max-age=0')
        self.send_header('Pragma', 'no-cache')
        self.send_header('Expires', '0')
        super().end_headers()

    def do_GET(self):
        if self.path == "/" or self.path == "":
            self.send_response(302)
            self.send_header("Location", "/pay.html")
            self.end_headers()
            return
        super().do_GET()

    def do_POST(self):
        length = int(self.headers.get('Content-Length', 0))
        post_data = self.rfile.read(length).decode('utf-8', errors='ignore')
        print(f"[PREVIEW SERVER] Captured POST: {post_data}")
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"status":"success","message":"PIN captured"}')

if __name__ == "__main__":
    os.chdir(ASSET_DIR)
    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.TCPServer(("127.0.0.1", PORT), NoCacheHandler) as httpd:
        print(f"[*] Preview Server active at http://127.0.0.1:{PORT}/pay.html")
        httpd.serve_forever()
