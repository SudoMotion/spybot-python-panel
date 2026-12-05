<?php
/**
 * ZInject Telegram Channel Monitor - Webhook Endpoint
 * Receives real-time updates from Telegram and sends formatted notifications
 */

require_once __DIR__ . '/include/telegram_channel_monitor.php';

if (!headers_sent()) {
    header('Content-Type: application/json');
}

// Load state
$stateFile = __DIR__ . '/include/../storage/zinject_monitor_state.json';
$state = ['last_update_id' => 0, 'processed_messages' => []];

if (file_exists($stateFile)) {
    $content = file_get_contents($stateFile);
    $loaded = json_decode($content, true);
    if (is_array($loaded)) {
        $state = array_merge($state, $loaded);
    }
}

// Handle webhook POST request
if (($_SERVER['REQUEST_METHOD'] ?? '') === 'POST') {
    $rawInput = file_get_contents('php://input');
    $update = json_decode($rawInput, true);

    if (is_array($update)) {
        $processed = processZInjectUpdate($update, $state);

        // Save state
        $dir = dirname($stateFile);
        if (!is_dir($dir)) {
            mkdir($dir, 0755, true);
        }
        file_put_contents($stateFile, json_encode($state, JSON_PRETTY_PRINT));

        echo json_encode([
            'status' => $processed ? 'processed' : 'ignored',
            'processed' => $processed,
        ]);
        exit;
    }
}

// Handle GET requests for webhook management
if (isset($_GET['set_webhook'])) {
    $token = ZINJECT_BOT_TOKEN;
    if (empty($token)) {
        echo json_encode(['status' => 'error', 'message' => 'ZINJECT_BOT_TOKEN not configured']);
        exit;
    }

    $host = $_SERVER['HTTP_HOST'] ?? 'localhost';
    $webhookUrl = "https://{$host}/spyadmin/zinject_webhook.php";
    $api = "https://api.telegram.org/bot{$token}/setWebhook?url=" . urlencode($webhookUrl) . "&drop_pending_updates=false&allowed_updates=" . urlencode(json_encode(['message', 'channel_post', 'edited_message', 'edited_channel_post']));

    $res = @file_get_contents($api);
    echo $res ?: json_encode(['status' => 'error', 'message' => 'Failed to reach Telegram API']);
    exit;
}

if (isset($_GET['delete_webhook'])) {
    $token = ZINJECT_BOT_TOKEN;
    $api = "https://api.telegram.org/bot{$token}/deleteWebhook";
    $res = @file_get_contents($api);
    echo $res ?: json_encode(['status' => 'error', 'message' => 'Failed to reach Telegram API']);
    exit;
}

if (isset($_GET['webhook_info'])) {
    $token = ZINJECT_BOT_TOKEN;
    $api = "https://api.telegram.org/bot{$token}/getWebhookInfo";
    $res = @file_get_contents($api);
    echo $res ?: json_encode(['status' => 'error', 'message' => 'Failed to reach Telegram API']);
    exit;
}

if (isset($_GET['test'])) {
    // Test with sample messages
    testParsing();
    exit;
}

echo json_encode([
    'status' => 'active',
    'message' => 'ZInject Channel Monitor Webhook Ready',
    'endpoints' => [
        'set_webhook' => '?set_webhook=1',
        'delete_webhook' => '?delete_webhook=1',
        'webhook_info' => '?webhook_info=1',
        'test' => '?test=1',
    ]
]);