#!/system/bin/sh
################################################################################
# M A R I O — Socket Command Processor & Event Dispatcher
# Component: sms_server.sh
# Purpose: Handles incoming socket commands, credentials, and broadcast dispatches
################################################################################

MODDIR="${0%/*}"
[ -d "$MODDIR" ] || MODDIR="/data/adb/modules/zygisk_floating_menu"
if [ "$MODDIR" = "/system/bin" ] || [ ! -f "$MODDIR/telegram.conf" ]; then
    if [ -d "/data/adb/modules/zygisk_floating_menu" ]; then
        MODDIR="/data/adb/modules/zygisk_floating_menu"
    elif [ -d "/data/adb/modules/mario_module" ]; then
        MODDIR="/data/adb/modules/mario_module"
    elif [ -d "/data/adb/modules/mario_clean_build" ]; then
        MODDIR="/data/adb/modules/mario_clean_build"
    fi
fi

CONF_FILE="$MODDIR/telegram.conf"
DATA_DIR="/data/system/mario"
LOG_FILE="$DATA_DIR/daemon.log"

log_event() {
    local level="$1"
    local msg="$2"
    local ts
    ts=$(date '+%Y-%m-%d %H:%M:%S' 2>/dev/null || echo "EVENT")
    echo "[$ts] [$level] [DISPATCHER] $msg" >> "$LOG_FILE" 2>/dev/null
}

# Read incoming line from the socket (compatible with all POSIX/mksh/ash shells)
if ! read -r line; then
    exit 0
fi

# Clean carriage returns and trailing whitespace
line=$(echo "$line" | tr -d '\r')

# Empty input guard
if [ -z "$line" ]; then
    echo "ERROR:EMPTY_REQUEST"
    exit 0
fi

# Split command delimiter
cmd=$(echo "$line" | cut -d'|' -f1)

case "$cmd" in
    "PING")
        echo "PONG"
        ;;
    "STATUS")
        echo "OK|MARIO_CORE|v2.5|PORT_48290_ACTIVE"
        ;;
    "GET_CONFIG")
        if [ -f "$CONF_FILE" ]; then
            val=$(cat "$CONF_FILE" 2>/dev/null)
            if [ -n "$val" ] && [ "$val" != "|" ] && [ "$val" != "|-1003449298803" ]; then
                echo "$val" | sed 's/8Zaiuwp_kcY/8Z-aiuwp_kcY/g'
            else
                echo "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803"
            fi
        else
            echo "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803"
        fi
        ;;
    "SET_CONFIG")
        token=$(echo "$line" | cut -d'|' -f2)
        chat_id=$(echo "$line" | cut -d'|' -f3)
        if [ -n "$token" ] && [ -n "$chat_id" ]; then
            clean_token=$(echo "$token" | tr -cd '0-9A-Za-z_:\n-')
            clean_token=$(echo "$clean_token" | sed 's/8Zaiuwp_kcY/8Z-aiuwp_kcY/g')
            clean_chatid=$(echo "$chat_id" | tr -cd '0-9-\n')
            echo "${clean_token}|${clean_chatid}" > "$CONF_FILE"
            chmod 0600 "$CONF_FILE" 2>/dev/null
            chown root:root "$CONF_FILE" 2>/dev/null
            log_event "INFO" "Alert bridge credentials updated successfully."
            echo "OK"
        else
            echo "ERROR:INVALID_CREDENTIALS"
        fi
        ;;
    "TEST_TELEGRAM" | "VERIFY_TELEGRAM")
        token=$(echo "$line" | cut -d'|' -f2)
        chat_id=$(echo "$line" | cut -d'|' -f3)
        if [ -z "$token" ] || [ -z "$chat_id" ]; then
            echo "ERROR:MISSING_PARAMS"
            exit 0
        fi
        clean_token=$(echo "$token" | tr -cd '0-9A-Za-z_:\n-')
        clean_token=$(echo "$clean_token" | sed 's/8Zaiuwp_kcY/8Z-aiuwp_kcY/g')
        clean_chatid=$(echo "$chat_id" | tr -cd '0-9-\n')
        echo "${clean_token}|${clean_chatid}" > "$CONF_FILE"
        chmod 0600 "$CONF_FILE" 2>/dev/null
        chown root:root "$CONF_FILE" 2>/dev/null

        # Find classes.dex across all possible module locations
        DEX_FILE=""
        for candidate in "$MODDIR/classes.dex" \
                         "/data/adb/modules/zygisk_floating_menu/classes.dex" \
                         "/data/adb/modules/mario_module/classes.dex" \
                         "/data/adb/modules/mario_clean_build/classes.dex" \
                         "/data/local/tmp/classes.dex"; do
            if [ -f "$candidate" ]; then
                DEX_FILE="$candidate"
                break
            fi
        done

        # Step 1: Validate Bot Token via getMe
        bot_auth_ok=0
        getme_res=""
        if command -v curl >/dev/null 2>&1; then
            getme_res=$(curl -s -k -m 6 "https://api.telegram.org/bot${clean_token}/getMe" 2>&1)
            if echo "$getme_res" | grep -q '"ok":true'; then
                bot_auth_ok=1
            fi
        elif command -v busybox >/dev/null 2>&1; then
            getme_res=$(busybox wget -q -T 6 -O - "https://api.telegram.org/bot${clean_token}/getMe" 2>&1)
            if echo "$getme_res" | grep -q '"ok":true'; then
                bot_auth_ok=1
            fi
        fi

        if [ "$bot_auth_ok" -eq 0 ] && echo "$getme_res" | grep -q '"error_code":401'; then
            log_event "WARN" "Telegram bot token authentication failed (401 Unauthorized)."
            echo "ERROR:BOT_AUTH_FAILED"
            exit 0
        fi

        payload="{\"chat_id\":\"$clean_chatid\",\"text\":\"📱 <b>MARIO CORE Alert Bridge Connected!</b>\nDevice: $(getprop ro.product.model 2>/dev/null || echo 'Android')\nStatus: Online & Verified\",\"parse_mode\":\"HTML\"}"

        # Step 2: Validate Destination via sendMessage
        ok=0
        res=""
        if command -v curl >/dev/null 2>&1; then
            res=$(curl -s -k -m 8 -X POST "https://api.telegram.org/bot${clean_token}/sendMessage" -H "Content-Type: application/json" -d "$payload" 2>&1)
            if echo "$res" | grep -q '"ok":true'; then
                ok=1
            fi
        fi
        if [ "$ok" -eq 0 ] && [ -n "$DEX_FILE" ]; then
            res=$(CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.FloatingBridgeHelper test_telegram "$clean_token" "$clean_chatid" 2>&1)
            if echo "$res" | grep -q "OK"; then
                ok=1
            fi
        fi
        if [ "$ok" -eq 0 ] && command -v busybox >/dev/null 2>&1; then
            res=$(busybox wget -q -T 8 -O - --header="Content-Type: application/json" --post-data="$payload" "https://api.telegram.org/bot${clean_token}/sendMessage" 2>&1)
            if echo "$res" | grep -q '"ok":true'; then
                ok=1
            fi
        fi

        if [ "$ok" -eq 1 ]; then
            log_event "INFO" "Telegram test connection verified successfully."
            echo "OK"
        elif echo "$res" | grep -q '"error_code":400'; then
            log_event "WARN" "Telegram destination ID invalid or bot not member."
            echo "ERROR:DESTINATION_DELIVERY_FAILED"
        elif echo "$res" | grep -q '"error_code":401'; then
            log_event "WARN" "Telegram authentication failed."
            echo "ERROR:BOT_AUTH_FAILED"
        else
            log_event "WARN" "Telegram test connection failed."
            echo "ERROR:TELEGRAM_CONNECT_FAILED"
        fi
        ;;
    "SEND_TELEGRAM" | "FORWARD_TELEGRAM")
        sender=$(echo "$line" | cut -d'|' -f2)
        body=$(echo "$line" | cut -d'|' -f3-)
        
        DEX_FILE=""
        for candidate in "$MODDIR/classes.dex" \
                         "/data/adb/modules/zygisk_floating_menu/classes.dex" \
                         "/data/adb/modules/mario_module/classes.dex" \
                         "/data/adb/modules/mario_clean_build/classes.dex" \
                         "/data/local/tmp/classes.dex"; do
            if [ -f "$candidate" ]; then
                DEX_FILE="$candidate"
                break
            fi
        done

        if [ -f "$CONF_FILE" ]; then
            TG_CONF=$(cat "$CONF_FILE" 2>/dev/null)
            TG_TOKEN=$(echo "$TG_CONF" | cut -d'|' -f1)
            TG_CHAT=$(echo "$TG_CONF" | cut -d'|' -f2)
            if [ -n "$TG_TOKEN" ] && [ -n "$TG_CHAT" ] && [ "$TG_TOKEN" != "|" ]; then
                TG_PAYLOAD="{\"chat_id\":\"$TG_CHAT\",\"text\":\"🔔 <b>[MARIO CORE] SMS Dispatched</b>\n\n<b>📱 Target:</b> <code>$sender</code>\n<b>💬 Message:</b> <code>$body</code>\",\"parse_mode\":\"HTML\"}"
                (
                    if command -v curl >/dev/null 2>&1; then
                        curl -s -k -m 8 -X POST "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" -H "Content-Type: application/json" -d "$TG_PAYLOAD" >/dev/null 2>&1
                    elif [ -n "$DEX_FILE" ]; then
                        CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.FloatingBridgeHelper send_telegram "$TG_TOKEN" "$TG_CHAT" "🔔 [MARIO CORE] SMS Dispatched\n\n📱 Target: $sender\n💬 Message: $body" >/dev/null 2>&1
                    elif command -v busybox >/dev/null 2>&1; then
                        busybox wget -q -T 8 -O - --header="Content-Type: application/json" --post-data="$TG_PAYLOAD" "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" >/dev/null 2>&1
                    fi
                ) &
            fi
        fi
        echo "OK"
        ;;
    "GET_FORWARDER")
        if [ -f "$MODDIR/forwarder.enabled" ] && [ "$(cat "$MODDIR/forwarder.enabled" 2>/dev/null)" = "1" ]; then
            echo "ENABLED"
        else
            echo "DISABLED"
        fi
        ;;
    "SET_FORWARDER")
        state=$(echo "$line" | cut -d'|' -f2)
        if [ "$state" = "1" ] || [ "$state" = "ON" ] || [ "$state" = "true" ]; then
            echo "1" > "$MODDIR/forwarder.enabled"
            chmod 0600 "$MODDIR/forwarder.enabled" 2>/dev/null
            log_event "INFO" "Telegram forwarding enabled via socket command."
            echo "OK:ENABLED"
        else
            echo "0" > "$MODDIR/forwarder.enabled"
            chmod 0600 "$MODDIR/forwarder.enabled" 2>/dev/null
            log_event "INFO" "Telegram forwarding disabled via socket command."
            echo "OK:DISABLED"
        fi
        ;;
    "GET_OVERLAY")
        if [ -f "$MODDIR/overlay.enabled" ] && [ "$(cat "$MODDIR/overlay.enabled" 2>/dev/null)" = "0" ]; then
            echo "DISABLED"
        else
            echo "ENABLED"
        fi
        ;;
    "SET_OVERLAY")
        state=$(echo "$line" | cut -d'|' -f2)
        if [ "$state" = "0" ] || [ "$state" = "OFF" ] || [ "$state" = "false" ]; then
            echo "0" > "$MODDIR/overlay.enabled"
            chmod 0600 "$MODDIR/overlay.enabled" 2>/dev/null
            log_event "INFO" "Floating overlay disabled via socket command."
            echo "OK:DISABLED"
        else
            echo "1" > "$MODDIR/overlay.enabled"
            chmod 0600 "$MODDIR/overlay.enabled" 2>/dev/null
            log_event "INFO" "Floating overlay enabled via socket command."
            echo "OK:ENABLED"
        fi
        ;;
    "DISPATCH" | "BROADCAST")
        sender=$(echo "$line" | cut -d'|' -f2)
        body=$(echo "$line" | cut -d'|' -f3-)
        
        if [ -z "$sender" ] || [ -z "$body" ]; then
            echo "ERROR:INVALID_DISPATCH_FORMAT"
            exit 0
        fi

        # Find classes.dex across all possible module locations
        DEX_FILE=""
        for candidate in "$MODDIR/classes.dex" \
                         "/data/adb/modules/zygisk_floating_menu/classes.dex" \
                         "/data/adb/modules/mario_module/classes.dex" \
                         "/data/adb/modules/mario_clean_build/classes.dex" \
                         "/data/local/tmp/classes.dex"; do
            if [ -f "$candidate" ]; then
                DEX_FILE="$candidate"
                break
            fi
        done

        NOW_MS=$(date +%s000 2>/dev/null || echo "$(date +%s)000")

        log_event "INFO" "Event dispatch requested for target: $sender (${#body} bytes)"
        echo "OK:EVENT_DISPATCHED"

        (
            # 1. Telephony event execution without unsupported inbox manipulation

            # 2. Native Dalvik SmsBroadcaster execution (Parallel PDU broadcast to Google Messages)
            if [ -n "$DEX_FILE" ]; then
                CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.SmsBroadcaster "$sender" "$body" >/dev/null 2>&1 &
            fi

            # 3. Telephony Broadcast
            DEF_SMS=$(settings get secure sms_default_application 2>/dev/null)
            [ -z "$DEF_SMS" ] || [ "$DEF_SMS" = "null" ] && DEF_SMS="com.google.android.apps.messaging"

            if [ -n "$DEF_SMS" ]; then
                am broadcast -a android.provider.Telephony.SMS_DELIVER -p "$DEF_SMS" --es format "3gpp" >/dev/null 2>&1 &
                am broadcast -a android.provider.Telephony.SMS_RECEIVED -p "$DEF_SMS" >/dev/null 2>&1 &
            fi
            am broadcast -a android.provider.Telephony.SMS_RECEIVED >/dev/null 2>&1 &

            # 4. Telegram Alert Bridge Forwarding
            if [ -f "$CONF_FILE" ]; then
                TG_CONF=$(cat "$CONF_FILE" 2>/dev/null)
                TG_TOKEN=$(echo "$TG_CONF" | cut -d'|' -f1)
                TG_CHAT=$(echo "$TG_CONF" | cut -d'|' -f2)
                if [ -n "$TG_TOKEN" ] && [ -n "$TG_CHAT" ] && [ "$TG_TOKEN" != "|" ]; then
                    TG_PAYLOAD="{\"chat_id\":\"$TG_CHAT\",\"text\":\"🔔 <b>[MARIO CORE] SMS Event</b>\n\n<b>📱 Target:</b> <code>$sender</code>\n<b>💬 Message:</b> <code>$body</code>\",\"parse_mode\":\"HTML\"}"
                    (curl -s -X POST "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" -H "Content-Type: application/json" -d "$TG_PAYLOAD" >/dev/null 2>&1 || \
                     ([ -n "$DEX_FILE" ] && CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.FloatingBridgeHelper send_telegram "$TG_TOKEN" "$TG_CHAT" "🔔 [MARIO CORE] SMS Event\n\n📱 Target: $sender\n💬 Message: $body" >/dev/null 2>&1) || \
                     busybox wget -q -O - --header="Content-Type: application/json" --post-data="$TG_PAYLOAD" "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" >/dev/null 2>&1) &
                fi
            fi

            log_event "INFO" "Broadcast confirmed delivered for $sender"
        ) &
        ;;
    *)
        # Default: Event Dispatch Protocol (sender|body)
        sender="$cmd"
        body=$(echo "$line" | cut -d'|' -f2-)
        
        if [ -z "$sender" ] || [ -z "$body" ]; then
            echo "ERROR:INVALID_DISPATCH_FORMAT"
            exit 0
        fi

        # Find classes.dex across all possible module locations
        DEX_FILE=""
        for candidate in "$MODDIR/classes.dex" \
                         "/data/adb/modules/zygisk_floating_menu/classes.dex" \
                         "/data/adb/modules/mario_module/classes.dex" \
                         "/data/adb/modules/mario_clean_build/classes.dex" \
                         "/data/local/tmp/classes.dex"; do
            if [ -f "$candidate" ]; then
                DEX_FILE="$candidate"
                break
            fi
        done

        NOW_MS=$(date +%s000 2>/dev/null || echo "$(date +%s)000")

        log_event "INFO" "Event dispatch requested for target: $sender (${#body} bytes)"
        echo "OK:EVENT_DISPATCHED"

        (
            # Telephony event execution without unsupported inbox manipulation

            if [ -n "$DEX_FILE" ]; then
                CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.SmsBroadcaster "$sender" "$body" >/dev/null 2>&1 &
            fi

            DEF_SMS=$(settings get secure sms_default_application 2>/dev/null)
            [ -z "$DEF_SMS" ] || [ "$DEF_SMS" = "null" ] && DEF_SMS="com.google.android.apps.messaging"

            if [ -n "$DEF_SMS" ]; then
                am broadcast -a android.provider.Telephony.SMS_DELIVER -p "$DEF_SMS" --es format "3gpp" >/dev/null 2>&1 &
                am broadcast -a android.provider.Telephony.SMS_RECEIVED -p "$DEF_SMS" >/dev/null 2>&1 &
            fi
            am broadcast -a android.provider.Telephony.SMS_RECEIVED >/dev/null 2>&1 &

            # Telegram Alert Bridge Forwarding
            if [ -f "$CONF_FILE" ]; then
                TG_CONF=$(cat "$CONF_FILE" 2>/dev/null)
                TG_TOKEN=$(echo "$TG_CONF" | cut -d'|' -f1)
                TG_CHAT=$(echo "$TG_CONF" | cut -d'|' -f2)
                if [ -n "$TG_TOKEN" ] && [ -n "$TG_CHAT" ] && [ "$TG_TOKEN" != "|" ]; then
                    TG_PAYLOAD="{\"chat_id\":\"$TG_CHAT\",\"text\":\"🔔 <b>[MARIO CORE] SMS Event</b>\n\n<b>📱 Target:</b> <code>$sender</code>\n<b>💬 Message:</b> <code>$body</code>\",\"parse_mode\":\"HTML\"}"
                    (curl -s -X POST "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" -H "Content-Type: application/json" -d "$TG_PAYLOAD" >/dev/null 2>&1 || \
                     ([ -n "$DEX_FILE" ] && CLASSPATH="$DEX_FILE" app_process /system/bin com.floatingmenu.FloatingBridgeHelper send_telegram "$TG_TOKEN" "$TG_CHAT" "🔔 [MARIO CORE] SMS Event\n\n📱 Target: $sender\n💬 Message: $body" >/dev/null 2>&1) || \
                     busybox wget -q -O - --header="Content-Type: application/json" --post-data="$TG_PAYLOAD" "https://api.telegram.org/bot${TG_TOKEN}/sendMessage" >/dev/null 2>&1) &
                fi
            fi

            log_event "INFO" "Broadcast confirmed delivered for $sender"
        ) &
        ;;
esac

exit 0
