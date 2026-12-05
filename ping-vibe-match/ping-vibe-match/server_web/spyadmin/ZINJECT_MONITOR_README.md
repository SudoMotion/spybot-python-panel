# ZInject Telegram Channel Monitor

A comprehensive monitoring system for ZInject bot messages on Telegram channels. It watches for specific message formats from the ZInject bot and sends customizable notifications to your admin channel.

## Features

- 🔍 **Monitors Telegram channels** for messages from ZInject bot (@SpyBotXxXxX_Bot)
- 📱 **Parses multiple message formats**: Runtime binding, device connected, SMS sent, generic status
- 🎨 **Fully customizable notification templates** with HTML formatting
- 🕐 **Indian Standard Time (IST)** timestamps
- 🔄 **Two operation modes**: Webhook (real-time) or Polling (scheduled)
- 💾 **State persistence** - tracks processed messages to avoid duplicates
- 🛡️ **Secure** - uses environment variables for sensitive data
- 📊 **Admin panel** for configuration and testing

## Supported Message Formats

### 1. Runtime Binding
```
📱ZInject • Runtime Injection Engine Binding Successful
Device Info: A015
```

### 2. Device Connected
```
DEVICE CONNECTED SUCCESSFULLY
Device: A015
Status: CONNECTED
Time: 2026-11-17T13:27:00+00:00
```

### 3. SMS Sent
```
SMS SENT SUCCESSFULLY [SMS 1]
Device: A015
Status: SENT
```

### 4. Generic Device Status
```
Device: B020
Status: OFFLINE
Battery: 45%
```

## Installation

### 1. Copy Files
Copy the following files to your spyadmin directory:
- `include/telegram_channel_monitor.php` - Core monitoring logic
- `zinject_webhook.php` - Webhook endpoint for real-time updates
- `zinject_monitor.php` - Admin panel for configuration
- `.env.example` - Example environment configuration

### 2. Configure Environment
Copy `.env.example` to `.env` and fill in your values:

```bash
cp .env.example .env
```

Required variables:
```env
# ZInject Bot (the bot sending messages to the channel)
ZINJECT_BOT_USERNAME=@SpyBotXxXxX_Bot

# Source channel to monitor (get this from @userinfobot)
ZINJECT_SOURCE_CHAT_ID=-1001234567890

# Target chat for notifications (your admin channel)
ZINJECT_TARGET_CHAT_ID=-1003449298803

# Bot token for sending notifications
ZINJECT_BOT_TOKEN=8409526436:AAFJoQu9ZlxL0mCLqlaTtUcIO_xJynfk8LI
```

### 3. Set Up Webhook (Recommended for Real-time)

Option A: Via Admin Panel
1. Open `zinject_monitor.php` in your browser
2. Click "Set Webhook" button

Option B: Via Command Line
```bash
curl "https://yourdomain.com/spyadmin/zinject_webhook.php?set_webhook=1"
```

Option C: Manual Telegram API
```bash
curl "https://api.telegram.org/bot<TOKEN>/setWebhook?url=https://yourdomain.com/spyadmin/zinject_webhook.php&allowed_updates=[\"message\",\"channel_post\",\"edited_message\",\"edited_channel_post\"]"
```

### 4. Run Monitor

#### Polling Mode (Cron/Task Scheduler)
```bash
# Run once (for cron every 3-5 seconds)
php include/telegram_channel_monitor.php --once

# Or use the Windows batch file
run_zinject_monitor.bat
```

#### Daemon Mode (Continuous)
```bash
# Linux/Mac - run in background
nohup php include/telegram_channel_monitor.php > storage/monitor.log 2>&1 &

# Windows - use PowerShell script
.\Run-ZInjectMonitor.ps1

# Or install as systemd service (Linux)
sudo cp zinject-monitor.service /etc/systemd/system/
sudo systemctl enable zinject-monitor
sudo systemctl start zinject-monitor
```

## Configuration

### Admin Panel
Access `zinject_monitor.php` in your browser to:
- View monitor status and statistics
- Configure bot settings
- Customize notification templates
- Test notifications
- Manage webhook

### Template Placeholders
All templates support these placeholders:

| Placeholder | Description | Example |
|-------------|-------------|---------|
| `{device}` | Device ID | `A015` |
| `{status}` | Status from message | `CONNECTED` |
| `{message}` | Full original message | `DEVICE CONNECTED...` |
| `{sms_number}` | SMS sequence number | `1` |
| `{time_ist}` | Current IST time | `2026-11-17 18:57:00` |
| `{source_chat}` | Source channel title | `ZInject Notifications` |
| `{type}` | Message type | `Device Connected` |

### HTML Formatting
Templates support Telegram HTML formatting:
- `<b>bold</b>`, `<i>italic</i>`, `<u>underline</u>`
- `<code>monospace</code>`, `<pre>code block</pre>`
- `<a href="url">link</a>`

## Getting Chat IDs

### For Source Channel (where ZInject posts):
1. Add @userinfobot to the channel
2. Forward a message from the channel to @userinfobot
3. It will reply with the chat ID (e.g., `-1001234567890`)

### For Target Channel (where you want notifications):
1. Create a channel/group for notifications
2. Add your bot as admin
3. Use @userinfobot to get the chat ID

## Testing

### Test Message Parsing
```bash
php include/telegram_channel_monitor.php --test
```

### Test Notifications via Admin Panel
1. Open `zinject_monitor.php`
2. Click any "Test" button (Device Connected, SMS Sent, Runtime Binding)
3. Check your target channel for the notification

## Troubleshooting

### Monitor not receiving messages
1. Verify bot is added to source channel
2. Check `ZINJECT_SOURCE_CHAT_ID` matches channel ID
3. Verify `ZINJECT_BOT_USERNAME` matches the bot's username
4. Check webhook is set: `curl "https://api.telegram.org/bot<TOKEN>/getWebhookInfo"`

### Notifications not sending
1. Verify `ZINJECT_BOT_TOKEN` is correct
2. Verify `ZINJECT_TARGET_CHAT_ID` is correct
3. Ensure bot is admin in target channel
4. Check PHP error logs

### Duplicate notifications
- The system tracks processed messages by `(chat_id, message_id)`
- State is saved in `storage/zinject_monitor_state.json`
- Clear state via admin panel "Clear State" button

## File Structure

```
spyadmin/
├── include/
│   ├── telegram_channel_monitor.php   # Core monitoring logic
│   ├── telegram_config.php            # Bot configuration
│   └── env_helper.php                 # Environment loader
├── zinject_webhook.php                # Webhook endpoint
├── zinject_monitor.php                # Admin panel
├── .env.example                       # Environment template
├── zinject-monitor.service            # Systemd service (Linux)
├── run_zinject_monitor.bat            # Windows batch runner
├── Run-ZInjectMonitor.ps1             # Windows PowerShell runner
└── ZINJECT_MONITOR_README.md          # This file
```

## Security Notes

- Never commit `.env` file to version control
- Use strong bot tokens
- Restrict admin panel access via session authentication
- Monitor logs for unusual activity
- Regularly rotate bot tokens

## License

Part of Spider Panel project.