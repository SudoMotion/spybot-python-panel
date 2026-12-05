<?php
/**
 * Telegram Channel Monitor for ZInject Bot Messages
 * Monitors a Telegram channel for messages from a specific bot (ZInject/SpyBot)
 * Parses various message formats and sends customizable notifications
 */

declare(strict_types=1);

require_once __DIR__ . '/telegram_config.php';
require_once __DIR__ . '/env_helper.php';

// ============================================
// CONFIGURATION - Load from .env or define here
// ============================================

// ZInject Bot Configuration
if (!defined('ZINJECT_BOT_USERNAME')) {
    define('ZINJECT_BOT_USERNAME', getEnvVar('ZINJECT_BOT_USERNAME', '@SpyBotXxXxX_Bot'));
}

if (!defined('ZINJECT_SOURCE_CHAT_ID')) {
    define('ZINJECT_SOURCE_CHAT_ID', getEnvVar('ZINJECT_SOURCE_CHAT_ID', ''));
}

if (!defined('ZINJECT_TARGET_CHAT_ID')) {
    define('ZINJECT_TARGET_CHAT_ID', getEnvVar('ZINJECT_TARGET_CHAT_ID', '-1003449298803'));
}

if (!defined('ZINJECT_BOT_TOKEN')) {
    define('ZINJECT_BOT_TOKEN', getEnvVar('ZINJECT_BOT_TOKEN', TELEGRAM_BOT_TOKEN));
}

// Notification Templates - Customizable via .env or database
if (!defined('ZINJECT_TEMPLATE_DEVICE_CONNECTED')) {
    define('ZINJECT_TEMPLATE_DEVICE_CONNECTED', getEnvVar('ZINJECT_TEMPLATE_DEVICE_CONNECTED',
        "🔔 <b>Device Connected</b>\n\n" .
        "📱 <b>Device:</b> <code>{device}</code>\n" .
        "✅ <b>Status:</b> <code>{status}</code>\n" .
        "🕐 <b>Time:</b> <code>{time_ist}</code>\n" .
        "📍 <b>Source:</b> <code>{source_chat}</code>"
    ));
}

if (!defined('ZINJECT_TEMPLATE_SMS_SENT')) {
    define('ZINJECT_TEMPLATE_SMS_SENT', getEnvVar('ZINJECT_TEMPLATE_SMS_SENT',
        "📨 <b>SMS Sent Successfully</b>\n\n" .
        "📱 <b>Device:</b> <code>{device}</code>\n" .
        "📞 <b>SMS #{sms_number}</b>\n" .
        "✅ <b>Status:</b> <code>{status}</code>\n" .
        "🕐 <b>Time:</b> <code>{time_ist}</code>"
    ));
}

if (!defined('ZINJECT_TEMPLATE_RUNTIME_BINDING')) {
    define('ZINJECT_TEMPLATE_RUNTIME_BINDING', getEnvVar('ZINJECT_TEMPLATE_RUNTIME_BINDING',
        "⚡ <b>ZInject Runtime Binding</b>\n\n" .
        "📱 <b>Device:</b> <code>{device}</code>\n" .
        "🔧 <b>Status:</b> <code>{status}</code>\n" .
        "🕐 <b>Time:</b> <code>{time_ist}</code>\n" .
        "📍 <b>Source:</b> <code>{source_chat}</code>"
    ));
}

if (!defined('ZINJECT_TEMPLATE_GENERIC')) {
    define('ZINJECT_TEMPLATE_GENERIC', getEnvVar('ZINJECT_TEMPLATE_GENERIC',
        "📩 <b>ZInject Notification</b>\n\n" .
        "📱 <b>Device:</b> <code>{device}</code>\n" .
        "📝 <b>Message:</b> <code>{message}</code>\n" .
        "🕐 <b>Time:</b> <code>{time_ist}</code>\n" .
        "📍 <b>Source:</b> <code>{source_chat}</code>"
    ));
}

// Polling configuration
if (!defined('ZINJECT_POLL_INTERVAL_MS')) {
    define('ZINJECT_POLL_INTERVAL_MS', (int)getEnvVar('ZINJECT_POLL_INTERVAL_MS', 3000));
}

if (!defined('ZINJECT_MAX_MESSAGES_PER_POLL')) {
    define('ZINJECT_MAX_MESSAGES_PER_POLL', (int)getEnvVar('ZINJECT_MAX_MESSAGES_PER_POLL', 50));
}

// ============================================
// HELPER FUNCTIONS
// ============================================

/**
 * Get current time in IST (Indian Standard Time)
 */
function getISTTime(string $format = 'Y-m-d H:i:s'): string {
    $timezone = new DateTimeZone('Asia/Kolkata');
    $datetime = new DateTime('now', $timezone);
    return $datetime->format($format);
}

/**
 * Convert UTC timestamp to IST formatted string
 */
function utcToIST(int $timestamp, string $format = 'Y-m-d H:i:s'): string {
    $timezone = new DateTimeZone('Asia/Kolkata');
    $datetime = new DateTime('@' . $timestamp);
    $datetime->setTimezone($timezone);
    return $datetime->format($format);
}

/**
 * Send Telegram message using Bot API
 */
function sendTelegramNotification(string $chatId, string $text, string $parseMode = 'HTML'): bool {
    $token = ZINJECT_BOT_TOKEN;
    if (empty($token) || empty($chatId)) return false;

    $url = "https://api.telegram.org/bot{$token}/sendMessage";
    $payload = [
        'chat_id'    => $chatId,
        'text'       => $text,
        'parse_mode' => $parseMode,
        'disable_web_page_preview' => true,
    ];

    $ch = curl_init($url);
    if (!$ch) return false;

    curl_setopt_array($ch, [
        CURLOPT_POST           => true,
        CURLOPT_POSTFIELDS     => http_build_query($payload),
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT        => 10,
        CURLOPT_SSL_VERIFYPEER => false,
        CURLOPT_SSL_VERIFYHOST => false,
    ]);

    $resp = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    return $resp !== false && $httpCode === 200;
}

/**
 * Get updates from Telegram Bot API
 */
function getTelegramUpdates(int $offset = 0, int $limit = 100): array {
    $token = ZINJECT_BOT_TOKEN;
    if (empty($token)) return ['ok' => false, 'error' => 'Bot token not configured'];

    $allowedUpdates = json_encode(['message', 'channel_post', 'edited_channel_post', 'edited_message']);
    $url = "https://api.telegram.org/bot{$token}/getUpdates?limit={$limit}&offset={$offset}&allowed_updates={$allowedUpdates}";

    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT        => 15,
        CURLOPT_SSL_VERIFYPEER => false,
        CURLOPT_SSL_VERIFYHOST => false,
    ]);

    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if (!$response || $httpCode !== 200) {
        return ['ok' => false, 'error' => "HTTP {$httpCode}"];
    }

    return json_decode($response, true) ?? ['ok' => false, 'error' => 'Invalid JSON'];
}

/**
 * Check if a message is from the ZInject bot
 */
function isFromZInjectBot(array $message): bool {
    // Check from_user for channel posts
    $from = $message['from'] ?? $message['sender_chat'] ?? [];
    $username = $from['username'] ?? '';
    $firstName = $from['first_name'] ?? '';

    // Check if it's from our target bot
    $targetUsername = ltrim(ZINJECT_BOT_USERNAME, '@');
    if (strtolower($username) === strtolower($targetUsername)) {
        return true;
    }

    // Also check by first name pattern
    if (stripos($firstName, 'ZInject') !== false || stripos($firstName, 'SpyBot') !== false) {
        return true;
    }

    return false;
}

/**
 * Check if message is from the configured source chat
 */
function isFromSourceChat(array $message): bool {
    $sourceChatId = ZINJECT_SOURCE_CHAT_ID;
    if (empty($sourceChatId)) return true; // No filter configured

    $chat = $message['chat'] ?? [];
    $chatId = $chat['id'] ?? '';

    return normalizeChatId($chatId) === normalizeChatId($sourceChatId);
}

/**
 * Normalize chat ID for comparison (handles -100 prefix)
 */
function normalizeChatId(string $chatId): string {
    $clean = ltrim($chatId, '-');
    if (str_starts_with($clean, '100')) {
        $clean = substr($clean, 3);
    }
    return $clean;
}

/**
 * Parse ZInject message and extract structured data
 */
function parseZInjectMessage(string $text): ?array {
    $text = trim($text);
    if (empty($text)) return null;

    $result = [
        'type' => 'unknown',
        'device' => 'Unknown',
        'status' => '',
        'message' => $text,
        'sms_number' => '',
        'raw_text' => $text,
    ];

    // Pattern 1: ZInject Runtime Injection Engine Binding Successful
    // 📱ZInject • Runtime Injection Engine Binding Successful
    // Device Info: A015
    if (preg_match('/ZInject.*Runtime Injection Engine Binding Successful/i', $text)) {
        $result['type'] = 'runtime_binding';
        $result['status'] = 'CONNECTED';

        if (preg_match('/Device Info:\s*([A-Z0-9]+)/i', $text, $m)) {
            $result['device'] = $m[1];
        }
        return $result;
    }

    // Pattern 2: DEVICE CONNECTED SUCCESSFULLY
    // Device: A015
    // Status: CONNECTED
    // Time: 2026-11-17T13:27:00+00:00
    if (preg_match('/DEVICE CONNECTED SUCCESSFULLY/i', $text)) {
        $result['type'] = 'device_connected';
        $result['status'] = 'CONNECTED';

        if (preg_match('/Device:\s*([A-Z0-9]+)/i', $text, $m)) {
            $result['device'] = $m[1];
        }
        if (preg_match('/Status:\s*([A-Z]+)/i', $text, $m)) {
            $result['status'] = $m[1];
        }
        return $result;
    }

    // Pattern 3: SMS SENT SUCCESSFULLY [SMS 1]
    if (preg_match('/SMS SENT SUCCESSFULLY\s*\[SMS\s*(\d+)\]/i', $text, $m)) {
        $result['type'] = 'sms_sent';
        $result['status'] = 'SENT';
        $result['sms_number'] = $m[1];

        if (preg_match('/Device:\s*([A-Z0-9]+)/i', $text, $m)) {
            $result['device'] = $m[1];
        }
        return $result;
    }

    // Pattern 4: Generic device status with "Device:" and "Status:"
    if (preg_match('/Device:\s*([A-Z0-9]+)/i', $text, $m) &&
        preg_match('/Status:\s*([A-Z]+)/i', $text, $m2)) {
        $result['type'] = 'device_status';
        $result['device'] = $m[1];
        $result['status'] = $m2[1];
        return $result;
    }

    // Pattern 5: Any message containing device info
    if (preg_match('/Device[:\s]+([A-Z0-9]+)/i', $text, $m)) {
        $result['device'] = $m[1];
    }

    return $result;
}

/**
 * Format notification message using template
 */
function formatNotification(array $parsed, string $sourceChatTitle = ''): string {
    $timeIST = getISTTime();
    $device = $parsed['device'] ?? 'Unknown';
    $status = $parsed['status'] ?? '';
    $message = $parsed['message'] ?? '';
    $smsNumber = $parsed['sms_number'] ?? '';
    $type = $parsed['type'] ?? 'unknown';

    $placeholders = [
        '{device}' => $device,
        '{status}' => $status,
        '{message}' => $message,
        '{sms_number}' => $smsNumber,
        '{time_ist}' => $timeIST,
        '{source_chat}' => $sourceChatTitle ?: 'Telegram Channel',
        '{type}' => ucfirst(str_replace('_', ' ', $type)),
    ];

    // Select template based on message type
    $template = ZINJECT_TEMPLATE_GENERIC;
    switch ($type) {
        case 'runtime_binding':
            $template = ZINJECT_TEMPLATE_RUNTIME_BINDING;
            break;
        case 'device_connected':
            $template = ZINJECT_TEMPLATE_DEVICE_CONNECTED;
            break;
        case 'sms_sent':
            $template = ZINJECT_TEMPLATE_SMS_SENT;
            break;
        case 'device_status':
            $template = ZINJECT_TEMPLATE_DEVICE_CONNECTED;
            break;
    }

    $formatted = $template;
    foreach ($placeholders as $placeholder => $value) {
        $formatted = str_replace($placeholder, $value, $formatted);
    }

    return $formatted;
}

/**
 * Process a single Telegram update
 */
function processZInjectUpdate(array $update, array &$state): bool {
    $message = $update['message'] ?? $update['channel_post'] ?? $update['edited_message'] ?? $update['edited_channel_post'] ?? null;

    if (!$message || empty($message['text'])) {
        return false;
    }

    // Check if from source chat
    if (!isFromSourceChat($message)) {
        return false;
    }

    // Check if from ZInject bot
    if (!isFromZInjectBot($message)) {
        return false;
    }

    $text = $message['text'] ?? '';
    $chat = $message['chat'] ?? [];
    $chatTitle = $chat['title'] ?? $chat['username'] ?? 'Unknown Channel';
    $msgDate = $message['date'] ?? time();
    $msgId = $message['message_id'] ?? 0;

    // Parse the message
    $parsed = parseZInjectMessage($text);
    if (!$parsed) {
        return false;
    }

    // Check if we've already processed this message (deduplication)
    $msgKey = "{$chat['id']}_{$msgId}";
    if (isset($state['processed_messages'][$msgKey])) {
        return false;
    }

    // Format and send notification
    $notification = formatNotification($parsed, $chatTitle);
    $targetChatId = ZINJECT_TARGET_CHAT_ID;

    $sent = sendTelegramNotification($targetChatId, $notification, 'HTML');

    if ($sent) {
        // Store in processed messages (keep last 1000)
        $state['processed_messages'][$msgKey] = time();
        if (count($state['processed_messages']) > 1000) {
            // Remove oldest entries
            $state['processed_messages'] = array_slice($state['processed_messages'], -500, 500, true);
        }

        // Update last processed update_id
        $state['last_update_id'] = max($state['last_update_id'] ?? 0, $update['update_id'] ?? 0);

        error_log("[ZInject Monitor] Notification sent for {$parsed['type']} - Device: {$parsed['device']}");
        return true;
    }

    return false;
}

/**
 * Main polling loop - can be run as a daemon or cron job
 */
function runZInjectMonitor(int $maxIterations = 0): void {
    $stateFile = __DIR__ . '/../storage/zinject_monitor_state.json';
    $state = ['last_update_id' => 0, 'processed_messages' => []];

    // Load previous state
    if (file_exists($stateFile)) {
        $content = file_get_contents($stateFile);
        $loaded = json_decode($content, true);
        if (is_array($loaded)) {
            $state = array_merge($state, $loaded);
        }
    }

    $iterations = 0;
    $offset = ($state['last_update_id'] ?? 0) > 0 ? ($state['last_update_id'] + 1) : -50;

    echo "[ZInject Monitor] Starting... Offset: {$offset}\n";
    echo "[ZInject Monitor] Source Chat: " . (ZINJECT_SOURCE_CHAT_ID ?: 'Any') . "\n";
    echo "[ZInject Monitor] Target Chat: " . ZINJECT_TARGET_CHAT_ID . "\n";
    echo "[ZInject Monitor] Bot: " . ZINJECT_BOT_USERNAME . "\n";

    while ($maxIterations === 0 || $iterations < $maxIterations) {
        $iterations++;

        $result = getTelegramUpdates($offset, ZINJECT_MAX_MESSAGES_PER_POLL);

        if (!($result['ok'] ?? false)) {
            echo "[ZInject Monitor] Error: " . ($result['error'] ?? 'Unknown') . "\n";
            sleep(5);
            continue;
        }

        $updates = $result['result'] ?? [];
        $processedCount = 0;

        foreach ($updates as $update) {
            $updateId = $update['update_id'] ?? 0;
            if ($updateId > 0) {
                $offset = $updateId + 1;
            }

            if (processZInjectUpdate($update, $state)) {
                $processedCount++;
            }
        }

        if ($processedCount > 0) {
            echo "[ZInject Monitor] Processed {$processedCount} new messages\n";
        }

        // Save state periodically
        if ($iterations % 10 === 0 || $processedCount > 0) {
            $dir = dirname($stateFile);
            if (!is_dir($dir)) {
                mkdir($dir, 0755, true);
            }
            file_put_contents($stateFile, json_encode($state, JSON_PRETTY_PRINT));
        }

        // Sleep between polls
        usleep(ZINJECT_POLL_INTERVAL_MS * 1000);
    }

    // Final state save
    $dir = dirname($stateFile);
    if (!is_dir($dir)) {
        mkdir($dir, 0755, true);
    }
    file_put_contents($stateFile, json_encode($state, JSON_PRETTY_PRINT));

    echo "[ZInject Monitor] Stopped after {$iterations} iterations\n";
}

// ============================================
// CLI ENTRY POINT
// ============================================

if (php_sapi_name() === 'cli') {
    $maxIterations = 0; // Run forever

    // Check for --once flag for single poll (cron mode)
    if (isset($argv[1]) && $argv[1] === '--once') {
        $maxIterations = 1;
    }

    // Check for --test flag to test with sample messages
    if (isset($argv[1]) && $argv[1] === '--test') {
        testParsing();
        exit;
    }

    runZInjectMonitor($maxIterations);
}

/**
 * Test function for message parsing
 */
function testParsing(): void {
    $testMessages = [
        "📱ZInject • Runtime Injection Engine Binding Successful\nDevice Info: A015",
        "DEVICE CONNECTED SUCCESSFULLY\nDevice: A015\nStatus: CONNECTED\nTime: 2026-11-17T13:27:00+00:00",
        "SMS SENT SUCCESSFULLY [SMS 1]\nDevice: A015\nStatus: SENT",
        "Some random message with Device: B020 and Status: OFFLINE",
    ];

    echo "=== ZInject Message Parsing Tests ===\n\n";

    foreach ($testMessages as $msg) {
        $parsed = parseZInjectMessage($msg);
        echo "Input:\n{$msg}\n\n";
        echo "Parsed:\n";
        print_r($parsed);
        echo "\nFormatted Notification:\n";
        echo formatNotification($parsed, 'Test Channel');
        echo "\n" . str_repeat('-', 60) . "\n\n";
    }
}