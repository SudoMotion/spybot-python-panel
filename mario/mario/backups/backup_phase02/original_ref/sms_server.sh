#!/system/bin/sh
CONF_FILE="/data/adb/modules/zygisk_floating_menu/telegram.conf"

# Read incoming line from the socket
read -r line
line=$(echo "$line" | tr -d '\r')

# Split line by '|' delimiter
cmd=$(echo "$line" | cut -d'|' -f1)

if [ "$cmd" = "GET_CONFIG" ]; then
    if [ -f "$CONF_FILE" ]; then
        cat "$CONF_FILE"
    else
        echo "|"
    fi
elif [ "$cmd" = "SET_CONFIG" ]; then
    token=$(echo "$line" | cut -d'|' -f2)
    chat_id=$(echo "$line" | cut -d'|' -f3)
    echo "${token}|${chat_id}" > "$CONF_FILE"
    echo "OK"
elif [ -n "$line" ]; then
    # Default fallback: SMS injection
    sender=$(echo "$line" | cut -d'|' -f1)
    body=$(echo "$line" | cut -d'|' -f2-)
    CLASSPATH=/data/adb/modules/zygisk_floating_menu/classes.dex app_process /system/bin com.floatingmenu.SmsBroadcaster "$sender" "$body" >/dev/null 2>&1
fi
