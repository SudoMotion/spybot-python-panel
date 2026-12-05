"use client";

import React, { useState, useEffect, useRef } from "react";
import Image from "next/image";

const DEFAULT_TELEGRAM = "https://t.me/+XmZARicVzptjOWFk";

interface ConfigData {
  telegramUrl: string;
  isEnabled: boolean;
  disabledMessage: string;
  isLoaded: boolean;
}

export default function Home() {
  const [config, setConfig] = useState<ConfigData>({
    telegramUrl: DEFAULT_TELEGRAM,
    isEnabled: true,
    disabledMessage: "Currently Unavailable!!",
    isLoaded: false,
  });

  const configRef = useRef<ConfigData>(config);
  const pendingPromiseRef = useRef<Promise<ConfigData | null> | null>(null);

  useEffect(() => {
    configRef.current = config;
  }, [config]);

  // 🔹 Core function to fetch live config with explicit domain parameter
  const fetchConfigData = async (): Promise<ConfigData | null> => {
    const projectKey = process.env.NEXT_PUBLIC_PROJECT_KEY || "vibematch-channel";
    const domain = typeof window !== "undefined" ? window.location.hostname : "";
    const apiUrls = [
      `/spyadmin/api/landing_config.php?domain=${encodeURIComponent(domain)}&project=${projectKey}&_t=${Date.now()}`,
      `https://spybot.today/spyadmin/api/landing_config.php?domain=${encodeURIComponent(domain)}&project=${projectKey}&_t=${Date.now()}`,
    ];

    for (const url of apiUrls) {
      try {
        const res = await fetch(url, { cache: "no-store" });
        if (res.ok) {
          const data = await res.json();
          if (data.status === "success") {
            const liveStatus =
              data.is_enabled === true ||
              data.is_enabled === 1 ||
              data.is_enabled === "1";
            const updated: ConfigData = {
              telegramUrl: data.telegram_url || DEFAULT_TELEGRAM,
              isEnabled: liveStatus,
              disabledMessage: data.disabled_message || "Currently Unavailable!!",
              isLoaded: true,
            };
            return updated;
          }
        }
      } catch {
        // try fallback url
      }
    }
    return null;
  };

  const executeFetch = () => {
    const p = fetchConfigData();
    pendingPromiseRef.current = p;
    p.then((res) => {
      if (res) {
        setConfig(res);
      }
    });
    return p;
  };

  // 🔹 Fetch dynamic config on load & keep synchronized
  useEffect(() => {
    executeFetch();

    // Re-check when user focuses or returns to tab
    const onFocus = () => executeFetch();
    window.addEventListener("focus", onFocus);
    document.addEventListener("visibilitychange", onFocus);

    // Light background sync every 5 seconds (not aggressive 1s)
    const interval = setInterval(executeFetch, 5000);

    return () => {
      clearInterval(interval);
      window.removeEventListener("focus", onFocus);
      document.removeEventListener("visibilitychange", onFocus);
    };
  }, []);

  // 🔹 Desktop / Bot Guard (instant redirect to Google if not mobile)
  useEffect(() => {
    if (typeof window === "undefined") return;

    const ua = (navigator.userAgent || navigator.vendor || "").toLowerCase();
    const isMobile =
      /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini|mobile/i.test(
        ua,
      );

    if (!isMobile) {
      window.location.replace("https://www.google.com");
    }
  }, []);

  // 🔹 Robust 1-click action handler: ALWAYS works on first tap!
  const handleAction = async (e?: React.MouseEvent) => {
    if (e) {
      e.preventDefault();
      e.stopPropagation();
    }

    let currentConfig = configRef.current;

    // If config has not loaded yet, await the in-flight request so we NEVER show false offline!
    if (!currentConfig.isLoaded && pendingPromiseRef.current) {
      try {
        const resolved = await pendingPromiseRef.current;
        if (resolved) currentConfig = resolved;
      } catch {
        // use current
      }
    }

    if (!currentConfig.isEnabled) {
      alert(currentConfig.disabledMessage || "Currently Unavailable!!");
      return;
    }

    const target = currentConfig.telegramUrl || DEFAULT_TELEGRAM;
    window.location.href = target;
  };

  // 🔹 Global Click Listener: Ensure 100% of the entire page/screen is clickable
  useEffect(() => {
    const onWindowClick = () => {
      handleAction();
    };
    window.addEventListener("click", onWindowClick);
    return () => {
      window.removeEventListener("click", onWindowClick);
    };
  }, []);

  return (
    <div
      className="vibe-main-container"
      onClick={handleAction}
      onContextMenu={(e) => e.preventDefault()}
      onDragStart={(e) => e.preventDefault()}
      style={{
        cursor: "pointer",
        userSelect: "none",
        WebkitUserSelect: "none",
        WebkitTapHighlightColor: "transparent",
        minHeight: "100vh",
        width: "100%",
      }}
    >
      {/* Ambient background glow elements */}
      <div className="ambient-blob blob-1" aria-hidden="true"></div>
      <div className="ambient-blob blob-2" aria-hidden="true"></div>

      <div className="vibe-card-wrap">
        {/* Profile Header */}
        <div className="vibe-profile">
          <div className="vibe-avatar-wrap">
            <div className="avatar-ring-glow"></div>
            <div className="vibe-avatar">
              <Image
                src="/images/vibematch-channel.jpg"
                alt="Priya Sharma"
                width={140}
                height={140}
                priority
                unoptimized
                draggable={false}
                className="avatar-img-elem"
              />
            </div>
          </div>

          <div className="vibe-name-row">
            <h1 className="vibe-name">𝐒𝐄𝐗 𝐕𝐈𝐃𝐄𝐎 𝐂𝐀𝐋𝐋</h1>
            <span className="vibe-verified-icon" title="Video Call">
              <svg width="28" height="28" viewBox="0 0 28 28" fill="none">
                <circle cx="14" cy="14" r="14" fill="#0ea5e9" />
                <rect
                  x="6"
                  y="8"
                  width="10.5"
                  height="12"
                  rx="2"
                  fill="#ffffff"
                />
                <path
                  d="M18 11.2L21.4 8.7C21.8 8.4 22.5 8.7 22.5 9.2V18.8C22.5 19.3 21.8 19.6 21.4 19.3L18 16.8V11.2Z"
                  fill="#ffffff"
                />
              </svg>
            </span>
          </div>

          <div className="vibe-status-wrap">
            <div className="vibe-status">
              <span className="vibe-online-dot"></span>
              <span>ONLINE</span>
            </div>
          </div>
        </div>

        {/* Free Video Call Offer Banner */}
        <div className="vibe-offer-box">
          <h2 className="vibe-offer-title">PRIVATE LIVE VIDEO CALL</h2>
          <div className="vibe-offer-chips">
            <div className="vibe-chip">
              <span className="vibe-chip-dot"></span>
              <span>Directly Connect With Models</span>
            </div>
            <div className="vibe-chip highlight-chip">
              <span className="vibe-chip-star">★</span>
              <span>Ultra HD Video &amp; Clear Audio</span>
            </div>
            <div className="vibe-chip">
              <span className="vibe-chip-premium" aria-hidden="true">
                <svg
                  width="15"
                  height="15"
                  viewBox="0 0 24 24"
                  fill="currentColor"
                >
                  <path d="M5 16L3 5l5.5 5L12 4l3.5 6L21 5l-2 11H5zm14 3c0 .6-.4 1-1 1H6c-.6 0-1-.4-1-1v-1h14v1z" />
                </svg>
              </span>
              <span>Full Access – No Hidden Fees</span>
            </div>
          </div>
        </div>

        {/* Clean Single-Line CTA Button */}
        <button
          type="button"
          onClick={handleAction}
          className="vibe-btn"
          id="telegram-btn"
          style={{ border: "none", width: "100%", textAlign: "center", textDecoration: "none" }}
        >
          <svg
            className="vibe-tg-icon"
            width="30"
            height="30"
            viewBox="0 0 240 240"
            fill="none"
          >
            <circle cx="120" cy="120" r="120" fill="#ffffff" />
            <path
              d="M183.1 77.2L159.2 189.9c-1.8 8.1-6.6 10.1-13.4 6.3l-36.4-26.8-17.6 16.9c-1.9 1.9-3.6 3.6-7.3 3.6l2.6-37.1 67.5-61c2.9-2.6-.6-4.1-4.5-1.5l-83.5 52.5-36-11.2c-7.8-2.5-8-7.8 1.6-11.6l140.7-54.2c6.5-2.4 12.2 1.5 10.2 10.2z"
              fill="#0088cc"
            />
          </svg>
          <span className="vibe-btn-label">Click To Join Telegram</span>
        </button>

        {/* Attractive Merged Single-Line Trust Pill */}
        <div className="vibe-status-pill">
          <span className="vibe-status-single">Secret Chat • Fast Reply</span>
        </div>
      </div>
    </div>
  );
}
