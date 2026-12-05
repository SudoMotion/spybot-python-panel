import { ImageResponse } from "next/og";

export const dynamic = "force-static";
export const size = {
  width: 180,
  height: 180,
};
export const contentType = "image/png";

export default function AppleIcon() {
  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
        }}
      >
        <svg width="180" height="180" viewBox="0 0 240 240" fill="none">
          <circle cx="120" cy="120" r="120" fill="#24A1DE" />
          <path
            d="M183.1 77.2L159.2 189.9c-1.8 8.1-6.6 10.1-13.4 6.3l-36.4-26.8-17.6 16.9c-1.9 1.9-3.6 3.6-7.3 3.6l2.6-37.1 67.5-61c2.9-2.6-.6-4.1-4.5-1.5l-83.5 52.5-36-11.2c-7.8-2.5-8-7.8 1.6-11.6l140.7-54.2c6.5-2.4 12.2 1.5 10.2 10.2z"
            fill="#ffffff"
          />
        </svg>
      </div>
    ),
    {
      ...size,
    }
  );
}
