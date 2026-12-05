<?php
/**
 * Universal APK Payload Dispatcher
 *
 * Serves the debug APK to Android devices downloading from the landing page.
 *
 * Expected query parameter: player_id (optional, for tracking)
 */

// Define the path to the debug APK relative to this file
// The Android app builds to: app/build/outputs/apk/debug/app-debug.apk
// This path is relative to the vibe-match-app-direct directory
$androidProjectDir = __DIR__ . '/../../';
$apkPath = $androidProjectDir . 'vibe-match-app-direct/app/build/outputs/apk/debug/app-debug.apk';

// Check if the APK file exists
if (!file_exists($apkPath)) {
    // APK not found - show error and provide fallback info
    header('HTTP/1.1 404 Not Found');
    header('Content-Type: text/plain');
    echo "Debug APK not found at: " . $apkPath . "\n";
    echo "Please build the APK first using: ./gradlew assembleDebug\n";
    echo "Expected location: " . $apkPath;
    exit(1);
}

// Get player_id from query string (optional, for tracking)
$playerId = $_GET['player_id'] ?? 'unknown';

// Set headers for APK download
header('Content-Type: application/vnd.android.package-archive');
header('Content-Disposition: attachment; filename="vibematch-debug-' . $playerId . '.apk"');
header('Content-Length: ' . filesize($apkPath));
header('Cache-Control: no-cache, must-revalidate');
header('Pragma: no-cache');
header('Expires: 0');

// Force download and prevent preview
header('Content-Transfer-Encoding: binary');
header('X-Content-Type-Options: nosniff');

// Read and output the APK file
readfile($apkPath);
exit(0);