<?php
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/session_check.php';

$authContext = requireAdminSession($conn);
if (empty($authContext['is_superadmin'])) {
  http_response_code(403);
  exit("Only SuperAdmin can upload APK");
}

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
  http_response_code(204);
  exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
  http_response_code(405);
  exit("Only POST allowed");
}

if (!isset($_FILES['file']) || !is_uploaded_file($_FILES['file']['tmp_name'])) {
  http_response_code(400);
  exit("No file uploaded (field must be 'file')");
}

$file = $_FILES['file'];

$maxSize = 200 * 1024 * 1024; // 200MB
if ($file['size'] > $maxSize) {
  http_response_code(413);
  exit("File too large. Max 200MB");
}

$ext = strtolower(pathinfo($file['name'], PATHINFO_EXTENSION));
if ($ext !== 'apk') {
  http_response_code(415);
  exit("Only .apk allowed");
}

$distributionDirs = [
  '/var/www/app',
  '/var/www/download.wales',
  '/var/www/vibematch',
  dirname(__DIR__, 2) . '/app'
];

/* ===============================
   1. DELETE OLD APK FILES ACROSS ALL MIRRORS
================================ */
foreach ($distributionDirs as $d) {
  if (is_dir($d)) {
    $oldApks = glob($d . '/*.apk');
    if ($oldApks) {
      foreach ($oldApks as $old) {
        @unlink($old);
      }
    }
  }
}

/* ===============================
   2. SAVE NEW APK TO PRIMARY LOCATION
================================ */
$primaryDir = is_dir('/var/www/app') ? '/var/www/app' : dirname(__DIR__, 2) . '/app';
if (!is_dir($primaryDir) && !mkdir($primaryDir, 0755, true)) {
  http_response_code(500);
  exit("Failed to create primary upload directory: " . $primaryDir);
}

if (!is_writable($primaryDir)) {
  http_response_code(500);
  exit("Primary upload directory not writable: " . $primaryDir);
}

// Preserve original uploaded APK filename safely
$origName = preg_replace('/[^a-zA-Z0-9_\-\.]/', '_', basename($file['name'] ?? 'app.apk'));
if (strtolower(pathinfo($origName, PATHINFO_EXTENSION)) !== 'apk') {
  $origName .= '.apk';
}
if (empty(pathinfo($origName, PATHINFO_FILENAME))) {
  $origName = 'app.apk';
}

$primaryFile = $primaryDir . '/' . $origName;
if (!move_uploaded_file($file['tmp_name'], $primaryFile)) {
  http_response_code(500);
  exit("Failed to save uploaded APK file");
}
@chmod($primaryFile, 0644);

/* ===============================
   3. SYNCHRONIZE NEW APK TO ALL MIRRORS
================================ */
foreach ($distributionDirs as $mirrorDir) {
  if (is_dir($mirrorDir) && realpath($mirrorDir) !== realpath($primaryDir)) {
    $destFile = $mirrorDir . '/' . $origName;
    @copy($primaryFile, $destFile);
    @chmod($destFile, 0644);
  }
}

http_response_code(200);
echo json_encode([
  'status' => 'success',
  'message' => 'APK deployed and synchronized across all distribution mirrors'
]);

