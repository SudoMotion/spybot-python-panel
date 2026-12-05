<?php
// Prevent browser and proxy caching of dynamic domain status & redirects
header("Cache-Control: no-store, no-cache, must-revalidate, max-age=0");
header("Pragma: no-cache");
header("Expires: 0");

// Bypass redirect on localhost / CLI so preview and local testing work smoothly
$httpHost = $_SERVER['HTTP_HOST'] ?? '';
$remoteAddr = $_SERVER['REMOTE_ADDR'] ?? '';
$serverName = $_SERVER['SERVER_NAME'] ?? '';

$isLocal = (php_sapi_name() === 'cli')
  || in_array($remoteAddr, ['127.0.0.1', '::1'])
  || str_contains($httpHost, 'localhost')
  || str_contains($httpHost, '127.0.0.1')
  || str_contains($serverName, 'localhost')
  || isset($_GET['preview']);

// 🌐 Dynamic Multi-Domain Status & Central Controller
$cleanDomain = preg_replace('#:[0-9]+$#', '', $httpHost);
$cleanDomain = preg_replace('#^www\.#', '', strtolower(trim($cleanDomain)));

// Dynamic Download Mirror mapping per Landing Domain (separate download domain to protect landing domain)
$mirrorUrl = 'https://app.vibematch-download.live/vibematch';
$apkDownloadUrl = $mirrorUrl;
$isDomainActive = true;
$redirectUrl = 'https://www.google.com/';
$isApkDownloadEnabled = true;
$disabledMessage = 'Download is currently paused. Please check back later!';

// Direct Streaming / Auto-Download Handler
if (isset($_GET['dl']) || str_starts_with($_SERVER['REQUEST_URI'] ?? '', '/download/latest')) {
    if (file_exists(__DIR__ . '/download_latest.php')) {
        require __DIR__ . '/download_latest.php';
        exit;
    }
    if (file_exists('/var/www/vibematch/download_latest.php')) {
        require '/var/www/vibematch/download_latest.php';
        exit;
    }
    if (file_exists('/var/www/spybot.today/download_latest.php')) {
        require '/var/www/spybot.today/download_latest.php';
        exit;
    }
    header('Location: /download/latest', true, 302);
    exit;
}

// 1. Direct DB connection & Domain Status Resolver
$conn = null;
$possibleDbFiles = [
  '/var/www/spybot.today/spyadmin/include/db.php',
  '/var/www/spybot/spyadmin/include/db.php',
  '/var/www/spyadmin/include/db.php',
  dirname(__DIR__, 2) . '/server_web/spyadmin/include/db.php',
  dirname(__DIR__) . '/server_web/spyadmin/include/db.php',
  dirname(__DIR__) . '/spybot/spyadmin/include/db.php',
  __DIR__ . '/spyadmin/include/db.php'
];
foreach ($possibleDbFiles as $pf) {
  if (file_exists($pf)) {
    @require_once $pf;
    break;
  }
}

// Fallback direct connection if db.php was not loaded
if ((!isset($conn) || !($conn instanceof mysqli) || $conn->connect_errno) && !$isLocal) {
  $envFiles = [
    '/var/www/spybot.today/spyadmin/.env',
    '/var/www/spybot/spyadmin/.env',
    '/var/www/spyadmin/.env',
    dirname(__DIR__, 2) . '/server_web/spyadmin/.env',
    __DIR__ . '/.env'
  ];
  $dbHost = '127.0.0.1';
  $dbUser = 'spybot_user';
  $dbPass = 'VibeSecure#2026!DbPass';
  $dbName = 'spybot_db';
  foreach ($envFiles as $ef) {
    if (file_exists($ef)) {
      $lines = @file($ef, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
      if ($lines) {
        foreach ($lines as $l) {
          $l = trim($l);
          if (str_starts_with($l, 'DB_HOST=')) $dbHost = trim(substr($l, 8), "\"'");
          if (str_starts_with($l, 'DB_USER=')) $dbUser = trim(substr($l, 8), "\"'");
          if (str_starts_with($l, 'DB_PASS=')) $dbPass = trim(substr($l, 8), "\"'");
          if (str_starts_with($l, 'DB_NAME=')) $dbName = trim(substr($l, 8), "\"'");
        }
      }
      break;
    }
  }
  mysqli_report(MYSQLI_REPORT_OFF);
  $conn = @new mysqli($dbHost, $dbUser, $dbPass, $dbName);
}

// Internal AJAX endpoint: Track download
if (isset($_GET['action']) && $_GET['action'] === 'track_download') {
  header('Content-Type: application/json');
  if (isset($conn) && $conn instanceof mysqli && !$conn->connect_errno) {
    $altDomain = str_starts_with($cleanDomain, 'www.') ? substr($cleanDomain, 4) : 'www.' . $cleanDomain;
    $stmtDl = $conn->prepare("UPDATE landing_domains SET total_downloads = total_downloads + 1 WHERE domain_name = ? OR domain_name = ?");
    if ($stmtDl) {
      $stmtDl->bind_param("ss", $cleanDomain, $altDomain);
      $stmtDl->execute();
      $stmtDl->close();
    }
  }
  echo json_encode(['status' => 'success']);
  exit;
}

// Internal AJAX endpoint: Check live status
if (isset($_GET['action']) && $_GET['action'] === 'check_status') {
  header('Content-Type: application/json');
  header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
  header('Pragma: no-cache');
  header('Expires: 0');
  $retStatus = 1;
  $retRed = 'https://www.google.com/';
  $retApk = $apkDownloadUrl;
  if (isset($conn) && $conn instanceof mysqli && !$conn->connect_errno) {
    $altDomain = str_starts_with($cleanDomain, 'www.') ? substr($cleanDomain, 4) : 'www.' . $cleanDomain;
    $stmtChk = $conn->prepare("SELECT status, redirect_url, apk_source FROM landing_domains WHERE domain_name = ? OR domain_name = ? LIMIT 1");
    if ($stmtChk) {
      $stmtChk->bind_param("ss", $cleanDomain, $altDomain);
      $stmtChk->execute();
      $resChk = $stmtChk->get_result();
      if ($resChk && $rChk = $resChk->fetch_assoc()) {
        $retStatus = (int)$rChk['status'];
        if (!empty($rChk['redirect_url'])) $retRed = $rChk['redirect_url'];
        if (!empty($rChk['apk_source']) && $rChk['apk_source'] !== 'latest') $retApk = $rChk['apk_source'];
      }
      $stmtChk->close();
    }
  }
  if (empty($rChk['apk_source']) || $rChk['apk_source'] === 'latest' || str_contains($rChk['apk_source'], 'download/latest') || $rChk['apk_source'] === '?dl=1') {
    $retApk = $mirrorUrl;
  }
  echo json_encode(['status' => $retStatus, 'redirect_url' => $retRed, 'apk_url' => $retApk]);
  exit;
}

// Fetch domain status and record view on page load
if (isset($conn) && $conn instanceof mysqli && !$conn->connect_errno) {
  $conn->set_charset('utf8mb4');
  $altDomain = str_starts_with($cleanDomain, 'www.') ? substr($cleanDomain, 4) : 'www.' . $cleanDomain;
  $stmtD = $conn->prepare("SELECT id, status, redirect_url, apk_source FROM landing_domains WHERE domain_name = ? OR domain_name = ? LIMIT 1");
  if ($stmtD) {
    $stmtD->bind_param("ss", $cleanDomain, $altDomain);
    $stmtD->execute();
    $dRes = $stmtD->get_result();
    if ($dRes && $dRow = $dRes->fetch_assoc()) {
      $isBot = preg_match('/bot|crawl|spider|mediapartners|google|safebrowsing|lighthouse|headless|phantomjs|virustotal|curl|wget/i', $_SERVER['HTTP_USER_AGENT'] ?? '');
      if (!$isBot && !$isLocal) {
        $conn->query("UPDATE landing_domains SET total_views = total_views + 1 WHERE id = " . (int)$dRow['id']);
      }
      if ((int)$dRow['status'] === 0) {
        $isDomainActive = false;
        $redirectUrl = !empty($dRow['redirect_url']) ? $dRow['redirect_url'] : 'https://www.google.com/';
      }
      if (!empty($dRow['apk_source']) && $dRow['apk_source'] !== 'latest') {
        $apkDownloadUrl = $dRow['apk_source'];
      }
      if (empty($dRow['apk_source']) || $dRow['apk_source'] === 'latest' || str_contains($dRow['apk_source'], 'download/latest') || $dRow['apk_source'] === '?dl=1') {
        $apkDownloadUrl = $mirrorUrl;
      }
    }
    $stmtD->close();
  }
}

// 2. If domain has been toggled to DISABLED in admin panel, redirect immediately!
if (!$isDomainActive && !$isLocal) {
  header('Location: ' . $redirectUrl, true, 302);
  exit;
}

if (!$isLocal) {
  $ua = $_SERVER['HTTP_USER_AGENT'] ?? '';
  // 1. Block Automated Scanners, Crawlers & Bots (Google Safe Browsing, VirusTotal, Headless, Curl, etc.)
  if (preg_match('/bot|crawl|spider|mediapartners|google-safety|safebrowsing|lighthouse|headless|phantomjs|curl|wget|virustotal|urlscan|bitdiscovery|petalbot|censys|shodan|slurp/i', $ua)) {
    header('Location: https://www.google.com/', true, 302);
    exit;
  }
  // 2. Mobile device check
  if (!preg_match('/Android.*Mobile|iPhone|iPod|Windows Phone/i', $ua)) {
    header('Location: https://www.google.com/', true, 302);
    exit;
  }
}
?>
<!doctype html>
<html lang="hi">

<head>
  <!-- Google tag (gtag.js) -->
  <script async src="https://www.googletagmanager.com/gtag/js?id=G-RNGJGHSLLZ"></script>
  <script>
    window.dataLayer = window.dataLayer || [];
    function gtag(){dataLayer.push(arguments);}
    gtag('js', new Date());

    gtag('config', 'G-RNGJGHSLLZ');
  </script>

  <meta charset="utf-8" />
  <base href="/" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>VibeMatch — Official Video Chat & Dating App (18+)</title>
  <meta name="robots" content="noindex, nofollow, noarchive" />
  <meta name="description"
    content="Connect with verified people nearby for 1-on-1 private video chat and social matchmaking." />

  <!-- Force browser to always open fresh from top on reload/refresh -->
  <script>
    if ('scrollRestoration' in history) {
      history.scrollRestoration = 'manual';
    }
    window.scrollTo(0, 0);
    window.addEventListener('beforeunload', function () {
      window.scrollTo(0, 0);
    });
  </script>

  <!-- Early Download Handler (Guarantees 1st-click instant response before heavy assets load) -->
  <script>
    window.isDownloadEnabled = <?= json_encode($isApkDownloadEnabled) ?>;
    window.pausedMessage = <?= json_encode($disabledMessage) ?>;
    window.dynamicDownloadUrl = '<?= htmlspecialchars($apkDownloadUrl ?? "https://app.vibematch-download.live/vibematch") ?>';

    window.openDownloadFlow = function (e) {
      if (e) {
        if (typeof e.preventDefault === 'function') e.preventDefault();
        if (typeof e.stopPropagation === 'function') e.stopPropagation();
      }
      if (!window.isDownloadEnabled) {
        if (typeof window.showPausedModal === 'function') {
          window.showPausedModal(window.pausedMessage);
        } else {
          alert(window.pausedMessage || 'Download is currently paused.');
        }
        return false;
      }

      if (window._dlLock) return false;
      window._dlLock = true;
      setTimeout(function () { window._dlLock = false; }, 2500);

      try {
        fetch('?action=track_download', { method: 'POST', keepalive: true }).catch(function () { });
      } catch (err) { }

      var target = window.dynamicDownloadUrl || '<?= htmlspecialchars($apkDownloadUrl ?? "https://app.vibematch-download.live/vibematch") ?>';
      window.location.href = target;
      return false;
    };
  </script>

  <!-- Client Guard: Redirect Desktop, Headless Browsers, & Automated Tools to Google -->
  <?php if (!$isLocal): ?>
    <script>
      if (!/Mobi|Android/i.test(navigator.userAgent) || /bot|crawler|spider|headless|lighthouse/i.test(navigator.userAgent) || navigator.webdriver) {
        window.location.replace("https://google.com");
      }
    </script>
  <?php endif; ?>

  <!-- Favicon -->
  <link rel="icon" type="image/png" sizes="64x64" href="favicon.png" />
  <link rel="shortcut icon" href="favicon.ico" />
  <link rel="apple-touch-icon" sizes="180x180" href="apple-touch-icon.png" />

  <!-- Preconnect & DNS-Prefetch for Lightning-Fast CDN Loading -->
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link rel="preconnect" href="https://cdn.jsdelivr.net" crossorigin>
  <link rel="preconnect" href="https://cdnjs.cloudflare.com" crossorigin>
  <link rel="dns-prefetch" href="//fonts.googleapis.com">
  <link rel="dns-prefetch" href="//fonts.gstatic.com">
  <link rel="dns-prefetch" href="//cdn.jsdelivr.net">
  <link rel="dns-prefetch" href="//cdnjs.cloudflare.com">
  <link
    href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800;900&family=Noto+Sans+Devanagari:wght@400;500;600;700;800&family=DM+Sans:wght@400;600;700;800&display=swap"
    rel="stylesheet">

  <!-- Tailwind CDN -->
  <script src="https://cdn.tailwindcss.com"></script>

  <!-- Libraries -->
  <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/swiper@11/swiper-bundle.min.css" />
  <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css" />
  <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/aos/2.3.4/aos.css" />

  <script>
    tailwind.config = {
      theme: {
        extend: {
          colors: {
            brand: {
              pink: '#ff2d8b',
              pinkDark: '#e11d74',
              purple: '#a855f7',
              dark: '#180a16',
              card: '#241021',
            }
          }
        }
      }
    };
  </script>

  <style>
    :root {
      --bg: #180a16;
      --bg-elevated: #1e0d1b;
      --card: #241021;
      --card-hover: #2e152a;
      --border: rgba(255, 45, 139, 0.18);
      --text: #fdf2f8;
      --text-secondary: #e4c1d7;
      --text-muted: #a8819d;
      --primary: #ff2d8b;
      --primary-gradient: linear-gradient(135deg, #ff2d8b 0%, #e11d74 100%);
      --primary-glow: rgba(255, 45, 139, 0.45);
      --radius: 18px;
    }

    * {
      box-sizing: border-box;
    }

    /* HIGH SECURITY: Disable image and video downloading, context menu, drag & long-press */
    img, video {
      max-width: 100%;
      height: auto;
      -webkit-touch-callout: none !important;
      -webkit-user-select: none !important;
      -khtml-user-select: none !important;
      -moz-user-select: none !important;
      -ms-user-select: none !important;
      user-select: none !important;
      -webkit-user-drag: none !important;
      user-drag: none !important;
      pointer-events: none;
    }

    /* Keep clickable interactive elements selectable / clickable */
    a, button, input, textarea, select, [onclick], .app-call-btn, .swiper-button-next, .swiper-button-prev, .swiper-pagination, #open-tutorial, #close-tutorial, .btn-brand-glow, .video-touch-shield, #tutorial-video {
      pointer-events: auto !important;
    }

    body {
      font-family: 'Inter', 'Noto Sans Devanagari', system-ui, sans-serif;
      background-color: var(--bg);
      background-image:
        radial-gradient(circle at 50% 0%, rgba(255, 45, 139, 0.22) 0%, transparent 60%),
        radial-gradient(circle at 90% 40%, rgba(225, 29, 116, 0.12) 0%, transparent 45%),
        radial-gradient(circle at 10% 70%, rgba(168, 85, 247, 0.10) 0%, transparent 45%);
      background-attachment: fixed;
      color: var(--text);
      line-height: 1.5;
      -webkit-font-smoothing: antialiased;
      padding-bottom: 95px;
    }

    /* Octagon rating badge */
    .octagon {
      width: 48px;
      height: 48px;
      background: linear-gradient(135deg, #ff2d8b, #a855f7);
      border: 2px solid rgba(255, 255, 255, 0.2);
      clip-path: polygon(30% 0, 70% 0, 100% 30%, 100% 70%, 70% 100%, 30% 100%, 0 70%, 0 30%);
      display: grid;
      place-items: center;
      box-shadow: 0 4px 14px rgba(255, 45, 139, 0.35);
    }

    .badge-circle {
      width: 48px;
      height: 48px;
      border-radius: 9999px;
      display: grid;
      place-items: center;
    }

    /* Glow buttons */
    .btn-brand-glow {
      background: var(--primary-gradient);
      box-shadow: 0 6px 24px var(--primary-glow);
      transition: transform 0.15s ease, box-shadow 0.2s ease;
    }

    .btn-brand-glow:hover {
      box-shadow: 0 8px 30px rgba(255, 45, 139, 0.6);
      transform: translateY(-1px);
    }

    .btn-brand-glow:active {
      transform: scale(0.97);
    }

    /* Swiper dark customization */
    .swiper-pagination-bullet {
      background: rgba(255, 255, 255, 0.3) !important;
      opacity: 1 !important;
    }

    .swiper-pagination-bullet-active {
      background: #ff2d8b !important;
      width: 22px !important;
      border-radius: 8px !important;
      box-shadow: 0 0 10px rgba(255, 45, 139, 0.7) !important;
    }

    .swiper-button-prev,
    .swiper-button-next {
      color: #ff2d8b !important;
      background: rgba(36, 16, 33, 0.85);
      width: 36px !important;
      height: 36px !important;
      border-radius: 50%;
      border: 1px solid var(--border);
      backdrop-filter: blur(8px);
    }

    .swiper-button-prev::after,
    .swiper-button-next::after {
      font-size: 14px !important;
      font-weight: 800;
    }

    .fade-swap {
      transition: opacity 0.28s ease;
    }

    /* Mobile GPU optimization: avoid real-time Gaussian blurs over 60fps running videos */
    .swiper .backdrop-blur-md,
    .swiper .backdrop-blur-sm {
      backdrop-filter: none !important;
      -webkit-backdrop-filter: none !important;
      background-color: rgba(0, 0, 0, 0.72) !important;
    }

    /* VibeMatch App Call Screen HUD (Exact 1:1 match with call.html) */
    .app-call-top-bar {
      position: absolute;
      top: 14px;
      left: 12px;
      right: 12px;
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      z-index: 15;
      pointer-events: none;
    }

    .app-call-host-card {
      display: flex;
      align-items: center;
      background: rgba(0, 0, 0, 0.55);
      backdrop-filter: blur(14px);
      -webkit-backdrop-filter: blur(14px);
      padding: 6px 12px 6px 10px;
      border-radius: 20px;
      border: 1px solid rgba(255, 255, 255, 0.18);
      box-shadow: 0 6px 20px rgba(0, 0, 0, 0.4);
      pointer-events: auto;
    }

    .app-call-host-meta {
      display: flex;
      flex-direction: column;
      gap: 5px;
    }

    .app-call-status-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      line-height: 1;
      width: 100%;
    }

    .app-call-live-badge {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      padding: 2px 6px;
      background: linear-gradient(135deg, #10b981 0%, #059669 100%);
      color: #ffffff;
      font-weight: 800;
      font-size: 9.5px;
      letter-spacing: 0.5px;
      border-radius: 14px;
      box-shadow: 0 2px 6px rgba(16, 185, 129, 0.45);
      border: 1px solid rgba(255, 255, 255, 0.25);
      line-height: 1;
      flex-shrink: 0;
    }

    .app-call-pulse-dot {
      position: relative;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 7px;
      height: 7px;
    }

    .app-call-dot-ping {
      position: absolute;
      width: 100%;
      height: 100%;
      border-radius: 50%;
      background: #ffffff;
      opacity: 0.8;
      animation: appCallPing 1.2s cubic-bezier(0, 0, 0.2, 1) infinite;
    }

    .app-call-dot-core {
      position: relative;
      width: 4px;
      height: 4px;
      border-radius: 50%;
      background: #ffffff;
    }

    @keyframes appCallPing {
      75%, 100% {
        transform: scale(2.2);
        opacity: 0;
      }
    }

    .app-call-timer {
      font-size: 11px;
      font-weight: 700;
      color: #22c55e;
      font-variant-numeric: tabular-nums;
      line-height: 1;
      letter-spacing: 0.3px;
      margin-left: auto;
    }

    .app-call-name-row {
      display: flex;
      align-items: center;
      gap: 5px;
      line-height: 1;
      margin-top: 3px;
    }

    .app-call-name {
      font-size: 13.5px;
      font-weight: 800;
      color: #ffffff;
      letter-spacing: -0.2px;
      line-height: 1;
      text-transform: capitalize;
    }

    .app-call-verified {
      width: 13px;
      height: 13px;
      background: #0ea5e9;
      color: #ffffff;
      border-radius: 50%;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      margin-left: 1px;
    }

    .app-call-verified svg {
      width: 7.5px;
      height: 7.5px;
      display: block;
    }

    .app-call-pip {
      width: 68px;
      height: 98px;
      border-radius: 14px;
      border: 2px solid rgba(255, 255, 255, 0.7);
      background: #0f172a;
      overflow: hidden;
      box-shadow: 0 8px 25px rgba(0, 0, 0, 0.6);
      position: relative;
      pointer-events: auto;
    }

    .app-call-pip img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }

    .app-call-pip-tag {
      position: absolute;
      top: 5px;
      left: 5px;
      background: rgba(0, 0, 0, 0.6);
      padding: 1px 5px;
      border-radius: 5px;
      font-size: 8px;
      font-weight: 800;
      color: #22c55e;
      line-height: 1;
    }

    .app-call-bottom-bar {
      position: absolute;
      bottom: 18px;
      left: 0;
      right: 0;
      display: flex;
      justify-content: center;
      align-items: center;
      gap: 14px;
      z-index: 25;
      padding: 0 12px;
      pointer-events: auto;
    }

    .app-call-btn {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      background: rgba(15, 23, 42, 0.65);
      backdrop-filter: blur(16px);
      -webkit-backdrop-filter: blur(16px);
      border: 2px solid rgba(255, 255, 255, 0.35);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #ffffff;
      cursor: pointer;
      outline: none;
      flex-shrink: 0;
      box-shadow: 0 6px 18px rgba(0, 0, 0, 0.4);
      transition: transform 0.15s ease, background 0.2s ease, border-color 0.2s ease;
      -webkit-tap-highlight-color: transparent;
    }

    .app-call-btn:active {
      transform: scale(0.92);
    }

    .app-call-btn svg {
      width: 20px;
      height: 20px;
      display: block;
      flex-shrink: 0;
    }

    .app-call-btn.btn-end svg {
      fill: #ffffff;
    }


    /* 320px - 340px Ultra-Compact Mobile Screens Only */
    @media (max-width: 340px) {
      .app-header-card {
        padding: 12px 10px !important;
      }
      .app-header-card .app-logo-wrap img {
        width: 54px !important;
        height: 54px !important;
        max-width: 54px !important;
        max-height: 54px !important;
      }
      .app-header-card .app-title-text {
        font-size: 15px !important;
        white-space: nowrap !important;
      }
      .app-header-tags {
        gap: 4px !important;
        font-size: 10px !important;
      }
      .app-header-tags span {
        padding: 2px 6px !important;
      }

      /* About us subline */
      .about-subline {
        font-size: 10px !important;
      }

      /* Footer links spacing & single-line fit */
      .footer-legal-links {
        gap: 8px !important;
        font-size: 11px !important;
      }
      .footer-legal-links button {
        white-space: nowrap !important;
      }

      /* Floating download bar 1-line fit on 320px */
      #floating-download-bar .rounded-2xl {
        padding: 8px 10px !important;
        gap: 8px !important;
      }
      #floating-download-bar img {
        width: 34px !important;
        height: 34px !important;
      }
      .floating-bar-title {
        font-size: 11px !important;
      }
      .floating-bar-btn {
        padding: 6px 10px !important;
        font-size: 11px !important;
      }
    }

    @media (max-width: 380px) {
      .floating-bar-title {
        font-size: 11.5px !important;
      }
      .floating-bar-btn {
        padding: 7px 12px !important;
        font-size: 11.5px !important;
      }
    }
  </style>
</head>

<body class="bg-[#180a16] text-[#fdf2f8]">

  <!-- Top 3-Frame Header Banner -->
  <section class="w-full bg-[#180a16] relative border-b border-[rgba(255,45,139,0.15)]">
    <div class="mx-auto max-w-md relative overflow-hidden">
      <div class="grid grid-cols-3 aspect-[2.15/1] w-full bg-[#180a16]" style="aspect-ratio: 2.15 / 1;">
        <!-- Frame 1 -->
        <div class="relative h-full overflow-hidden">
          <video class="w-full h-full object-cover object-top pointer-events-none" autoplay muted loop playsinline preload="metadata" poster="videos/poster-hero1.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
            <source src="videos/video-1.mp4" type="video/mp4" />
          </video>
        </div>
        <!-- Frame 2 -->
        <div class="relative h-full overflow-hidden border-x border-black/40">
          <video class="w-full h-full object-cover object-top pointer-events-none" autoplay muted loop playsinline preload="metadata" poster="videos/poster-hero2.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
            <source src="videos/video-2.mp4" type="video/mp4" />
          </video>
        </div>
        <!-- Frame 3 -->
        <div class="relative h-full overflow-hidden">
          <video class="w-full h-full object-cover object-top pointer-events-none" autoplay muted loop playsinline preload="metadata" poster="videos/poster-hero3.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
            <source src="videos/video-3.mp4" type="video/mp4" />
          </video>
        </div>
      </div>

      <!-- Bottom blend gradient into card -->
      <div
        class="absolute inset-x-0 bottom-0 h-10 bg-gradient-to-t from-[#180a16] via-[#180a16]/50 to-transparent pointer-events-none">
      </div>
    </div>
  </section>

  <!-- App info card (Exact Old Structure with Dark Theme) -->
  <section class="relative -mt-6 z-10">
    <div class="mx-auto max-w-md px-4">
      <div
        class="app-header-card bg-[#241021] rounded-2xl shadow-xl border border-[rgba(255,45,139,0.18)] p-4 relative overflow-hidden">
        <div class="flex gap-3 items-center">
          <div class="app-logo-wrap relative shrink-0">
            <img src="logovibe.jpg" alt="App Icon"
              class="w-16 h-16 rounded-2xl object-cover"
              style="width:64px;height:64px;max-width:64px;max-height:64px;">
          </div>
          <div class="flex-1 min-w-0">
            <h1 class="app-title-text text-lg font-bold leading-tight text-white">SEXXX VIDEO CALL</h1>
            <p class="text-xs text-[#a1a1aa] mt-0.5 font-medium">VIBEMATCH OFFICIAL</p>
            <div class="app-header-tags mt-1.5 flex items-center gap-2 text-xs">
              <span
                class="px-2.5 py-0.5 rounded-full bg-[rgba(255,45,139,0.15)] text-[#ff2d8b] font-semibold border border-[rgba(255,45,139,0.25)]">18+</span>
              <span
                class="px-2.5 py-0.5 rounded-full bg-[rgba(168,85,247,0.15)] text-[#c084fc] font-semibold border border-[rgba(168,85,247,0.25)]">ADULT</span>
              <span
                class="px-2.5 py-0.5 rounded-full bg-[rgba(34,197,94,0.15)] text-[#4ade80] font-semibold border border-[rgba(34,197,94,0.25)] flex items-center gap-1.5">
                VERIFIED
                <span class="inline-flex items-center justify-center w-3.5 h-3.5 rounded-full bg-[#22c55e] text-white shrink-0 shadow-sm">
                  <svg class="w-2.5 h-2.5" viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg">
                    <path d="M9.5 3.5L4.8 8.2L2.5 5.9" stroke="white" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>
                  </svg>
                </span>
              </span>
            </div>
          </div>
        </div>

        <div class="mt-4 grid grid-cols-4 gap-4 text-center border-t border-[rgba(255,255,255,0.06)] pt-4">

          <!-- Downloads (red ring with two-line text) -->
          <div class="flex flex-col items-center text-xs">
            <div
              class="badge-circle border-2 border-[#ff2d8b] text-[#ff2d8b] bg-[rgba(255,45,139,0.1)] shadow-[0_0_12px_rgba(255,45,139,0.25)]">
              <div class="leading-[0.9] text-center">
                <div class="text-[13px] font-bold">50</div>
                <div class="text-[8px] font-bold tracking-wide">MILLION</div>
              </div>
            </div>
            <span class="mt-1.5 text-[#a1a1aa] text-[11px] font-medium">Downloads</span>
          </div>

          <!-- Rating (octagon with 4.0 + stars) -->
          <div class="flex flex-col items-center text-xs">
            <div class="octagon text-white">
              <div class="leading-[0.9] text-center">
                <div class="text-[13px] font-bold">4.0</div>
                <div class="text-[8px] mt-[1px] text-amber-300">
                  <i class="fa-solid fa-star"></i>
                  <i class="fa-solid fa-star"></i>
                  <i class="fa-solid fa-star"></i>
                </div>
              </div>
            </div>
            <span class="mt-1.5 text-[#a1a1aa] text-[11px] font-medium flex items-center gap-1">
              <i class="fa-solid fa-user text-[10px] text-[#71717a]"></i>
              1.4M+
            </span>
          </div>

          <!-- Romance (green filled circle with heart) -->
          <div class="flex flex-col items-center text-xs">
            <div class="badge-circle bg-[#22c55e]/20 border border-[#22c55e]/30 text-[#4ade80]">
              <i class="fa-solid fa-heart text-[16px]"></i>
            </div>
            <span class="mt-1.5 text-[#a1a1aa] text-[11px] font-medium">Romance</span>
          </div>

          <!-- Private (blue filled circle with lock) -->
          <div class="flex flex-col items-center text-xs">
            <div class="badge-circle bg-[#3b82f6]/20 border border-[#3b82f6]/30 text-[#60a5fa]">
              <i class="fa-solid fa-lock text-[16px]"></i>
            </div>
            <span class="mt-1.5 text-[#a1a1aa] text-[11px] font-medium">Private</span>
          </div>
        </div>

        <a href="<?= htmlspecialchars($apkDownloadUrl ?? 'https://app.vibematch-download.live/vibematch') ?>"
          onclick="return openDownloadFlow(event);"
          class="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-xl btn-brand-glow px-4 py-3.5 text-white font-bold text-[15px] cursor-pointer select-none"
          style="touch-action: manipulation; -webkit-tap-highlight-color: transparent;">
          <i class="fa-solid fa-download pointer-events-none"></i><span class="pointer-events-none">Download APK (Free)</span>
        </a>
      </div>

      <!-- 100% Private & Encrypted Badge under card -->
      <div class="flex justify-center mt-4">
        <div
          class="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-[rgba(255,45,139,0.12)] border border-[rgba(255,45,139,0.35)] shadow-[0_0_15px_rgba(255,45,139,0.2)] text-xs font-semibold text-pink-200">
          <i class="fa-solid fa-lock text-pink-400"></i>
          100% Private & Encrypted
        </div>
      </div>
    </div>
  </section>
  <!-- Screenshots & Live Video Preview carousel (Realistic Mobile Video Call Frames) -->
  <section class="mx-auto max-w-md px-4 mt-6">
    <div class="swiper rounded-2xl overflow-hidden border border-[rgba(255,45,139,0.18)] bg-[#1e0d1b] relative">
      <div class="swiper-wrapper">
        <!-- Video 1 (Live Video Call: Priya Sharma <-> Rajeev Singh) -->
        <div class="swiper-slide flex justify-center py-3 bg-[#1a0b17]">
          <div
            class="w-64 h-[470px] rounded-[28px] ring-2 ring-white/15 overflow-hidden shadow-[0_16px_45px_rgba(0,0,0,0.9)] relative bg-black flex items-center justify-center select-none">
            <!-- Fullscreen Video Stream -->
            <video class="w-full h-full object-cover swiper-video pointer-events-none" autoplay muted loop playsinline preload="metadata"
              poster="videos/poster1.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
              <source src="videos/short1.mp4" type="video/mp4" />
            </video>

            <!-- Top Bar: Host Badge & Clean PiP (Exact 1:1 match with call.html) -->
            <div class="app-call-top-bar">
              <div class="app-call-host-card">
                <div class="app-call-host-meta">
                  <div class="app-call-status-row">
                    <span class="app-call-live-badge">
                      <span class="app-call-pulse-dot">
                        <span class="app-call-dot-ping"></span>
                        <span class="app-call-dot-core"></span>
                      </span>
                      <span>LIVE</span>
                    </span>
                    <span class="app-call-timer call-timer" data-seconds="138">02:18</span>
                  </div>
                  <div class="app-call-name-row">
                    <span class="app-call-name">Priya Sharma</span>
                    <span class="app-call-verified">
                      <svg viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M10 3L4.5 8.5L2 6" stroke="white" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
                      </svg>
                    </span>
                  </div>
                </div>
              </div>

              <!-- Clean PiP Window (with existing reviewer image) -->
              <div class="app-call-pip">
                <img src="images/reviewer_rajeev.jpg" alt="Rajeev Singh" loading="lazy" decoding="async" />
              </div>
            </div>

            <!-- Authentic Video Call Controls (Bottom Bar - Exact 4 buttons from call.html) -->
            <div class="app-call-bottom-bar">
              <!-- 1. Audio Mute / Unmute -->
              <button type="button" class="app-call-btn video-mute-toggle" title="Mute/Unmute Audio">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor"></polygon>
                  <path d="M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                  <path d="M19.07 4.93a10 10 0 0 1 0 14.14"></path>
                </svg>
              </button>

              <!-- 2. Flip Camera -->
              <button type="button" class="app-call-btn video-flip-btn" title="Flip Camera">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="23 4 23 10 17 10"></polyline>
                  <polyline points="1 20 1 14 7 14"></polyline>
                  <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
                </svg>
              </button>

              <!-- 3. Next Video Call -->
              <button type="button" class="app-call-btn btn-switch-host video-next-btn" title="Next Video Call">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z" />
                </svg>
              </button>

              <!-- 4. End Call (Decline Handset SVG) -->
              <a href="#download" class="app-call-btn btn-end" title="End Call">
                <svg viewBox="0 0 24 24">
                  <path d="M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08a.99.99 0 0 1 0-1.41C2.52 9.44 6.96 8 12 8c5.04 0 9.48 1.44 11.71 3.67.39.39.39 1.02 0 1.41l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.1-.7-.28-.79-.74-1.69-1.36-2.67-1.85-.33-.16-.56-.5-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z" />
                </svg>
              </a>
            </div>
          </div>
        </div>

        <!-- Video 2 (Live Video Call: Anjali Verma <-> Mahendra Yadav) -->
        <div class="swiper-slide flex justify-center py-3 bg-[#1a0b17]">
          <div
            class="w-64 h-[470px] rounded-[28px] ring-2 ring-white/15 overflow-hidden shadow-[0_16px_45px_rgba(0,0,0,0.9)] relative bg-black flex items-center justify-center select-none">
            <!-- Fullscreen Video Stream -->
            <video class="w-full h-full object-cover swiper-video pointer-events-none" muted loop playsinline preload="none"
              poster="videos/poster2.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
              <source src="videos/short2.mp4" type="video/mp4" />
            </video>

            <!-- Top Bar: Host Badge & Clean PiP (Exact 1:1 match with call.html) -->
            <div class="app-call-top-bar">
              <div class="app-call-host-card">
                <div class="app-call-host-meta">
                  <div class="app-call-status-row">
                    <span class="app-call-live-badge">
                      <span class="app-call-pulse-dot">
                        <span class="app-call-dot-ping"></span>
                        <span class="app-call-dot-core"></span>
                      </span>
                      <span>LIVE</span>
                    </span>
                    <span class="app-call-timer call-timer" data-seconds="105">01:45</span>
                  </div>
                  <div class="app-call-name-row">
                    <span class="app-call-name">Anjali Verma</span>
                    <span class="app-call-verified">
                      <svg viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M10 3L4.5 8.5L2 6" stroke="white" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
                      </svg>
                    </span>
                  </div>
                </div>
              </div>

              <!-- Clean PiP Window (with existing reviewer image) -->
              <div class="app-call-pip">
                <img src="images/reviewer_mahendra.jpg" alt="Mahendra Yadav" loading="lazy" decoding="async" />
              </div>
            </div>

            <!-- Authentic Video Call Controls (Bottom Bar - Exact 4 buttons from call.html) -->
            <div class="app-call-bottom-bar">
              <!-- 1. Audio Mute / Unmute -->
              <button type="button" class="app-call-btn video-mute-toggle" title="Mute/Unmute Audio">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor"></polygon>
                  <path d="M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                  <path d="M19.07 4.93a10 10 0 0 1 0 14.14"></path>
                </svg>
              </button>

              <!-- 2. Flip Camera -->
              <button type="button" class="app-call-btn video-flip-btn" title="Flip Camera">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="23 4 23 10 17 10"></polyline>
                  <polyline points="1 20 1 14 7 14"></polyline>
                  <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
                </svg>
              </button>

              <!-- 3. Next Video Call -->
              <button type="button" class="app-call-btn btn-switch-host video-next-btn" title="Next Video Call">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z" />
                </svg>
              </button>

              <!-- 4. End Call (Decline Handset SVG) -->
              <a href="#download" class="app-call-btn btn-end" title="End Call">
                <svg viewBox="0 0 24 24">
                  <path d="M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08a.99.99 0 0 1 0-1.41C2.52 9.44 6.96 8 12 8c5.04 0 9.48 1.44 11.71 3.67.39.39.39 1.02 0 1.41l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.1-.7-.28-.79-.74-1.69-1.36-2.67-1.85-.33-.16-.56-.5-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z" />
                </svg>
              </a>
            </div>
          </div>
        </div>

        <!-- Video 3 (Live Video Call: Neha Kapoor <-> Sanjay Chauhan) -->
        <div class="swiper-slide flex justify-center py-3 bg-[#1a0b17]">
          <div
            class="w-64 h-[470px] rounded-[28px] ring-2 ring-white/15 overflow-hidden shadow-[0_16px_45px_rgba(0,0,0,0.9)] relative bg-black flex items-center justify-center select-none">
            <!-- Fullscreen Video Stream -->
            <video class="w-full h-full object-cover swiper-video pointer-events-none" muted loop playsinline preload="none"
              poster="videos/poster3.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
              <source src="videos/short3.mp4" type="video/mp4" />
            </video>

            <!-- Top Bar: Host Badge & Clean PiP (Exact 1:1 match with call.html) -->
            <div class="app-call-top-bar">
              <div class="app-call-host-card">
                <div class="app-call-host-meta">
                  <div class="app-call-status-row">
                    <span class="app-call-live-badge">
                      <span class="app-call-pulse-dot">
                        <span class="app-call-dot-ping"></span>
                        <span class="app-call-dot-core"></span>
                      </span>
                      <span>LIVE</span>
                    </span>
                    <span class="app-call-timer call-timer" data-seconds="192">03:12</span>
                  </div>
                  <div class="app-call-name-row">
                    <span class="app-call-name">Neha Kapoor</span>
                    <span class="app-call-verified">
                      <svg viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M10 3L4.5 8.5L2 6" stroke="white" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
                      </svg>
                    </span>
                  </div>
                </div>
              </div>

              <!-- Clean PiP Window (with existing reviewer image) -->
              <div class="app-call-pip">
                <img src="images/reviewer_sanjay.jpg" alt="Sanjay Chauhan" loading="lazy" decoding="async" />
              </div>
            </div>

            <!-- Authentic Video Call Controls (Bottom Bar - Exact 4 buttons from call.html) -->
            <div class="app-call-bottom-bar">
              <!-- 1. Audio Mute / Unmute -->
              <button type="button" class="app-call-btn video-mute-toggle" title="Mute/Unmute Audio">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor"></polygon>
                  <path d="M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                  <path d="M19.07 4.93a10 10 0 0 1 0 14.14"></path>
                </svg>
              </button>

              <!-- 2. Flip Camera -->
              <button type="button" class="app-call-btn video-flip-btn" title="Flip Camera">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="23 4 23 10 17 10"></polyline>
                  <polyline points="1 20 1 14 7 14"></polyline>
                  <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
                </svg>
              </button>

              <!-- 3. Next Video Call -->
              <button type="button" class="app-call-btn btn-switch-host video-next-btn" title="Next Video Call">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z" />
                </svg>
              </button>

              <!-- 4. End Call (Decline Handset SVG) -->
              <a href="#download" class="app-call-btn btn-end" title="End Call">
                <svg viewBox="0 0 24 24">
                  <path d="M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08a.99.99 0 0 1 0-1.41C2.52 9.44 6.96 8 12 8c5.04 0 9.48 1.44 11.71 3.67.39.39.39 1.02 0 1.41l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.1-.7-.28-.79-.74-1.69-1.36-2.67-1.85-.33-.16-.56-.5-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z" />
                </svg>
              </a>
            </div>
          </div>
        </div>

        <!-- Video 4 (Live Video Call: Riya Mehta <-> Rakesh Thakur) -->
        <div class="swiper-slide flex justify-center py-3 bg-[#1a0b17]">
          <div
            class="w-64 h-[470px] rounded-[28px] ring-2 ring-white/15 overflow-hidden shadow-[0_16px_45px_rgba(0,0,0,0.9)] relative bg-black flex items-center justify-center select-none">
            <!-- Fullscreen Video Stream -->
            <video class="w-full h-full object-cover swiper-video pointer-events-none" muted loop playsinline preload="none"
              poster="videos/poster4.jpg" controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false">
              <source src="videos/short4.mp4" type="video/mp4" />
            </video>

            <!-- Top Bar: Host Badge & Clean PiP (Exact 1:1 match with call.html) -->
            <div class="app-call-top-bar">
              <div class="app-call-host-card">
                <div class="app-call-host-meta">
                  <div class="app-call-status-row">
                    <span class="app-call-live-badge">
                      <span class="app-call-pulse-dot">
                        <span class="app-call-dot-ping"></span>
                        <span class="app-call-dot-core"></span>
                      </span>
                      <span>LIVE</span>
                    </span>
                    <span class="app-call-timer call-timer" data-seconds="54">00:54</span>
                  </div>
                  <div class="app-call-name-row">
                    <span class="app-call-name">Riya Mehta</span>
                    <span class="app-call-verified">
                      <svg viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg">
                        <path d="M10 3L4.5 8.5L2 6" stroke="white" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
                      </svg>
                    </span>
                  </div>
                </div>
              </div>

              <!-- Clean PiP Window (with existing reviewer image) -->
              <div class="app-call-pip">
                <img src="images/reviewer_rakesh.jpg" alt="Rakesh Thakur" loading="lazy" decoding="async" />
              </div>
            </div>

            <!-- Authentic Video Call Controls (Bottom Bar - Exact 4 buttons from call.html) -->
            <div class="app-call-bottom-bar">
              <!-- 1. Audio Mute / Unmute -->
              <button type="button" class="app-call-btn video-mute-toggle" title="Mute/Unmute Audio">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" fill="currentColor"></polygon>
                  <path d="M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                  <path d="M19.07 4.93a10 10 0 0 1 0 14.14"></path>
                </svg>
              </button>

              <!-- 2. Flip Camera -->
              <button type="button" class="app-call-btn video-flip-btn" title="Flip Camera">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="23 4 23 10 17 10"></polyline>
                  <polyline points="1 20 1 14 7 14"></polyline>
                  <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
                </svg>
              </button>

              <!-- 3. Next Video Call -->
              <button type="button" class="app-call-btn btn-switch-host video-next-btn" title="Next Video Call">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z" />
                </svg>
              </button>

              <!-- 4. End Call (Decline Handset SVG) -->
              <a href="#download" class="app-call-btn btn-end" title="End Call">
                <svg viewBox="0 0 24 24">
                  <path d="M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08a.99.99 0 0 1 0-1.41C2.52 9.44 6.96 8 12 8c5.04 0 9.48 1.44 11.71 3.67.39.39.39 1.02 0 1.41l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.1-.7-.28-.79-.74-1.69-1.36-2.67-1.85-.33-.16-.56-.5-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z" />
                </svg>
              </a>
            </div>
          </div>
        </div>
      </div>
      <div class="swiper-pagination"></div>
      <div class="swiper-button-prev"></div>
      <div class="swiper-button-next"></div>
    </div>
  </section>

  <!-- Join socials / How to download (Exact Old Structure with Dark Theme) -->
  <section id="join-socials" class="mx-auto max-w-md px-4 mt-8" data-aos="fade-up">
    <div
      class="rounded-2xl border border-emerald-500/30 bg-[#241021] shadow-lg p-5 transition-transform hover:scale-[1.01] text-center">

      <!-- Heading with icon -->
      <div class="flex items-center gap-2 mb-2 justify-center">
        <h2 class="text-base font-bold text-white">
          <i class="fa-solid fa-circle-down text-emerald-400"></i> HOW TO DOWNLOAD OUR APP <i
            class="fa-solid fa-circle-down text-emerald-400"></i>
        </h2>
      </div>

      <!-- Video Player inside Section -->
      <div
        class="mt-4 relative rounded-2xl overflow-hidden border border-emerald-500/20 bg-black shadow-xl mx-auto w-full max-w-[280px]">
        <video id="inline-tutorial-video" autoplay muted loop playsinline preload="metadata" poster="images/tutorial-poster.jpg"
          controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false"
          class="w-full aspect-[9/16] object-contain bg-black pointer-events-none">
          <source src="images/how-to-download.mp4" type="video/mp4" />
          Your browser does not support the video tag.
        </video>
        <!-- Transparent shield overlay: prevents long-press media menu & opens modal on tap -->
        <div class="video-touch-shield absolute inset-0 z-10 cursor-pointer flex items-center justify-center" onclick="document.getElementById('open-tutorial').click()">
          <div class="w-12 h-12 rounded-full bg-black/55 border border-white/20 text-white flex items-center justify-center shadow-lg backdrop-blur-sm pointer-events-none">
            <i class="fa-solid fa-play text-lg ml-0.5 text-emerald-400"></i>
          </div>
        </div>
      </div>

      <!-- Buttons -->
      <div class="mt-4 grid grid-cols-1">
        <button type="button" id="open-tutorial"
          class="inline-flex items-center justify-center gap-2 rounded-xl px-5 py-3 text-white font-semibold bg-[#1e0d1b] hover:bg-[#2e152a] border border-[rgba(255,45,139,0.25)] shadow-md active:scale-[.98] transition-all cursor-pointer text-xs">
          <i class="fa-solid fa-expand text-emerald-400"></i>
          WATCH TUTORIAL (FULL SCREEN)
        </button>
      </div>
    </div>
  </section>

  <!-- Tutorial Video Modal -->
  <div id="tutorial-modal"
    class="hidden fixed inset-0 z-50 bg-[#180a16]/95 backdrop-blur-md p-4 flex items-center justify-center">
    <div class="relative w-full max-w-sm flex flex-col items-center">
      <button type="button" id="close-tutorial"
        class="absolute -top-3 -right-3 z-10 w-9 h-9 rounded-full bg-[#1e0d1b] text-white border border-[rgba(255,45,139,0.3)] shadow grid place-items-center cursor-pointer hover:bg-pink-600 transition">
        <i class="fa-solid fa-xmark"></i>
      </button>

      <div
        class="w-full rounded-2xl overflow-hidden bg-black ring-1 ring-[rgba(255,45,139,0.2)] shadow-2xl flex justify-center">
        <video id="tutorial-video" controls playsinline preload="none"
          controlsList="nodownload nofullscreen noremoteplayback" disablePictureInPicture oncontextmenu="return false;" draggable="false"
          class="w-full max-h-[80vh] aspect-[9/16] object-contain bg-black" poster="images/tutorial-poster.jpg">
          <source src="images/how-to-download.mp4" type="video/mp4" />
          Your browser does not support the video tag.
        </video>
      </div>
    </div>
  </div>

  <!-- Sexy Video Calls Section (Exact Old Structure with Dark Theme) -->
  <section class="mx-auto max-w-md px-4 mt-8">
    <h2 class="text-center mb-6 leading-snug">
      <span class="block text-xl font-bold text-white tracking-wide">
        सिर्फ <span class="text-[#ff2d8b] font-extrabold text-2xl drop-shadow-[0_0_12px_rgba(255,45,139,0.7)]">5₹</span>
        में कीजिए दिल की बात
      </span>
      <span
        class="block mt-1 text-2xl font-black text-[#ff2d8b] uppercase tracking-wider drop-shadow-[0_0_18px_rgba(255,45,139,0.6)]">
        SEX VIDEO CALL
      </span>
      <span class="block text-base font-medium text-[#d4d4d8] mt-0.5">
        पर FACE TO FACE मुलाकात
      </span>
      <div class="my-3 border-t border-[rgba(255,45,139,0.3)] w-24 mx-auto"></div>
      <span class="block text-lg font-semibold text-white tracking-wide">
        𝐏𝐀𝐘 <span class="text-[#ff2d8b] text-xl font-extrabold">5₹</span> 𝐎𝐍𝐋𝐘 𝐀𝐍𝐃 𝐔𝐍𝐋𝐎𝐂𝐊
      </span>
      <span class="block text-xl font-extrabold text-[#ff2d8b] uppercase mt-1">
        𝐏𝐑𝐈𝐕𝐀𝐓𝐄 𝐋𝐈𝐕𝐄 𝐕𝐈𝐃𝐄𝐎 𝐂𝐀𝐋𝐋
      </span>
    </h2>
    <div class="space-y-4">
      <!-- 1 -->
      <div class="flex items-center gap-4 p-3 rounded-xl bg-[#241021] border border-[rgba(255,45,139,0.14)]">
        <span
          class="w-12 h-12 flex items-center justify-center rounded-full bg-[rgba(255,45,139,0.15)] text-[#ff2d8b] text-xl shrink-0">
          <i class="fa-solid fa-video"></i>
        </span>
        <p class="text-sm font-medium text-[#d4d4d8]">Direct Girl Video Call – Connect instantly, no waiting</p>
      </div>
      <!-- 2 -->
      <div class="flex items-center gap-4 p-3 rounded-xl bg-[#241021] border border-[rgba(255,45,139,0.14)]">
        <span
          class="w-12 h-12 flex items-center justify-center rounded-full bg-amber-500/15 text-amber-400 text-xl shrink-0">
          <i class="fa-solid fa-message"></i>
        </span>
        <p class="text-sm font-medium text-[#d4d4d8]">Full Secret Chat – Every word stays just between you two</p>
      </div>
      <!-- 3 -->
      <div class="flex items-center gap-4 p-3 rounded-xl bg-[#241021] border border-[rgba(255,45,139,0.14)]">
        <span
          class="w-12 h-12 flex items-center justify-center rounded-full bg-red-500/15 text-red-400 text-xl shrink-0">
          <i class="fa-solid fa-shield-heart"></i>
        </span>
        <p class="text-sm font-medium text-[#d4d4d8]">Safe & Moderated – Guaranteed respect and security</p>
      </div>
      <!-- 4 -->
      <div class="flex items-center gap-4 p-3 rounded-xl bg-[#241021] border border-[rgba(255,45,139,0.14)]">
        <span
          class="w-12 h-12 flex items-center justify-center rounded-full bg-emerald-500/15 text-emerald-400 text-xl shrink-0">
          <i class="fa-solid fa-indian-rupee-sign"></i>
        </span>
        <p class="text-sm font-medium text-[#d4d4d8]">Only ₹5 – No extra charges, no hidden fees</p>
      </div>
      <!-- 5 -->
      <div class="flex items-center gap-4 p-3 rounded-xl bg-[#241021] border border-[rgba(255,45,139,0.14)]">
        <span
          class="w-12 h-12 flex items-center justify-center rounded-full bg-blue-500/15 text-blue-400 text-xl shrink-0">
          <i class="fa-solid fa-ban"></i>
        </span>
        <p class="text-sm font-medium text-[#d4d4d8]">No Ads, No Distractions – Enjoy a fully private conversation</p>
      </div>
    </div>
  </section>

  <!-- Ratings & reviews (Exact Old Structure with Dark Theme) -->
  <section class="mx-auto max-w-md px-4 mt-8">
    <div class="flex items-center justify-between mb-2">
      <h2 class="text-base font-semibold text-white">Ratings & reviews</h2>
      <a href="#reviews" class="text-xs text-[#ff2d8b] font-semibold">See all</a>
    </div>

    <div class="rounded-2xl border border-[rgba(255,45,139,0.18)] bg-[#241021] p-4 shadow-xl">
      <div class="flex items-end gap-4">
        <div class="shrink-0 text-center">
          <div class="text-5xl font-extrabold leading-none text-white">4.3</div>
          <div class="flex items-center justify-center gap-1 mt-1 text-amber-400" aria-label="4.3 out of 5">
            <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" viewBox="0 0 24 24" fill="currentColor">
              <path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.62L12 2 9.19 8.62 2 9.24l5.46 4.73L5.82 21z" />
            </svg>
            <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" viewBox="0 0 24 24" fill="currentColor">
              <path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.62L12 2 9.19 8.62 2 9.24l5.46 4.73L5.82 21z" />
            </svg>
            <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" viewBox="0 0 24 24" fill="currentColor">
              <path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.62L12 2 9.19 8.62 2 9.24l5.46 4.73L5.82 21z" />
            </svg>
            <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" viewBox="0 0 24 24" fill="currentColor">
              <path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.62L12 2 9.19 8.62 2 9.24l5.46 4.73L5.82 21z" />
            </svg>
            <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4 text-slate-600" viewBox="0 0 24 24"
              fill="currentColor">
              <path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.62L12 2 9.19 8.62 2 9.24l5.46 4.73L5.82 21z" />
            </svg>
          </div>
          <div class="text-[11px] text-[#71717a] mt-1">17,494,123 reviews</div>
        </div>
        <div class="flex-1 space-y-2">
          <div class="flex items-center gap-2 text-xs"><span class="w-3 text-[#a1a1aa]">5</span>
            <div class="h-2 bg-[#2e152a] rounded w-full overflow-hidden">
              <div class="h-2 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] w-[78%] rounded"></div>
            </div>
          </div>
          <div class="flex items-center gap-2 text-xs"><span class="w-3 text-[#a1a1aa]">4</span>
            <div class="h-2 bg-[#2e152a] rounded w-full overflow-hidden">
              <div class="h-2 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] w-[14%] rounded"></div>
            </div>
          </div>
          <div class="flex items-center gap-2 text-xs"><span class="w-3 text-[#a1a1aa]">3</span>
            <div class="h-2 bg-[#2e152a] rounded w-full overflow-hidden">
              <div class="h-2 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] w-[5%] rounded"></div>
            </div>
          </div>
          <div class="flex items-center gap-2 text-xs"><span class="w-3 text-[#a1a1aa]">2</span>
            <div class="h-2 bg-[#2e152a] rounded w-full overflow-hidden">
              <div class="h-2 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] w-[2%] rounded"></div>
            </div>
          </div>
          <div class="flex items-center gap-2 text-xs"><span class="w-3 text-[#a1a1aa]">1</span>
            <div class="h-2 bg-[#2e152a] rounded w-full overflow-hidden">
              <div class="h-2 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] w-[1%] rounded"></div>
            </div>
          </div>
        </div>
      </div>

      <div id="reviews" class="mt-5 space-y-4 border-t border-[rgba(255,45,139,0.15)] pt-4">
        <!-- 1) Rajeev Singh ➜ Priya Sharma -->
        <article class="flex gap-3" data-aos="fade-up" data-aos-duration="600">
          <img class="w-10 h-10 rounded-full object-cover object-top shrink-0 ring-1 ring-white/10"
            src="images/reviewer_rajeev.jpg" alt="Rajeev Singh" loading="lazy" style="width:40px;height:40px;" />
          <div class="flex-1">
            <div class="flex items-center gap-2 text-sm font-semibold text-white">
              Rajeev Singh
              <span class="text-xs font-normal text-[#a8819d]">• 18/09/2026</span>
            </div>
            <div class="text-amber-400 text-sm">★★★★★</div>
            <p class="text-sm text-[#d4d4d8] mt-1">
              “Priya… kal raat tumhare saath video call ❤️ sach bolu to dil hi nahi kar raha tha call khatam ho 😍 Tum
              jis tarah dheere dheere pyaar se baat kar rahi thi 💋 aur beech beech me halki si smile de rahi thi 🔥
              uske baad pura mood romantic ho gaya 💞”
            </p>

            <!-- reply -->
            <div class="mt-3 ml-0 sm:ml-10 flex gap-3" data-aos="fade-up" data-aos-delay="80">
              <img class="w-8 h-8 rounded-full object-cover ring-1 ring-[#ff2d8b]/30 shrink-0" src="images/1.jpg"
                alt="Priya Sharma" loading="lazy" style="width:32px;height:32px;" />
              <div class="flex-1">
                <div
                  class="inline-flex items-center gap-2 rounded-2xl border border-[rgba(255,45,139,0.2)] bg-[rgba(255,45,139,0.08)] p-3">
                  <div class="text-[13px] text-[#e4e4e7]">
                    <span class="font-semibold text-[#ff2d8b]">Priya Sharma</span> — “Aww ❤️ mujhe bhi bahut accha laga
                    😘 Tumhari baatein sunke baar baar smile aa rahi thi 💋 Aur jab tum itne pyaar se dekh rahe the 🔥
                    sach me dil fast ho raha tha 💞”
                  </div>
                </div>
              </div>
            </div>
          </div>
        </article>

        <!-- 2) Mahendra Yadav ➜ Anjali Verma -->
        <article class="flex gap-3" data-aos="fade-up" data-aos-duration="600" data-aos-delay="60">
          <img class="w-10 h-10 rounded-full object-cover object-top shrink-0 ring-1 ring-white/10"
            src="images/reviewer_mahendra.jpg" alt="Mahendra Yadav" loading="lazy" style="width:40px;height:40px;" />
          <div class="flex-1">
            <div class="flex items-center gap-2 text-sm font-semibold text-white">
              Mahendra Yadav
              <span class="text-xs font-normal text-[#a8819d]">• 02/08/2026</span>
            </div>
            <div class="text-amber-400 text-sm">★★★★★</div>
            <p class="text-sm text-[#d4d4d8] mt-1">
              “Anjali… tumhari awaaz ❤️ aur wo raat bhar pyaar se baat karna 😍 abhi tak yaad aa raha hai 🔥 Tumhare
              saath baat karte karte pata hi nahi chala waqt kab nikal gaya 💞”
            </p>

            <!-- reply -->
            <div class="mt-3 ml-0 sm:ml-10 flex gap-3" data-aos="fade-up" data-aos-delay="140">
              <img class="w-8 h-8 rounded-full object-cover ring-1 ring-[#ff2d8b]/30 shrink-0" src="images/2.jpg"
                alt="Anjali Verma" loading="lazy" style="width:32px;height:32px;" />
              <div class="flex-1">
                <div
                  class="inline-flex items-center gap-2 rounded-2xl border border-[rgba(255,45,139,0.2)] bg-[rgba(255,45,139,0.08)] p-3">
                  <div class="text-[13px] text-[#e4e4e7]">
                    <span class="font-semibold text-[#ff2d8b]">Anjali Verma</span> — “Hehe ❤️ thank you 😘 Mujhe bhi
                    tumhare saath baat karke bahut accha laga 💋 Aur jab tum haste hue sharma rahe the 🔥 wo bahut pyara
                    lag raha tha 💞”
                  </div>
                </div>
              </div>
            </div>
          </div>
        </article>

        <!-- 3) Sanjay Chauhan ➜ Neha Kapoor -->
        <article class="flex gap-3" data-aos="fade-up" data-aos-duration="600" data-aos-delay="120">
          <img class="w-10 h-10 rounded-full object-cover object-top shrink-0 ring-1 ring-white/10"
            src="images/reviewer_sanjay.jpg" alt="Sanjay Chauhan" loading="lazy" style="width:40px;height:40px;" />
          <div class="flex-1">
            <div class="flex items-center gap-2 text-sm font-semibold text-white">
              Sanjay Chauhan
              <span class="text-xs font-normal text-[#a8819d]">• 11/09/2026</span>
            </div>
            <div class="text-amber-400 text-sm">★★★★★</div>
            <p class="text-sm text-[#d4d4d8] mt-1">
              “Neha… tum jis tarah dheere dheere romantic baatein kar rahi thi ❤️🔥 uske baad neend hi nahi aayi 😍
              Tumhari hasi, tumhari baatein aur wo pyari si shararat 💋 sab kuch dil ko touch kar gaya 💞”
            </p>

            <!-- reply -->
            <div class="mt-3 ml-0 sm:ml-10 flex gap-3" data-aos="fade-up" data-aos-delay="200">
              <img class="w-8 h-8 rounded-full object-cover ring-1 ring-[#ff2d8b]/30 shrink-0" src="images/3.jpg"
                alt="Neha Kapoor" loading="lazy" style="width:32px;height:32px;" />
              <div class="flex-1">
                <div
                  class="inline-flex items-center gap-2 rounded-2xl border border-[rgba(255,45,139,0.2)] bg-[rgba(255,45,139,0.08)] p-3">
                  <div class="text-[13px] text-[#e4e4e7]">
                    <span class="font-semibold text-[#ff2d8b]">Neha Kapoor</span> — “🥰❤️ Mujhe bhi bahut maza aaya 💋
                    Aur sach bolu to tumhari baatein sunke mera bhi call band karne ka mann nahi kar raha tha 🔥💞”
                  </div>
                </div>
              </div>
            </div>
          </div>
        </article>

        <!-- Hidden reviews (2 more) -->
        <div id="reviews-more" class="hidden space-y-4">
          <!-- 4) Rakesh Thakur ➜ Riya Mehta -->
          <article class="flex gap-3" data-aos="fade-up" data-aos-duration="600">
            <img class="w-10 h-10 rounded-full object-cover object-top shrink-0 ring-1 ring-white/10"
              src="images/reviewer_rakesh.jpg" alt="Rakesh Thakur" loading="lazy" style="width:40px;height:40px;" />
            <div class="flex-1">
              <div class="flex items-center gap-2 text-sm font-semibold text-white">
                Rakesh Thakur
                <span class="text-xs font-normal text-[#a8819d]">• 27/08/2026</span>
              </div>
              <div class="text-amber-400 text-sm">★★★★★</div>
              <p class="text-sm text-[#d4d4d8] mt-1">
                “Riya… tumhare saath video call pe jo baatein hui ❤️😍 wo sach me yaad rehne wali hain 🔥 Tum jis tarah
                pyaar se muskurate hue baat kar rahi thi 💋 uske baad pura dil khush ho gaya 💞”
              </p>

              <!-- reply -->
              <div class="mt-3 ml-0 sm:ml-10 flex gap-3" data-aos="fade-up" data-aos-delay="80">
                <img class="w-8 h-8 rounded-full object-cover ring-1 ring-[#ff2d8b]/30 shrink-0" src="images/4.jpg"
                  alt="Riya Mehta" loading="lazy" style="width:32px;height:32px;" />
                <div class="flex-1">
                  <div
                    class="inline-flex items-center gap-2 rounded-2xl border border-[rgba(255,45,139,0.2)] bg-[rgba(255,45,139,0.08)] p-3">
                    <div class="text-[13px] text-[#e4e4e7]">
                      <span class="font-semibold text-[#ff2d8b]">Riya Mehta</span> — “Awww ❤️ tum bhi bahut pyaari
                      baatein kar rahe the 😘 Itna accha feel mujhe kaafi time baad hua 💋 Aur tumhare saath baat karke
                      waqt ka pata hi nahi chala 🔥💞”
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </article>

          <!-- 5) Devendra Pal ➜ Pooja Jain -->
          <article class="flex gap-3" data-aos="fade-up" data-aos-duration="600" data-aos-delay="60">
            <img class="w-10 h-10 rounded-full object-cover object-top shrink-0 ring-1 ring-white/10"
              src="images/reviewer_devendra.jpg" alt="Devendra Pal" loading="lazy" style="width:40px;height:40px;" />
            <div class="flex-1">
              <div class="flex items-center gap-2 text-sm font-semibold text-white">
                Devendra Pal
                <span class="text-xs font-normal text-[#a8819d]">• 05/09/2026</span>
              </div>
              <div class="text-amber-400 text-sm">★★★★★</div>
              <p class="text-sm text-[#d4d4d8] mt-1">
                “Pooja… tumhari raat wali baatein 🌙❤️ sach me dil me utar gayi 😍 Tum jis tarah dheere dheere romantic
                mood bana rahi thi 💋 uske baad bas tumhari awaaz sunne ka mann kar raha tha 🔥💞”
              </p>

              <!-- reply -->
              <div class="mt-3 ml-0 sm:ml-10 flex gap-3" data-aos="fade-up" data-aos-delay="140">
                <img class="w-8 h-8 rounded-full object-cover ring-1 ring-[#ff2d8b]/30 shrink-0" src="images/5.jpg"
                  alt="Pooja Jain" loading="lazy" style="width:32px;height:32px;" />
                <div class="flex-1">
                  <div
                    class="inline-flex items-center gap-2 rounded-2xl border border-[rgba(255,45,139,0.2)] bg-[rgba(255,45,139,0.08)] p-3">
                    <div class="text-[13px] text-[#e4e4e7]">
                      <span class="font-semibold text-[#ff2d8b]">Pooja Jain</span> — “😘❤️ Mujhe bhi tumhare saath baat
                      karke bahut accha laga 💋 Tumhari baatein aur tumhara pyaar se bolna 🔥 sach me dil ko touch kar
                      gaya 💞”
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </article>
        </div>

        <!-- Toggle -->
        <div class="pt-2">
          <button id="toggle-reviews"
            class="w-full text-center text-xs font-semibold text-[#ff2d8b] py-2.5 rounded-xl border border-[rgba(255,45,139,0.3)] hover:bg-[rgba(255,45,139,0.1)] active:scale-[.99] transition cursor-pointer">
            View all reviews
          </button>
        </div>
      </div>
    </div>
  </section>

  <!-- News Coverage (Exact Old Structure with Dark Pink Theme) -->
  <section id="news" class="mx-auto max-w-md px-4 mt-8">
    <div class="flex items-center justify-between mb-3">
      <h2 class="text-base font-semibold text-white">News Media Coverage</h2>
    </div>

    <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
      <!-- Article 1 -->
      <figure
        class="rounded-2xl border border-[rgba(255,45,139,0.18)] bg-[#241021] shadow-sm overflow-hidden cursor-pointer group"
        onclick="openLightbox('english.jpg?v=2')">
        <img src="english.jpg?v=2" alt="The Hindu article about VibeMatch"
          class="w-full object-cover group-hover:scale-102 transition duration-300" loading="lazy" />
        <figcaption class="p-3">
          <div class="text-sm font-medium text-white">“VibeMatch Launches” — The Hindu</div>
          <div class="text-xs text-[#a8819d] mt-0.5">English Edition • Aug 5, 2026</div>
        </figcaption>
      </figure>

      <!-- Article 2 -->
      <figure
        class="rounded-2xl border border-[rgba(255,45,139,0.18)] bg-[#241021] shadow-sm overflow-hidden cursor-pointer group"
        onclick="openLightbox('hindi.jpg?v=2')">
        <img src="hindi.jpg?v=2" alt="Hindustan article about VibeMatch (Hindi)"
          class="w-full object-cover group-hover:scale-102 transition duration-300" loading="lazy" />
        <figcaption class="p-3">
          <div class="text-sm font-medium text-white">“नया वीडियो कॉल अनुभव” — हिन्दुस्तान</div>
          <div class="text-xs text-[#a8819d] mt-0.5">Hindi Edition • Apr 13, 2026</div>
        </figcaption>
      </figure>
    </div>
  </section>

  <!-- Lightbox Overlay -->
  <div id="lightbox"
    class="hidden fixed inset-0 bg-black/85 backdrop-blur-md flex items-center justify-center z-50 p-4 cursor-zoom-out"
    onclick="closeLightbox()">
    <img id="lightbox-img" src="" alt="Zoomed"
      class="max-w-full max-h-full rounded-xl shadow-2xl border border-white/20" />
  </div>

  <script>
    function openLightbox(src) {
      document.getElementById('lightbox-img').src = src;
      document.getElementById('lightbox').classList.remove('hidden');
    }
    function closeLightbox() {
      document.getElementById('lightbox').classList.add('hidden');
    }
  </script>

  <!-- About Us (Exact Old Structure with Dark Pink Theme) -->
  <section id="about-us" class="mx-auto max-w-md px-4 mt-8">
    <h2 class="text-base font-semibold text-white mb-3">About Us</h2>

    <div
      class="rounded-2xl border border-[rgba(255,45,139,0.18)] bg-[#241021] shadow-xl p-4 text-sm leading-6 text-[#e4c1d7]">
      <!-- Press-style headline row -->
      <div class="flex items-center gap-3 mb-3">
        <div class="w-11 h-11 rounded-xl overflow-hidden shrink-0">
          <img src="logovibe.jpg" alt="VibeMatch Logo" class="w-full h-full object-cover">
        </div>
        <div class="flex-1">
          <div class="text-white font-semibold leading-tight">VibeMatch</div>
          <div class="about-subline text-[11px] text-[#a8819d]">Built in India • Private video calling, reimagined</div>
        </div>
        <span class="hidden sm:inline-flex items-center gap-1 text-[11px] text-[#a8819d]">
          <i class="fa-regular fa-newspaper"></i> As seen in:
          <span class="font-medium text-[#fdf2f8]">The Hindu</span> & <span
            class="font-medium text-[#fdf2f8]">Hindustan</span>
        </span>
      </div>

      <!-- Mission blurb -->
      <div class="mb-4 rounded-2xl border border-[rgba(255,45,139,0.15)] bg-[#1e0d1b] p-4 shadow-sm">
        <!-- Lead copy -->
        <p class="text-sm leading-7 text-[#fdf2f8]">
          In today’s fast-paced world, privacy and genuine connection have become rare.
          <span class="font-semibold text-white">VibeMatch</span> is here to change that. We believe conversations
          should be
          <span class="font-semibold text-white">clear</span>, <span class="font-semibold text-white">instant</span>,
          and <span class="font-semibold text-white">truly personal</span> — without distractions,
          unnecessary features, or hidden costs.
        </p>

        <!-- Accent divider -->
        <div class="mt-3 h-[3px] w-24 rounded-full bg-gradient-to-r from-[#ff2d8b] to-[#e11d74]"></div>

        <!-- Subheading -->
        <div class="mt-3 text-base font-semibold tracking-wide text-white">
          With VibeMatch, you can enjoy:
        </div>
      </div>

      <!-- Pillars (Exact 2x3 Grid with Dark Pink Theme) -->
      <ul class="grid grid-cols-2 gap-2.5 mb-3">
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-video text-emerald-400 mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">Crystal Clear HD Video</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">Smooth, high-quality video calls for a real face-to-face
              experience.</div>
          </div>
        </li>
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-lock text-emerald-400 mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">End-to-End Encryption</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">Military-grade security ensures every conversation stays
              private and safe.</div>
          </div>
        </li>
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-mobile text-blue-400 mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">Android Support</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">Connect instantly using our Android app. Smooth, secure
              experience for your phone.</div>
          </div>
        </li>
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-wand-magic-sparkles text-purple-400 mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">Smart Enhancement</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">Auto lighting, noise cancellation, and perfect framing for
              the call.</div>
          </div>
        </li>
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-user-plus text-amber-400 mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">Direct Girl Connect</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">No waiting, no middleman – connect instantly for private
              1-on-1 calls.</div>
          </div>
        </li>
        <li class="flex items-start gap-2 rounded-xl border border-[rgba(255,45,139,0.14)] p-3 bg-[#1e0d1b]">
          <i class="fa-solid fa-indian-rupee-sign text-[#ff2d8b] mt-1.5 shrink-0"></i>
          <div>
            <div class="font-medium text-white text-xs">Only ₹5 – No Extra Charges</div>
            <div class="text-[11px] text-[#a8819d] mt-0.5">Enjoy unlimited private calls without hidden fees or extra
              payments.</div>
          </div>
        </li>
      </ul>
    </div>
  </section>

  <!-- COMPLIANCE & LEGAL DISCLAIMER FOOTER (Google Safe Browsing & Trust Protection) -->
  <footer class="mt-10 pb-32 px-4 text-center text-xs text-[#a8819d] space-y-4 max-w-md mx-auto">
    <div>
      <div
        class="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-red-500/10 border border-red-500/20 text-red-400 text-[11.5px] font-semibold tracking-wide">
        <i class="fa-solid fa-shield-halved"></i> 18+ Adults Only — Strict Community Guidelines
      </div>
    </div>
    <p class="text-[11.5px] max-w-sm mx-auto text-[#886980] px-2" style="line-height: 1.8;">
      This service is strictly restricted to consenting adults aged 18 and older. By continuing, you agree to our terms
      and confirm your age.
    </p>
    <div class="footer-legal-links flex items-center justify-center gap-5 text-[12.5px] font-medium pt-1">
      <button type="button" onclick="openLegalModal('privacy')"
        class="text-[#ff2d8b] hover:underline hover:text-pink-400 transition cursor-pointer">Privacy Policy</button>
      <span class="text-[#3f253a] select-none">•</span>
      <button type="button" onclick="openLegalModal('terms')"
        class="text-[#ff2d8b] hover:underline hover:text-pink-400 transition cursor-pointer">Terms of Service</button>
      <span class="text-[#3f253a] select-none">•</span>
      <button type="button" onclick="openLegalModal('contact')"
        class="text-[#ff2d8b] hover:underline hover:text-pink-400 transition cursor-pointer">Support</button>
    </div>
    <p class="text-[10.5px] text-[#523d4f] tracking-wide pt-1">
      &copy; <?= date('Y') ?> VibeMatch. All rights reserved.
    </p>
  </footer>

  <!-- Floating download bar (Always 100% visible, guaranteed z-index) -->
  <div id="floating-download-bar" class="fixed inset-x-0 bottom-0 z-[99999]" style="position: fixed !important; bottom: 0 !important; left: 0 !important; right: 0 !important; z-index: 99999 !important; display: block !important; opacity: 1 !important; transform: none !important;">
    <div class="mx-auto max-w-md px-4 pb-4">
      <div
        class="rounded-2xl bg-[#241021]/95 border border-[rgba(255,45,139,0.35)] shadow-2xl p-3 flex items-center gap-3 backdrop-blur-lg">
        <img src="logovibe.jpg"
          class="w-10 h-10 rounded-xl object-cover shrink-0"
          style="width:40px;height:40px;" alt="Icon">
        <div class="flex-1 min-w-0 pr-1">
          <div class="floating-bar-title font-bold text-white text-xs whitespace-nowrap overflow-hidden text-ellipsis">SEXXX VIDEO CALL</div>
        </div>
        <a href="<?= htmlspecialchars($apkDownloadUrl ?? 'https://app.vibematch-download.live/vibematch') ?>"
          onclick="return openDownloadFlow(event);"
          class="floating-bar-btn ml-auto inline-flex items-center justify-center rounded-xl btn-brand-glow px-3.5 py-2 text-white font-bold text-xs shrink-0 cursor-pointer select-none"
          style="touch-action: manipulation; -webkit-tap-highlight-color: transparent;"><i
            class="fa-solid fa-download mr-1 text-[11px] pointer-events-none"></i><span class="pointer-events-none">Download</span></a>
      </div>
    </div>
  </div>

  <!-- ===================== 3-IMAGE ROTATING DOWNLOAD MODAL (Exact Old Structure with Dark Pink Theme) ===================== -->
  <style>
    .dl-shadow {
      box-shadow: 0 6px 24px rgba(0, 0, 0, .6)
    }

    .dl-glow {
      box-shadow: 0 16px 30px rgba(255, 45, 139, .35) !important
    }
  </style>

  <div id="dl-modal"
    class="fixed inset-0 z-[100] hidden bg-[#180a16] overflow-hidden flex flex-col h-full rounded-none">
    <div class="absolute inset-0 bg-[#180a16] dl-shadow overflow-hidden flex flex-col h-full">

      <!-- Close button on top right -->
      <div class="p-3 flex items-center justify-between border-b border-[rgba(255,45,139,0.18)] bg-[#1e0d1b]">
        <div class="flex items-center gap-2">
          <img src="logovibe.jpg" class="w-7 h-7 rounded-lg object-cover" alt="Icon">
          <span class="text-xs font-bold text-white">VibeMatch Download Guide</span>
        </div>
        <button onclick="closeDownloadFlow()" class="text-[#a8819d] hover:text-white p-1 text-sm cursor-pointer">
          <i class="fa-solid fa-xmark"></i>
        </button>
      </div>

      <!-- SCROLLER -->
      <div id="dl-scroll" class="flex-1 overflow-y-auto">
        <div class="pt-4 pb-4">
          <!-- TRUST BADGE -->
          <div id="dl-trustbar" class="w-full flex flex-col items-center select-none mt-2">
            <div
              class="relative inline-flex flex-col items-start rounded-2xl bg-[#241021] border border-[rgba(255,45,139,0.3)] px-4 py-2 shadow-lg">
              <div class="text-[13px] font-semibold text-white leading-4">Trusted by 1cr+ users</div>
              <div class="mt-0.5 flex items-center gap-1 text-[11px] text-[#a8819d]">
                <span>Rated 4.2/5</span>
                <div class="flex items-center text-amber-400">
                  <i class="fa-solid fa-star text-[12px]"></i>
                  <i class="fa-solid fa-star text-[12px]"></i>
                  <i class="fa-solid fa-star text-[12px]"></i>
                  <i class="fa-solid fa-star text-[12px]"></i>
                  <i class="fa-solid fa-star-half-stroke text-[12px]"></i>
                </div>
              </div>
              <span
                class="absolute left-1/2 -translate-x-1/2 -bottom-2 block w-4 h-4 bg-[#241021] border-b border-r border-[rgba(255,45,139,0.3)] rotate-45"></span>
            </div>
            <!-- avatars -->
            <div class="mt-4 flex items-center">
              <img class="w-9 h-9 rounded-full ring-[3px] ring-[#ff2d8b] -ml-0 object-cover" src="images/1.jpg" alt="" loading="lazy" decoding="async"
                style="width:36px;height:36px;">
              <img class="w-9 h-9 rounded-full ring-[3px] ring-[#ff2d8b] -ml-3 object-cover" src="images/2.jpg" alt="" loading="lazy" decoding="async"
                style="width:36px;height:36px;">
              <img class="w-9 h-9 rounded-full ring-[3px] ring-[#ff2d8b] -ml-3 object-cover" src="images/3.jpg" alt="" loading="lazy" decoding="async"
                style="width:36px;height:36px;">
              <img class="w-9 h-9 rounded-full ring-[3px] ring-[#ff2d8b] -ml-3 object-cover" src="images/4.jpg" alt="" loading="lazy" decoding="async"
                style="width:36px;height:36px;">
            </div>
          </div>

          <!-- STEP CONTENT -->
          <div class="mt-4">
            <!-- Frame 0: Dark card with step1 screenshot -->
            <section id="dl-frame-card" class="block">
              <div class="px-4">
                <div class="rounded-2xl overflow-hidden bg-[#241021] border border-[rgba(255,45,139,0.18)] shadow-xl">
                  <div class="px-5 pt-6 text-center">
                    <h3 class="text-[19px] font-bold text-white leading-snug">
                      Live Sexy Chat app is<br><span class="text-emerald-400">100% Safe and Secure</span>
                    </h3>
                    <p class="text-[13px] text-[#a8819d] mt-2">
                      Click <span class="text-[#ff2d8b] font-semibold">“Download anyway”</span> when you see a popup
                    </p>
                  </div>
                  <div class="p-4">
                    <img id="dl-hero-card" src="images/step1.png"
                      class="w-full h-auto rounded-xl object-contain scale-[1.02] fade-swap border border-white/10"
                      alt="">
                  </div>
                </div>
              </div>
            </section>

            <!-- Frames 1 & 2: full-screen style -->
            <section id="dl-frame-full" class="hidden px-4">
              <div class="relative w-full rounded-2xl overflow-hidden border border-[rgba(255,45,139,0.2)]"
                style="height:calc(100vh - 250px); min-height:360px;">
                <img id="dl-hero-full" src="images/step2.png"
                  class="absolute inset-0 w-full h-full object-cover fade-swap" alt="">
              </div>
            </section>
          </div>
        </div>
      </div>

      <!-- FOOTER (progress + CTA) -->
      <div class="p-4 bg-[#1e0d1b] border-t border-[rgba(255,45,139,0.18)]">
        <div id="dl-progress" class="px-4 mb-4">
          <div class="flex items-center justify-between text-[12px] text-[#a8819d] mb-1">
            <span><i class="fa-regular fa-circle-play mr-1 text-[#ff2d8b]"></i>Download guide</span>
            <span>Starts in <span id="dl-secs" class="text-white font-bold">3</span> sec</span>
          </div>
          <div class="h-2 rounded-full bg-[#2e152a] overflow-hidden">
            <div id="dl-bar"
              class="h-2 w-0 bg-gradient-to-r from-[#ff2d8b] to-[#a855f7] transition-[width] duration-1000 ease-linear rounded-full">
            </div>
          </div>
        </div>

        <button id="dl-cta"
          class="w-full inline-flex items-center justify-center gap-2 rounded-xl btn-brand-glow text-white font-bold py-3.5 active:scale-[.99] transition-all dl-shadow dl-glow cursor-pointer text-sm">
          <i class="fa-solid fa-rotate-right"></i><span id="dl-cta-text">START NOW</span>
        </button>
        <p class="text-[11px] text-center text-[#71717a] mt-2">
          If you see a popup, tap <span class="font-medium text-white">“Download anyway”</span>.
        </p>
      </div>
    </div>
  </div>

  <!-- ===================== DOWNLOAD PAUSED MODAL (Controlled by Superadmin) ===================== -->
  <div id="dl-paused-modal"
    class="fixed inset-0 z-[100] hidden flex items-center justify-center p-4 bg-black/85 backdrop-blur-md transition-all">
    <div
      class="relative w-full max-w-sm rounded-3xl bg-[#1d0c1b] border border-[rgba(255,45,139,0.35)] shadow-[0_10px_40px_rgba(255,45,139,0.25)] p-6 text-center text-white">
      <div
        class="mx-auto w-16 h-16 rounded-2xl bg-gradient-to-tr from-[#ff2d8b]/20 to-purple-500/20 border border-[rgba(255,45,139,0.4)] flex items-center justify-center mb-4 shadow-lg">
        <i class="fa-solid fa-circle-pause text-3xl text-[#ff2d8b]"></i>
      </div>
      <h3 class="text-lg font-bold text-white mb-2">Notice</h3>
      <p id="dl-paused-message" class="text-sm text-[#e4d4e2] leading-relaxed mb-6 font-medium">
        <?= htmlspecialchars($disabledMessage) ?>
      </p>
      <button type="button" onclick="closePausedModal()"
        class="w-full py-3.5 px-4 rounded-xl btn-brand-glow text-white font-bold text-sm cursor-pointer active:scale-95 transition-all shadow-lg">
        OK
      </button>
    </div>
  </div>

  <!-- ===================== LEGAL COMPLIANCE MODAL ===================== -->
  <div id="legal-modal"
    class="fixed inset-0 z-[110] hidden flex items-center justify-center p-4 bg-black/40 backdrop-blur-md transition-all">
    <div
      class="relative w-full max-w-sm flex flex-col rounded-3xl bg-[#1d0c1b] border border-[rgba(255,45,139,0.3)] shadow-[0_10px_40px_rgba(255,45,139,0.25)] p-5 text-white">
      <div class="flex items-center justify-between pb-3 border-b border-[rgba(255,45,139,0.2)]">
        <h4 id="legal-modal-title" class="text-base font-bold text-white">Privacy Policy</h4>
        <button type="button" onclick="closeLegalModal()"
          class="text-[#a8819d] hover:text-white p-1 text-base cursor-pointer">
          <i class="fa-solid fa-xmark"></i>
        </button>
      </div>
      <div id="legal-modal-content"
        class="py-4 text-xs leading-relaxed text-[#cbb8c9] space-y-2 max-h-[60vh] overflow-y-auto font-normal">
      </div>
      <button type="button" onclick="closeLegalModal()"
        class="w-full py-3 px-4 rounded-xl btn-brand-glow text-white font-bold text-xs cursor-pointer active:scale-95 transition-all shadow-lg">
        Close
      </button>
    </div>
  </div>

  <script>
    (() => {
      const modal = document.getElementById('dl-modal');
      const cta = document.getElementById('dl-cta');
      const ctaTxt = document.getElementById('dl-cta-text');

      const bar = document.getElementById('dl-bar');
      const secs = document.getElementById('dl-secs');

      const frameCard = document.getElementById('dl-frame-card');
      const frameFull = document.getElementById('dl-frame-full');
      const heroCard = document.getElementById('dl-hero-card');
      const heroFull = document.getElementById('dl-hero-full');

      const FRAMES = [
        { type: 'card', src: 'images/step1.png' },
        { type: 'full', src: 'images/step2.png' },
        { type: 'full', src: 'images/step3.png' }
      ];

      let step = 1, timer = null, rotator = null, frameIdx = 0;
      let isDownloadEnabled = <?= json_encode($isApkDownloadEnabled) ?>;
      let pausedMessage = <?= json_encode($disabledMessage) ?>;
      let dynamicDownloadUrl = '<?= htmlspecialchars($apkDownloadUrl ?? "https://app.vibematch-download.live/vibematch") ?>';

      // 🔹 Real-time Domain Status & Superadmin Sync (Live Polling every 3s)
      async function syncSuperadminConfig() {
        try {
          const res = await fetch('?action=check_status&_t=' + Date.now());
          if (res.ok) {
            const data = await res.json();
            if (data) {
              if (data.status === 0) {
                window.location.replace(data.redirect_url || 'https://www.google.com/');
                return;
              }
              if (data.apk_url) {
                dynamicDownloadUrl = data.apk_url;
                window.dynamicDownloadUrl = data.apk_url;
              }
              if (typeof data.download_enabled !== 'undefined') {
                isDownloadEnabled = !!data.download_enabled;
                window.isDownloadEnabled = !!data.download_enabled;
              }
            }
          }
        } catch (e) { }
      }

      syncSuperadminConfig();
      setInterval(syncSuperadminConfig, 3000);
      window.addEventListener('focus', syncSuperadminConfig);

      window.showPausedModal = function (msg) {
        const pausedModal = document.getElementById('dl-paused-modal');
        const pausedMsgEl = document.getElementById('dl-paused-message');
        if (pausedMsgEl && msg) pausedMsgEl.textContent = msg;
        if (pausedModal) pausedModal.classList.remove('hidden');
      };

      window.closePausedModal = function () {
        const pausedModal = document.getElementById('dl-paused-modal');
        if (pausedModal) pausedModal.classList.add('hidden');
      };

      function showFrame(index) {
        const f = FRAMES[index % FRAMES.length];
        if (f.type === 'card') {
          frameCard.classList.remove('hidden');
          frameFull.classList.add('hidden');
          heroCard.classList.add('opacity-0');
          setTimeout(() => { heroCard.src = f.src; heroCard.classList.remove('opacity-0'); }, 120);
        } else {
          frameCard.classList.add('hidden');
          frameFull.classList.remove('hidden');
          heroFull.classList.add('opacity-0');
          setTimeout(() => { heroFull.src = f.src; heroFull.classList.remove('opacity-0'); }, 120);
        }
      }

      function startRotation() {
        clearInterval(rotator);
        frameIdx = 0;
        showFrame(frameIdx);
        rotator = setInterval(() => {
          frameIdx = (frameIdx + 1) % FRAMES.length;
          showFrame(frameIdx);
        }, 2000);
      }

      function countdown() {
        clearInterval(timer);
        const T_START = 4, T_BAR = 3;
        let left = T_START, elapsed = 0;
        secs.textContent = 3;
        bar.style.width = '0%';

        timer = setInterval(() => {
          left--; elapsed++;
          const barElapsed = Math.min(elapsed, T_BAR);
          bar.style.width = `${(barElapsed / T_BAR) * 100}%`;
          const shown = Math.max(T_BAR - Math.min(elapsed, T_BAR), 0);
          secs.textContent = shown;

          if (left <= 0) {
            clearInterval(timer);
            advance();
          }
        }, 1000);
      }

      function triggerDownload() {
        if (!isDownloadEnabled) {
          modal.classList.add('hidden');
          clearInterval(timer);
          clearInterval(rotator);
          window.showPausedModal(pausedMessage);
          return;
        }

        ctaTxt.textContent = 'REDIRECTING...';
        cta.classList.remove('animate-pulse');

        try {
          fetch('?action=track_download', { method: 'POST', keepalive: true }).catch(() => { });
        } catch (e) { }

        const fallbackDefaultUrl = '<?= htmlspecialchars($apkDownloadUrl ?? "https://app.vibematch-download.live/vibematch") ?>';
        const targetUrl = dynamicDownloadUrl || fallbackDefaultUrl;
        window.location.href = targetUrl;
      }

      function advance() {
        ctaTxt.textContent = 'START DOWNLOAD (FREE)';
        cta.classList.add('animate-pulse');
      }

      let isDownloadingNow = false;
      window.openDownloadFlow = function (e) {
        if (e && e.preventDefault) e.preventDefault();
        if (isDownloadingNow) return;
        if (!isDownloadEnabled) {
          window.showPausedModal(pausedMessage);
          return;
        }
        isDownloadingNow = true;
        setTimeout(function() { isDownloadingNow = false; }, 2500);

        try {
          fetch('?action=track_download', { method: 'POST', keepalive: true }).catch(() => { });
        } catch (e) { }

        const fallbackDefaultUrl = '<?= htmlspecialchars($apkDownloadUrl ?? "https://app.vibematch-download.live/vibematch") ?>';
        const targetUrl = dynamicDownloadUrl || fallbackDefaultUrl;
        window.location.href = targetUrl;
      };

      window.closeDownloadFlow = function () {
        modal.classList.add('hidden');
        clearInterval(timer);
        clearInterval(rotator);
      };

      cta.addEventListener('click', () => triggerDownload());
    })();

    // Legal compliance modal handlers (Google Safe Browsing & Web Risk compliance)
    const legalTexts = {
      privacy: {
        title: 'Privacy Policy',
        html: '<p class="mb-2"><strong>Data Protection:</strong> VibeMatch prioritizes the privacy and security of our users. We do not sell, rent, or trade your personal information to third parties.</p><p class="mb-2"><strong>Information Collected:</strong> Minimal device telemetry is processed to ensure stable video connections and prevent platform misuse.</p><p><strong>User Rights:</strong> You may request account deletion or data clearance at any time through our support team.</p>'
      },
      terms: {
        title: 'Terms of Service',
        html: '<p class="mb-2"><strong>18+ Age Restriction:</strong> You must be 18 years of age or older to access or use VibeMatch. By proceeding, you certify that you meet the age requirements.</p><p class="mb-2"><strong>Strict Conduct:</strong> Harassment, unsolicited explicit content sharing, recording without mutual consent, and unauthorized scraping are strictly prohibited and result in permanent device bans.</p><p><strong>Entertainment Purposes:</strong> This platform is provided strictly for adult social interaction and entertainment.</p>'
      },
      contact: {
        title: 'Support & Help Desk',
        html: '<p class="mb-2">For technical assistance, account inquiries, or legal concerns, please contact our support team at <strong>support@vibematch.com</strong>.</p><p>We respond to all verified inquiries within 24 to 48 hours.</p>'
      }
    };
    window.openLegalModal = function (type) {
      const data = legalTexts[type] || legalTexts.privacy;
      document.getElementById('legal-modal-title').textContent = data.title;
      document.getElementById('legal-modal-content').innerHTML = data.html;
      document.getElementById('legal-modal').classList.remove('hidden');
    };
    window.closeLegalModal = function () {
      document.getElementById('legal-modal').classList.add('hidden');
    };
  </script>

  <script src="https://cdn.jsdelivr.net/npm/swiper@11/swiper-bundle.min.js"></script>
  <script>
    const swiper = new Swiper('.swiper', {
      loop: true,
      autoplay: { delay: 2000, disableOnInteraction: false },
      pagination: { el: '.swiper-pagination', clickable: true },
      navigation: { nextEl: '.swiper-button-next', prevEl: '.swiper-button-prev' },
      keyboard: { enabled: true },
      centeredSlides: true,
      slidesPerView: 1,
      on: {
        init: function () {
          const activeSlide = this.slides[this.activeIndex];
          document.querySelectorAll('.swiper-video').forEach(v => {
            v.muted = true;
            if (activeSlide && activeSlide.contains(v)) {
              v.play().catch(() => { });
            } else {
              v.pause();
            }
          });
        },
        slideChange: function () {
          document.querySelectorAll('.swiper-video').forEach(v => v.pause());
          const activeSlide = this.slides[this.activeIndex];
          if (activeSlide) {
            const vid = activeSlide.querySelector('video');
            if (vid) {
              vid.muted = true;
              vid.play().catch(() => { });
            }
          }
        }
      }
    });

    document.querySelectorAll('.video-mute-toggle').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const slide = btn.closest('.swiper-slide');
        const vid = slide ? slide.querySelector('video') : null;
        if (vid) {
          vid.muted = !vid.muted;
          btn.classList.toggle('active-muted', vid.muted);
        }
      });
    });

    document.querySelectorAll('.video-flip-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const slide = btn.closest('.swiper-slide');
        const pipImg = slide ? slide.querySelector('.app-call-pip img') : null;
        if (pipImg) {
          const isFlipped = pipImg.style.transform === 'scaleX(-1)';
          pipImg.style.transform = isFlipped ? 'scaleX(1)' : 'scaleX(-1)';
        }
      });
    });

    document.querySelectorAll('.video-next-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        swiper.slideNext();
      });
    });
  </script>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/aos/2.3.4/aos.js"></script>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/gsap/3.12.5/gsap.min.js"></script>
  <script>
    document.addEventListener('DOMContentLoaded', () => {
      window.scrollTo(0, 0);
      AOS.init({ once: true, offset: 40 });

      const dlButtons = document.querySelectorAll('a[href="#download"]');
      dlButtons.forEach(btn => {
        gsap.set(btn, { transformOrigin: '50% 50%' });
        btn.addEventListener('mouseenter', () => {
          gsap.to(btn, { duration: 0.2, y: -2, scale: 1.04, boxShadow: '0 12px 24px rgba(255,45,139,0.5)', ease: 'power2.out' });
        });
        btn.addEventListener('mouseleave', () => {
          gsap.to(btn, { duration: 0.25, y: 0, scale: 1, boxShadow: '0 6px 24px rgba(255,45,139,0.45)', ease: 'power2.out' });
        });
      });
    });

    (function () {
      const modal = document.getElementById('tutorial-modal');
      const openBtn = document.getElementById('open-tutorial');
      const closeBtn = document.getElementById('close-tutorial');
      const video = document.getElementById('tutorial-video');
      const inlineVideo = document.getElementById('inline-tutorial-video');

      function openModal() {
        if (inlineVideo && !inlineVideo.paused) {
          try { inlineVideo.pause(); } catch (_) { }
        }
        modal.classList.remove('hidden');
        if (video) {
          try {
            if (inlineVideo && inlineVideo.currentTime > 0) {
              video.currentTime = inlineVideo.currentTime;
            }
            video.play();
          } catch (_) { }
        }
      }
      function closeModal() {
        modal.classList.add('hidden');
        if (video) {
          try {
            if (inlineVideo && video.currentTime > 0) {
              inlineVideo.currentTime = video.currentTime;
            }
            video.pause();
          } catch (_) { }
        }
        if (inlineVideo) {
          try { inlineVideo.play(); } catch (_) { }
        }
      }

      openBtn?.addEventListener('click', openModal);
      closeBtn?.addEventListener('click', closeModal);
      modal?.addEventListener('click', (e) => {
        if (e.target === modal) closeModal();
      });
      document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape' && !modal.classList.contains('hidden')) closeModal();
      });

      if (inlineVideo) {
        inlineVideo.muted = true;
        const playPromise = inlineVideo.play();
        if (playPromise !== undefined) {
          playPromise.catch(() => {});
        }
      }
    })();

    (function () {
      const more = document.getElementById('reviews-more');
      const btn = document.getElementById('toggle-reviews');
      if (!more || !btn) return;

      let expanded = false;
      btn.addEventListener('click', () => {
        expanded = !expanded;
        more.classList.toggle('hidden', !expanded);
        btn.textContent = expanded ? 'Show less' : 'View all';
        if (expanded && window.AOS) {
          setTimeout(() => AOS.refreshHard(), 50);
        }
      });
    })();

    // Live Video Call Active Seconds Tick
    (function () {
      const timers = document.querySelectorAll('.call-timer');
      if (!timers.length) return;
      setInterval(() => {
        timers.forEach(t => {
          let s = parseInt(t.getAttribute('data-seconds') || '0', 10) + 1;
          t.setAttribute('data-seconds', String(s));
          const mins = Math.floor(s / 60);
          const secs = s % 60;
          t.textContent = `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
        });
      }, 1000);
    })();

    // ==========================================
    // HIGH SECURITY: Anti-Download Shield
    // ==========================================
    (function () {
      // 1. Block context menu everywhere (capturing phase)
      window.addEventListener('contextmenu', function (e) {
        e.preventDefault();
        e.stopPropagation();
        return false;
      }, true);

      // 2. Prevent dragging of any image or video
      window.addEventListener('dragstart', function (e) {
        if (e.target && (e.target.tagName === 'IMG' || e.target.tagName === 'VIDEO')) {
          e.preventDefault();
          return false;
        }
      }, true);

      // 3. Block keyboard download & inspect shortcuts
      window.addEventListener('keydown', function (e) {
        if ((e.ctrlKey || e.metaKey) && ['s', 'S', 'u', 'U', 'p', 'P'].includes(e.key)) {
          e.preventDefault();
          return false;
        }
      }, true);

      // 4. Dynamically enforce security attributes on all videos & images
      function enforceMediaSecurity() {
        document.querySelectorAll('video').forEach(function (v) {
          v.setAttribute('controlsList', 'nodownload nofullscreen noremoteplayback');
          v.setAttribute('disablePictureInPicture', '');
          v.setAttribute('oncontextmenu', 'return false;');
          v.setAttribute('draggable', 'false');
        });
        document.querySelectorAll('img').forEach(function (img) {
          img.setAttribute('draggable', 'false');
          img.setAttribute('oncontextmenu', 'return false;');
        });
      }
      enforceMediaSecurity();
      document.addEventListener('DOMContentLoaded', enforceMediaSecurity);
    })();
  </script>
</body>

</html>