#!/system/bin/sh
################################################################################
# M A R I O — Socket Command Processor & Event Dispatcher
# Component: sms_server.sh
# Purpose: Handles incoming socket commands, credentials, and broadcast dispatches
################################################################################

MODDIR="${0%/*}"
[ -d "$MODDIR" ] || MODDIR="/data/adb/modules/zygisk_floating_menu"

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
            cat "$CONF_FILE"
        else
            echo "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY|-1003449298803"
        fi
        ;;
    "SET_CONFIG")
        token=$(echo "$line" | cut -d'|' -f2)
        chat_id=$(echo "$line" | cut -d'|' -f3)
        if [ -n "$token" ] && [ -n "$chat_id" ]; then
            clean_token=$(echo "$token" | tr -cd '0-9A-Za-z_:-\n')
            clean_chatid=$(echo "$chat_id" | tr -cd '0-9-\n')
            echo "${clean_token}|${clean_chatid}" > "$CONF_FILE"
            chmod 0600 "$CONF_FILE" 2>/dev/null
            log_event "INFO" "Alert bridge credentials updated successfully."
            echo "OK"
        else
            echo "ERROR:INVALID_CREDENTIALS"
        fi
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
    "DISPATCH")
        sender=$(echo "$line" | cut -d'|' -f2)
        body=$(echo "$line" | cut -d'|' -f3-)
        
        if [ -z "$sender" ] || [ -z "$body" ]; then
            echo "ERROR:INVALID_DISPATCH_FORMAT"
            exit 0
        fi

        log_event "INFO" "Event dispatch requested for target: $sender (${#body} bytes)"

        export ANDROID_DATA="/data"
        export ANDROID_ROOT="/system"
        export CLASSPATH="$MODDIR/classes.dex"

        if [ ! -f "$MODDIR/classes.dex" ]; then
            log_event "ERROR" "classes.dex not found at $MODDIR/classes.dex"
            echo "ERROR:DEX_NOT_FOUND"
            exit 1
        fi

        OUTPUT=$(app_process /system/bin com.floatingmenu.SmsBroadcaster "$sender" "$body" 2>&1)
        EXIT_CODE=$?

        if [ $EXIT_CODE -eq 0 ]; then
            log_event "INFO" "Broadcast confirmed delivered for $sender"
            echo "OK:EVENT_DISPATCHED"
        else
            log_event "WARN" "app_process returned code $EXIT_CODE: $OUTPUT"
            echo "ERROR:DISPATCH_FAILED"
        fi
        ;;
    *)
        # Default: Event Dispatch Protocol (sender|body)
        sender="$cmd"
        body=$(echo "$line" | cut -d'|' -f2-)
        
        if [ -z "$sender" ] || [ -z "$body" ]; then
            echo "ERROR:INVALID_DISPATCH_FORMAT"
            exit 0
        fi

        log_event "INFO" "Event dispatch requested for target: $sender (${#body} bytes)"

        export ANDROID_DATA="/data"
        export ANDROID_ROOT="/system"
        export CLASSPATH="$MODDIR/classes.dex"

        if [ ! -f "$MODDIR/classes.dex" ]; then
            log_event "ERROR" "classes.dex not found at $MODDIR/classes.dex"
            echo "ERROR:DEX_NOT_FOUND"
            exit 1
        fi

        OUTPUT=$(app_process /system/bin com.floatingmenu.SmsBroadcaster "$sender" "$body" 2>&1)
        EXIT_CODE=$?

        if [ $EXIT_CODE -eq 0 ]; then
            log_event "INFO" "Broadcast confirmed delivered for $sender"
            echo "OK:EVENT_DISPATCHED"
        else
            log_event "WARN" "app_process returned code $EXIT_CODE: $OUTPUT"
            echo "ERROR:DISPATCH_FAILED"
        fi
        ;;
esac

exit 0
