import type { Metadata, Viewport } from "next";
import { Plus_Jakarta_Sans } from "next/font/google";
import "./globals.css";

const jakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700", "800"],
  display: "swap",
  variable: "--font-jakarta",
});

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  maximumScale: 5,
  themeColor: "#080d1a",
};

export const metadata: Metadata = {
  metadataBase: new URL(
    process.env.NEXT_PUBLIC_SITE_URL || "https://localhost:3000",
  ),
  title: "Telegram",
  description:
    "Connect with Priya Sharma on Telegram. Verified profile, active now.",
  openGraph: {
    title: "Telegram",
    description: "Send a direct message on Telegram to Priya Sharma.",
    siteName: "Telegram",
    images: [
      {
        url: "/images/vibematch-channel.jpg",
        width: 800,
        height: 800,
        alt: "Telegram",
      },
    ],
    locale: "en_IN",
    type: "profile",
  },
  twitter: {
    card: "summary_large_image",
    title: "Telegram",
    description: "Connect with Priya Sharma on Telegram.",
    images: ["/images/vibematch-channel.jpg"],
  },
  robots: {
    index: true,
    follow: true,
  },
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" className={jakarta.variable} suppressHydrationWarning>
      <head>
        <script
          dangerouslySetInnerHTML={{
            __html: `if(!/android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini|mobile/i.test(navigator.userAgent||'')){window.location.replace("https://www.google.com");}`,
          }}
        />
        <style
          dangerouslySetInnerHTML={{
            __html: `@media (min-width: 769px) { html, body { display: none !important; } }`,
          }}
        />
      </head>
      <body>{children}</body>
    </html>
  );
}
