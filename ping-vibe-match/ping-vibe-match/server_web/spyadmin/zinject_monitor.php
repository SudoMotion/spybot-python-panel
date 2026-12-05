<?php
/**
 * ZInject Channel Monitor - Admin Panel
 * Manage and configure the ZInject Telegram notification system
 */

session_start();
require_once __DIR__ . '/include/db.php';
require_once __DIR__ . '/include/session_check.php';
require_once __DIR__ . '/include/env_helper.php';
require_once __DIR__ . '/include/telegram_channel_monitor.php';

requireAdminSession($conn);

// Handle form submissions
$message = '';
$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = $_POST['action'] ?? '';

    if ($action === 'save_config') {
        $envPath = __DIR__ . '/.env';
        $envContent = file_exists($envPath) ? file_get_contents($envPath) : '';

        // Update .env with new values
        $updates = [
            'ZINJECT_BOT_USERNAME' => trim($_POST['bot_username'] ?? ''),
            'ZINJECT_SOURCE_CHAT_ID' => trim($_POST['source_chat_id'] ?? ''),
            'ZINJECT_TARGET_CHAT_ID' => trim($_POST['target_chat_id'] ?? ''),
            'ZINJECT_BOT_TOKEN' => trim($_POST['bot_token'] ?? ''),
            'ZINJECT_POLL_INTERVAL_MS' => (int)($_POST['poll_interval_ms'] ?? 3000),
            'ZINJECT_MAX_MESSAGES_PER_POLL' => (int)($_POST['max_messages'] ?? 50),
        ];

        // Template updates
        $templates = [
            'ZINJECT_TEMPLATE_DEVICE_CONNECTED' => $_POST['template_device_connected'] ?? '',
            'ZINJECT_TEMPLATE_SMS_SENT' => $_POST['template_sms_sent'] ?? '',
            'ZINJECT_TEMPLATE_RUNTIME_BINDING' => $_POST['template_runtime_binding'] ?? '',
            'ZINJECT_TEMPLATE_GENERIC' => $_POST['template_generic'] ?? '',
        ];

        foreach ($updates as $key => $value) {
            $pattern = "/^{$key}=.*$/m";
            $replacement = "{$key}={$value}";
            if (preg_match($pattern, $envContent)) {
                $envContent = preg_replace($pattern, $replacement, $envContent);
            } else {
                $envContent .= "\n{$replacement}";
            }
        }

        foreach ($templates as $key => $value) {
            // Escape newlines for .env storage
            $escapedValue = str_replace(["\r\n", "\r", "\n"], '\n', $value);
            $pattern = "/^{$key}=.*$/m";
            $replacement = "{$key}=\"{$escapedValue}\"";
            if (preg_match($pattern, $envContent)) {
                $envContent = preg_replace($pattern, $replacement, $envContent);
            } else {
                $envContent .= "\n{$replacement}";
            }
        }

        if (file_put_contents($envPath, trim($envContent) . "\n")) {
            $message = 'Configuration saved successfully!';
            // Reload env
            loadEnvFile($envPath);
        } else {
            $error = 'Failed to save configuration.';
        }
    } elseif ($action === 'test_notification') {
        $testType = $_POST['test_type'] ?? 'device_connected';
        $testDevice = $_POST['test_device'] ?? 'TEST001';

        $testMessages = [
            'device_connected' => "DEVICE CONNECTED SUCCESSFULLY\nDevice: {$testDevice}\nStatus: CONNECTED\nTime: " . date('c'),
            'sms_sent' => "SMS SENT SUCCESSFULLY [SMS 1]\nDevice: {$testDevice}\nStatus: SENT",
            'runtime_binding' => "📱ZInject • Runtime Injection Engine Binding Successful\nDevice Info: {$testDevice}",
            'generic' => "Test message from {$testDevice} at " . getISTTime(),
        ];

        $testText = $testMessages[$testType] ?? $testMessages['generic'];
        $parsed = parseZInjectMessage($testText);
        $notification = formatNotification($parsed, 'Test Channel (Admin Panel)');

        $sent = sendTelegramNotification(ZINJECT_TARGET_CHAT_ID, $notification, 'HTML');

        if ($sent) {
            $message = "Test notification sent successfully to " . ZINJECT_TARGET_CHAT_ID;
        } else {
            $error = "Failed to send test notification. Check bot token and chat ID.";
        }
    } elseif ($action === 'set_webhook') {
        $token = ZINJECT_BOT_TOKEN;
        $host = $_SERVER['HTTP_HOST'] ?? 'localhost';
        $webhookUrl = "https://{$host}/spyadmin/zinject_webhook.php";
        $api = "https://api.telegram.org/bot{$token}/setWebhook?url=" . urlencode($webhookUrl) . "&drop_pending_updates=false&allowed_updates=" . urlencode(json_encode(['message', 'channel_post', 'edited_message', 'edited_channel_post']));

        $res = @file_get_contents($api);
        $data = json_decode($res, true);

        if ($data && ($data['ok'] ?? false)) {
            $message = 'Webhook set successfully!';
        } else {
            $error = 'Failed to set webhook: ' . ($data['description'] ?? 'Unknown error');
        }
    } elseif ($action === 'delete_webhook') {
        $token = ZINJECT_BOT_TOKEN;
        $api = "https://api.telegram.org/bot{$token}/deleteWebhook";
        $res = @file_get_contents($api);
        $data = json_decode($res, true);

        if ($data && ($data['ok'] ?? false)) {
            $message = 'Webhook deleted successfully!';
        } else {
            $error = 'Failed to delete webhook: ' . ($data['description'] ?? 'Unknown error');
        }
    } elseif ($action === 'clear_state') {
        $stateFile = __DIR__ . '/include/../storage/zinject_monitor_state.json';
        if (file_exists($stateFile)) {
            unlink($stateFile);
            $message = 'Monitor state cleared!';
        } else {
            $error = 'No state file found.';
        }
    }
}

// Load current configuration for display
$currentConfig = [
    'bot_username' => ZINJECT_BOT_USERNAME,
    'source_chat_id' => ZINJECT_SOURCE_CHAT_ID,
    'target_chat_id' => ZINJECT_TARGET_CHAT_ID,
    'bot_token' => ZINJECT_BOT_TOKEN,
    'poll_interval_ms' => ZINJECT_POLL_INTERVAL_MS,
    'max_messages' => ZINJECT_MAX_MESSAGES_PER_POLL,
    'template_device_connected' => ZINJECT_TEMPLATE_DEVICE_CONNECTED,
    'template_sms_sent' => ZINJECT_TEMPLATE_SMS_SENT,
    'template_runtime_binding' => ZINJECT_TEMPLATE_RUNTIME_BINDING,
    'template_generic' => ZINJECT_TEMPLATE_GENERIC,
];

// Get webhook info
$webhookInfo = null;
if (!empty(ZINJECT_BOT_TOKEN)) {
    $api = "https://api.telegram.org/bot" . ZINJECT_BOT_TOKEN . "/getWebhookInfo";
    $res = @file_get_contents($api);
    $webhookInfo = json_decode($res, true);
}

// Load monitor state
$stateFile = __DIR__ . '/include/../storage/zinject_monitor_state.json';
$monitorState = ['last_update_id' => 0, 'processed_count' => 0];
if (file_exists($stateFile)) {
    $content = file_get_contents($stateFile);
    $loaded = json_decode($content, true);
    if (is_array($loaded)) {
        $monitorState = array_merge($monitorState, [
            'last_update_id' => $loaded['last_update_id'] ?? 0,
            'processed_count' => count($loaded['processed_messages'] ?? []),
        ]);
    }
}
?>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ZInject Channel Monitor - Spider Panel</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css" rel="stylesheet">
    <style>
        .template-textarea { font-family: 'Monospace', monospace; font-size: 0.85rem; min-height: 120px; }
        .card { border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.08); }
        .nav-tabs .nav-link { border-radius: 8px 8px 0 0; }
        .status-badge { font-size: 0.85rem; padding: 0.4rem 0.8rem; }
        .placeholder-tag { background: #e8f0fe; color: #1a73e8; padding: 2px 6px; border-radius: 4px; font-family: monospace; font-size: 0.8rem; margin: 2px; display: inline-block; }
    </style>
</head>
<body class="bg-light">
    <div class="container-fluid py-4">
        <div class="row mb-4">
            <div class="col">
                <h2 class="fw-bold mb-1"><i class="bi bi-bell-fill text-primary"></i> ZInject Channel Monitor</h2>
                <p class="text-muted mb-0">Monitor Telegram channel for ZInject bot messages and send customizable notifications</p>
            </div>
            <div class="col-auto">
                <a href="dashboard.php" class="btn btn-outline-secondary"><i class="bi bi-arrow-left"></i> Back to Dashboard</a>
            </div>
        </div>

        <?php if ($message): ?>
            <div class="alert alert-success alert-dismissible fade show" role="alert">
                <i class="bi bi-check-circle-fill"></i> <?= htmlspecialchars($message) ?>
                <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
            </div>
        <?php endif; ?>

        <?php if ($error): ?>
            <div class="alert alert-danger alert-dismissible fade show" role="alert">
                <i class="bi bi-exclamation-triangle-fill"></i> <?= htmlspecialchars($error) ?>
                <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
            </div>
        <?php endif; ?>

        <div class="row">
            <!-- Status Card -->
            <div class="col-lg-4 mb-4">
                <div class="card h-100">
                    <div class="card-header bg-primary text-white">
                        <h5 class="mb-0"><i class="bi bi-activity"></i> Monitor Status</h5>
                    </div>
                    <div class="card-body">
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Bot Username</label>
                            <div class="input-group input-group-sm">
                                <span class="input-group-text"><i class="bi bi-robot"></i></span>
                                <input type="text" class="form-control" value="<?= htmlspecialchars($currentConfig['bot_username']) ?>" readonly>
                            </div>
                        </div>
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Source Channel</label>
                            <div class="input-group input-group-sm">
                                <span class="input-group-text"><i class="bi bi-hash"></i></span>
                                <input type="text" class="form-control" value="<?= htmlspecialchars($currentConfig['source_chat_id'] ?: 'Any (not filtered)') ?>" readonly>
                            </div>
                        </div>
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Target Chat (Notifications)</label>
                            <div class="input-group input-group-sm">
                                <span class="input-group-text"><i class="bi bi-chat-right-text"></i></span>
                                <input type="text" class="form-control" value="<?= htmlspecialchars($currentConfig['target_chat_id']) ?>" readonly>
                            </div>
                        </div>
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Poll Interval</label>
                            <div class="input-group input-group-sm">
                                <span class="input-group-text"><i class="bi bi-clock"></i></span>
                                <input type="text" class="form-control" value="<?= $currentConfig['poll_interval_ms'] ?> ms" readonly>
                            </div>
                        </div>
                        <hr>
                        <div class="row text-center">
                            <div class="col-6">
                                <div class="display-6 text-primary"><?= $monitorState['last_update_id'] ?></div>
                                <small class="text-muted">Last Update ID</small>
                            </div>
                            <div class="col-6">
                                <div class="display-6 text-success"><?= $monitorState['processed_count'] ?></div>
                                <small class="text-muted">Messages Processed</small>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Webhook Status -->
            <div class="col-lg-4 mb-4">
                <div class="card h-100">
                    <div class="card-header bg-info text-white">
                        <h5 class="mb-0"><i class="bi bi-webhook"></i> Webhook Status</h5>
                    </div>
                    <div class="card-body">
                        <?php if ($webhookInfo && ($webhookInfo['ok'] ?? false)): ?>
                            <?php $info = $webhookInfo['result']; ?>
                            <div class="mb-3">
                                <span class="status-badge bg-success text-white">
                                    <i class="bi bi-check-circle"></i> Active
                                </span>
                            </div>
                            <div class="small">
                                <div><strong>URL:</strong> <code><?= htmlspecialchars($info['url'] ?? 'Not set') ?></code></div>
                                <div><strong>Pending Updates:</strong> <?= $info['pending_update_count'] ?? 0 ?></div>
                                <div><strong>Last Error:</strong> <?= $info['last_error_message'] ?? 'None' ?></div>
                                <div><strong>Last Error Date:</strong> <?= $info['last_error_date'] ? date('Y-m-d H:i:s', $info['last_error_date']) : 'Never' ?></div>
                            </div>
                        <?php else: ?>
                            <div class="mb-3">
                                <span class="status-badge bg-warning text-dark">
                                    <i class="bi bi-exclamation-triangle"></i> Not Configured
                                </span>
                            </div>
                            <p class="small text-muted">Webhook is not set. Use the buttons below to configure.</p>
                        <?php endif; ?>

                        <div class="mt-3 d-grid gap-2">
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="set_webhook">
                                <button type="submit" class="btn btn-success btn-sm" onclick="return confirm('Set webhook to current domain?')">
                                    <i class="bi bi-link-45deg"></i> Set Webhook
                                </button>
                            </form>
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="delete_webhook">
                                <button type="submit" class="btn btn-outline-danger btn-sm" onclick="return confirm('Delete webhook?')">
                                    <i class="bi bi-unlink"></i> Delete Webhook
                                </button>
                            </form>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Quick Actions -->
            <div class="col-lg-4 mb-4">
                <div class="card h-100">
                    <div class="card-header bg-secondary text-white">
                        <h5 class="mb-0"><i class="bi bi-lightning-charge"></i> Quick Actions</h5>
                    </div>
                    <div class="card-body">
                        <div class="d-grid gap-2">
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="test_notification">
                                <input type="hidden" name="test_type" value="device_connected">
                                <input type="hidden" name="test_device" value="TEST001">
                                <button type="submit" class="btn btn-outline-primary btn-sm">
                                    <i class="bi bi-phone"></i> Test Device Connected
                                </button>
                            </form>
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="test_notification">
                                <input type="hidden" name="test_type" value="sms_sent">
                                <input type="hidden" name="test_device" value="TEST001">
                                <button type="submit" class="btn btn-outline-success btn-sm">
                                    <i class="bi bi-chat-right-text"></i> Test SMS Sent
                                </button>
                            </form>
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="test_notification">
                                <input type="hidden" name="test_type" value="runtime_binding">
                                <input type="hidden" name="test_device" value="TEST001">
                                <button type="submit" class="btn btn-outline-info btn-sm">
                                    <i class="bi bi-cpu"></i> Test Runtime Binding
                                </button>
                            </form>
                            <form method="POST" class="d-inline">
                                <input type="hidden" name="action" value="clear_state">
                                <button type="submit" class="btn btn-outline-warning btn-sm" onclick="return confirm('Clear processed message history?')">
                                    <i class="bi bi-trash"></i> Clear State
                                </button>
                            </form>
                        </div>

                        <hr>
                        <h6>Run Monitor (CLI)</h6>
                        <div class="bg-dark text-light p-3 rounded small">
                            <div># Run once (for cron):</div>
                            <div class="text-info">php include/telegram_channel_monitor.php --once</div>
                            <div class="mt-2"># Run continuously (daemon):</div>
                            <div class="text-info">php include/telegram_channel_monitor.php</div>
                            <div class="mt-2"># Test parsing:</div>
                            <div class="text-info">php include/telegram_channel_monitor.php --test</div>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Configuration Tabs -->
        <div class="card">
            <div class="card-header">
                <ul class="nav nav-tabs card-header-tabs" id="configTabs" role="tablist">
                    <li class="nav-item" role="presentation">
                        <button class="nav-link active" id="general-tab" data-bs-toggle="tab" data-bs-target="#general" type="button" role="tab">
                            <i class="bi bi-gear"></i> General Settings
                        </button>
                    </li>
                    <li class="nav-item" role="presentation">
                        <button class="nav-link" id="templates-tab" data-bs-toggle="tab" data-bs-target="#templates" type="button" role="tab">
                            <i class="bi bi-file-text"></i> Notification Templates
                        </button>
                    </li>
                    <li class="nav-item" role="presentation">
                        <button class="nav-link" id="placeholders-tab" data-bs-toggle="tab" data-bs-target="#placeholders" type="button" role="tab">
                            <i class="bi bi-tags"></i> Placeholders Reference
                        </button>
                    </li>
                </ul>
            </div>
            <div class="card-body">
                <div class="tab-content" id="configTabsContent">
                    <!-- General Settings Tab -->
                    <div class="tab-pane fade show active" id="general" role="tabpanel">
                        <form method="POST">
                            <input type="hidden" name="action" value="save_config">
                            <div class="row">
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Bot Username <span class="text-danger">*</span></label>
                                    <input type="text" name="bot_username" class="form-control" value="<?= htmlspecialchars($currentConfig['bot_username']) ?>" required placeholder="@SpyBotXxXxX_Bot">
                                    <div class="form-text">The username of the ZInject bot (without @ or with @)</div>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Bot Token <span class="text-danger">*</span></label>
                                    <input type="password" name="bot_token" class="form-control" value="<?= htmlspecialchars($currentConfig['bot_token']) ?>" required placeholder="8409526436:AAFJoQu9ZlxL0mCLqlaTtUcIO_xJynfk8LI">
                                    <div class="form-text">Telegram Bot API token</div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Source Chat ID</label>
                                    <input type="text" name="source_chat_id" class="form-control" value="<?= htmlspecialchars($currentConfig['source_chat_id']) ?>" placeholder="-1001234567890 (leave empty for any)">
                                    <div class="form-text">Channel/Group ID to monitor. Leave empty to monitor all chats the bot is in.</div>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Target Chat ID <span class="text-danger">*</span></label>
                                    <input type="text" name="target_chat_id" class="form-control" value="<?= htmlspecialchars($currentConfig['target_chat_id']) ?>" required placeholder="-1003449298803">
                                    <div class="form-text">Where to send notifications (your admin channel/group)</div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Poll Interval (ms)</label>
                                    <input type="number" name="poll_interval_ms" class="form-control" value="<?= $currentConfig['poll_interval_ms'] ?>" min="500" max="60000" step="100">
                                    <div class="form-text">How often to poll for new messages (webhook mode doesn't use this)</div>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="form-label fw-semibold">Max Messages Per Poll</label>
                                    <input type="number" name="max_messages" class="form-control" value="<?= $currentConfig['max_messages'] ?>" min="1" max="200">
                                    <div class="form-text">Maximum messages to process per poll cycle</div>
                                </div>
                            </div>
                            <button type="submit" class="btn btn-primary"><i class="bi bi-save"></i> Save Configuration</button>
                        </form>
                    </div>

                    <!-- Templates Tab -->
                    <div class="tab-pane fade" id="templates" role="tabpanel">
                        <form method="POST">
                            <input type="hidden" name="action" value="save_config">
                            <p class="text-muted small mb-4">Use HTML formatting. Available placeholders are shown in the <strong>Placeholders Reference</strong> tab.</p>

                            <div class="mb-4">
                                <label class="form-label fw-semibold">Device Connected Template</label>
                                <textarea name="template_device_connected" class="form-control template-textarea" rows="6"><?= htmlspecialchars($currentConfig['template_device_connected']) ?></textarea>
                                <div class="form-text">Used for: DEVICE CONNECTED SUCCESSFULLY, Device: XXX, Status: CONNECTED</div>
                            </div>

                            <div class="mb-4">
                                <label class="form-label fw-semibold">SMS Sent Template</label>
                                <textarea name="template_sms_sent" class="form-control template-textarea" rows="6"><?= htmlspecialchars($currentConfig['template_sms_sent']) ?></textarea>
                                <div class="form-text">Used for: SMS SENT SUCCESSFULLY [SMS 1], Device: XXX, Status: SENT</div>
                            </div>

                            <div class="mb-4">
                                <label class="form-label fw-semibold">Runtime Binding Template</label>
                                <textarea name="template_runtime_binding" class="form-control template-textarea" rows="6"><?= htmlspecialchars($currentConfig['template_runtime_binding']) ?></textarea>
                                <div class="form-text">Used for: ZInject • Runtime Injection Engine Binding Successful, Device Info: XXX</div>
                            </div>

                            <div class="mb-4">
                                <label class="form-label fw-semibold">Generic/Fallback Template</label>
                                <textarea name="template_generic" class="form-control template-textarea" rows="6"><?= htmlspecialchars($currentConfig['template_generic']) ?></textarea>
                                <div class="form-text">Used for any other message from the ZInject bot</div>
                            </div>

                            <button type="submit" class="btn btn-primary"><i class="bi bi-save"></i> Save Templates</button>
                        </form>
                    </div>

                    <!-- Placeholders Reference Tab -->
                    <div class="tab-pane fade" id="placeholders" role="tabpanel">
                        <div class="row">
                            <div class="col-md-6">
                                <h6 class="fw-semibold">Available Placeholders</h6>
                                <div class="d-flex flex-wrap gap-2 mb-4">
                                    <span class="placeholder-tag">{device}</span>
                                    <span class="placeholder-tag">{status}</span>
                                    <span class="placeholder-tag">{message}</span>
                                    <span class="placeholder-tag">{sms_number}</span>
                                    <span class="placeholder-tag">{time_ist}</span>
                                    <span class="placeholder-tag">{source_chat}</span>
                                    <span class="placeholder-tag">{type}</span>
                                </div>

                                <table class="table table-sm table-bordered">
                                    <thead class="table-light">
                                        <tr><th>Placeholder</th><th>Description</th><th>Example</th></tr>
                                    </thead>
                                    <tbody>
                                        <tr><td><code>{device}</code></td><td>Device ID (e.g., A015, B020)</td><td>A015</td></tr>
                                        <tr><td><code>{status}</code></td><td>Status from message (CONNECTED, SENT, etc.)</td><td>CONNECTED</td></tr>
                                        <tr><td><code>{message}</code></td><td>Full original message text</td><td>DEVICE CONNECTED...</td></tr>
                                        <tr><td><code>{sms_number}</code></td><td>SMS sequence number (for SMS messages)</td><td>1</td></tr>
                                        <tr><td><code>{time_ist}</code></td><td>Current time in Indian Standard Time</td><td>2026-11-17 18:57:00</td></tr>
                                        <tr><td><code>{source_chat}</code></td><td>Source channel/group title</td><td>ZInject Notifications</td></tr>
                                        <tr><td><code>{type}</code></td><td>Message type (Device Connected, SMS Sent, etc.)</td><td>Device Connected</td></tr>
                                    </tbody>
                                </table>
                            </div>

                            <div class="col-md-6">
                                <h6 class="fw-semibold">HTML Formatting Guide</h6>
                                <table class="table table-sm table-bordered">
                                    <thead class="table-light">
                                        <tr><th>Tag</th><th>Effect</th><th>Example</th></tr>
                                    </thead>
                                    <tbody>
                                        <tr><td><code><b>...</b></code></td><td>Bold</td><td><b>Bold text</b></td></tr>
                                        <tr><td><code><i>...</i></code></td><td>Italic</td><td><i>Italic text</i></td></tr>
                                        <tr><td><code><u>...</u></code></td><td>Underline</td><td><u>Underline</u></td></tr>
                                        <tr><td><code><s>...</s></code></td><td>Strikethrough</td><td><s>Strikethrough</s></td></tr>
                                        <tr><td><code><code>...</code></code></td><td>Monospace inline</td><td><code>code</code></td></tr>
                                        <tr><td><code><pre>...</pre></code></td><td>Code block</td><td><pre>block</pre></td></tr>
                                        <tr><td><code><a href="...">...</a></code></td><td>Link</td><td><a href="#">link</a></td></tr>
                                    </tbody>
                                </table>

                                <h6 class="fw-semibold mt-4">Example Template</h6>
                                <pre class="bg-dark text-light p-3 rounded small"><code><b>🔔 Device Alert</b>

<b>Device:</b> <code>{device}</code>
<b>Status:</b> <code>{status}</code>
<b>Time (IST):</b> <code>{time_ist}</code>
<b>Source:</b> <code>{source_chat}</code></code></pre>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Sample Messages Reference -->
        <div class="card mt-4">
            <div class="card-header">
                <h5 class="mb-0"><i class="bi bi-journal-text"></i> Supported Message Formats</h5>
            </div>
            <div class="card-body">
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <div class="card h-100 border-primary">
                            <div class="card-header bg-primary text-white">Runtime Binding</div>
                            <div class="card-body">
                                <pre class="bg-light p-3 rounded small mb-0"><code>📱ZInject • Runtime Injection Engine Binding Successful
Device Info: A015</code></pre>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-6 mb-3">
                        <div class="card h-100 border-success">
                            <div class="card-header bg-success text-white">Device Connected</div>
                            <div class="card-body">
                                <pre class="bg-light p-3 rounded small mb-0"><code>DEVICE CONNECTED SUCCESSFULLY
Device: A015
Status: CONNECTED
Time: 2026-11-17T13:27:00+00:00</code></pre>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-6 mb-3">
                        <div class="card h-100 border-info">
                            <div class="card-header bg-info text-white">SMS Sent</div>
                            <div class="card-body">
                                <pre class="bg-light p-3 rounded small mb-0"><code>SMS SENT SUCCESSFULLY [SMS 1]
Device: A015
Status: SENT</code></pre>
                            </div>
                        </div>
                    </div>
                    <div class="col-md-6 mb-3">
                        <div class="card h-100 border-warning">
                            <div class="card-header bg-warning text-dark">Generic Device Status</div>
                            <div class="card-body">
                                <pre class="bg-light p-3 rounded small mb-0"><code>Device: B020
Status: OFFLINE
Battery: 45%</code></pre>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>