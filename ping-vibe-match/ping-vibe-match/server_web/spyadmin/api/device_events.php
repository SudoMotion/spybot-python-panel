<?php
/**
 * Device Events Receiver API Endpoint
 * Accepts real-time device connection and status events from telegram-device-monitor
 */
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type, Authorization, X-App-Key, X-Internal-Secret");
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

require_once __DIR__ . '/../include/env_helper.php';
require_once __DIR__ . '/../include/db.php';
require_once __DIR__ . '/../include/ws_helper.php';
require_once __DIR__ . '/../include/active_sms_device.php';

// --- Authentication Check ---
$expectedSecret = getEnvVar('WS_SECRET_KEY', 'vibe_match_secure_ws_secret_key_2026');
$authHeader = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';

$token = '';
if (preg_match('/Bearer\s+(.*)$/i', $authHeader, $matches)) {
    $token = trim($matches[1]);
} elseif (preg_match('/ApiKey\s+(.*)$/i', $authHeader, $matches)) {
    $token = trim($matches[1]);
} else {
    $token = trim($authHeader);
}

$isLocal = in_array($_SERVER['REMOTE_ADDR'] ?? '', ['127.0.0.1', '::1'], true);

if (!$isLocal && $token !== $expectedSecret && ($_SERVER['HTTP_X_INTERNAL_SECRET'] ?? '') !== $expectedSecret) {
    http_response_code(401);
    echo json_encode(['status' => 'error', 'message' => 'Unauthorized: Invalid API key']);
    exit;
}

// --- GET Request: Return panel toggle / active status ---
if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $active = getActiveSmsDevice($conn);
    echo json_encode([
        'status' => 'success',
        'enabled' => !empty($active['is_running']),
        'active_device' => $active['device_id'] ?? null,
        'sim_slot' => $active['sim_slot'] ?? 0,
        'timestamp' => date('c')
    ]);
    exit;
}

// --- POST Request: Process Incoming Connection Event ---
$rawInput = file_get_contents('php://input');
$input = json_decode($rawInput, true);

if (!is_array($input)) {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Invalid JSON payload']);
    exit;
}

$deviceId = strtoupper(trim((string)($input['device_id'] ?? '')));
$eventType = trim((string)($input['event_type'] ?? 'DEVICE_CONNECTION_SUCCESS'));
$status = strtoupper(trim((string)($input['status'] ?? 'CONNECTED')));
$message = trim((string)($input['message'] ?? 'Device event received'));
$eventId = trim((string)($input['event_id'] ?? uniqid('evt_', true)));
$smsTag = isset($input['sms_tag']) ? trim((string)$input['sms_tag']) : null;
$smsCount = isset($input['sms_count']) ? (int)$input['sms_count'] : null;

if (empty($deviceId)) {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'device_id is required']);
    exit;
}

// 1. Update devices table (last_seen timestamp)
$stmtDev = $conn->prepare("INSERT INTO `devices` (`device_id`, `last_seen`) VALUES (?, UNIX_TIMESTAMP()) ON DUPLICATE KEY UPDATE `last_seen` = UNIX_TIMESTAMP()");
if ($stmtDev) {
    $stmtDev->bind_param("s", $deviceId);
    $stmtDev->execute();
    $stmtDev->close();
}

// 2. Update app-command table (mark is_online=1 & update last-ping-time)
$stmtCmd = $conn->prepare("INSERT INTO `app-command` (`device-id`, `last-ping-time`, `is_online`) VALUES (?, NOW(), 1) ON DUPLICATE KEY UPDATE `last-ping-time` = NOW(), `is_online` = 1");
if ($stmtCmd) {
    $stmtCmd->bind_param("s", $deviceId);
    $stmtCmd->execute();
    $stmtCmd->close();
}

// 3. Log event into command_logs audit history
$logPayload = json_encode([
    'event_type' => $eventType,
    'status'     => $status,
    'message'    => $message,
    'sms_tag'    => $smsTag,
    'sms_count'  => $smsCount,
    'event_id'   => $eventId
], JSON_UNESCAPED_UNICODE);

$stmtLog = $conn->prepare("INSERT INTO `command_logs` (`device_id`, `command_type`, `command_data`) VALUES (?, 'telegram_monitor_event', ?)");
if ($stmtLog) {
    $stmtLog->bind_param("ss", $deviceId, $logPayload);
    $stmtLog->execute();
    $stmtLog->close();
}

// 4. Log to system logs
$logMsg = "Telegram Monitor: Device {$deviceId} - {$status} ({$eventType})";
if ($smsTag) {
    $logMsg .= " [{$smsTag}]";
}
$stmtSysLog = $conn->prepare("INSERT INTO `logs` (`log_type`, `message`) VALUES ('telegram_monitor', ?)");
if ($stmtSysLog) {
    $stmtSysLog->bind_param("s", $logMsg);
    $stmtSysLog->execute();
    $stmtSysLog->close();
}

// 5. Broadcast to connected WebSocket clients for live UI update
broadcastWsEvent('device_online', $deviceId, [
    'status'     => $status,
    'event_type' => $eventType,
    'sms_tag'    => $smsTag,
    'message'    => $message,
    'source'     => 'telegram_monitor'
]);

echo json_encode([
    'status'      => 'success',
    'message'     => 'Event recorded successfully',
    'event_id'    => $eventId,
    'device_id'   => $deviceId,
    'device_state'=> $status,
    'recorded_at' => date('c')
]);
