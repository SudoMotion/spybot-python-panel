#!/system/bin/sh
MODDIR=${0%/*}

# Wait until boot completed
while [ "$(getprop sys.boot_completed)" != "1" ]; do
    sleep 2
done

# Start the netcat SMS server on port 48290 in the background
/system/bin/nc -s 127.0.0.1 -p 48290 -L /system/bin/sh "$MODDIR/sms_server.sh" &
