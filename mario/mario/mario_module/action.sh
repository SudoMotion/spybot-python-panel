#!/system/bin/sh
################################################################################
# M A R I O — KernelSU Next Module Action Runner
# Component: action.sh
# Purpose: Real root-level service diagnosis, daemon recovery, and health probe
################################################################################

MODDIR="${0%/*}"
[ -d "$MODDIR" ] || MODDIR="/data/adb/modules/zygisk_floating_menu"
DATA_DIR="/data/system/mario"
PID_FILE="$DATA_DIR/daemon.pid"
LOG_FILE="$DATA_DIR/daemon.log"
CONF_FILE="$MODDIR/telegram.conf"
PORT=48290

echo "=================================================="
echo "           M A R I O   C O R E                    "
echo "        KernelSU Next Action Diagnostic           "
echo "=================================================="

# 1. Daemon Process State Check
IS_RUNNING=0
if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE" 2>/dev/null)
    if [ -n "$PID" ] && kill -0 "$PID" 2>/dev/null; then
        IS_RUNNING=1
        echo "[✓] Daemon Process : ACTIVE (PID: $PID)"
    else
        echo "[!] Daemon Process : STALE PID ($PID, process dead)"
    fi
else
    echo "[!] Daemon Process : NOT RUNNING (no PID file)"
fi

# 2. Netcat Binary Resolution
NC_BIN=""
if [ -x /system/bin/nc ]; then
    NC_BIN="/system/bin/nc"
elif [ -x /data/adb/magisk/busybox ]; then
    NC_BIN="/data/adb/magisk/busybox nc"
elif [ -x /data/adb/ksu/bin/busybox ]; then
    NC_BIN="/data/adb/ksu/bin/busybox nc"
elif which nc >/dev/null 2>&1; then
    NC_BIN="$(which nc)"
fi

# 3. Port 48290 Socket Health Probe
PORT_OK=0
if [ -n "$NC_BIN" ]; then
    PONG=$(echo "PING" | $NC_BIN -w 2 127.0.0.1 $PORT 2>/dev/null | tr -d '
')
    if [ "$PONG" = "PONG" ]; then
        PORT_OK=1
        echo "[✓] Port $PORT Socket: RESPONSIVE (PONG received)"
    else
        echo "[!] Port $PORT Socket: UNRESPONSIVE"
    fi
else
    echo "[!] Netcat probe   : nc binary not found in standard paths"
fi

# 4. Auto-Recovery: Restart Daemon if Dead or Stalled
if [ "$IS_RUNNING" -eq 0 ] || [ "$PORT_OK" -eq 0 ]; then
    echo "--------------------------------------------------"
    echo "[*] Initiating daemon recovery sequence..."
    
    # Clean stale PID and legacy ghost module directories
    rm -f "$PID_FILE" 2>/dev/null
    rm -rf /data/adb/modules/mario_core 2>/dev/null
    pkill -f "sms_server.sh" 2>/dev/null || true
    
    # Spawn background service
    if [ -f "$MODDIR/service.sh" ]; then
        /system/bin/sh "$MODDIR/service.sh" >/dev/null 2>&1 &
        sleep 2
        
        if [ -f "$PID_FILE" ]; then
            NEW_PID=$(cat "$PID_FILE" 2>/dev/null)
            echo "[✓] Recovery SUCCESS: Daemon running (PID: $NEW_PID)"
        else
            echo "[!] Recovery WARNING: Daemon spawned, awaiting PID lock"
        fi
    else
        echo "[ERROR] service.sh not found at $MODDIR/service.sh"
    fi
fi

# 5. Module File & Environment Integrity
echo "--------------------------------------------------"
echo "[•] Module Directory : $MODDIR"
echo "[•] SELinux Context  : $(ls -Zd "$MODDIR" 2>/dev/null | awk '{print $1}')"
echo "[•] Dalvik Runtime   : $([ -f "$MODDIR/classes.dex" ] && echo "classes.dex OK ($(wc -c < "$MODDIR/classes.dex" 2>/dev/null) bytes)" || echo "MISSING classes.dex")"
echo "[•] Telegram Config  : $([ -f "$CONF_FILE" ] && echo "CONFIGURED" || echo "NOT INITIALIZED")"
echo "[•] Target Filter    : $(cat "$MODDIR/target_packages.txt" 2>/dev/null || echo "ALL")"

# 6. Tail Recent Service Log Output
if [ -f "$LOG_FILE" ]; then
    echo "--------------------------------------------------"
    echo "Recent Service Logs (last 5 lines):"
    tail -n 5 "$LOG_FILE" 2>/dev/null
fi

# 7. MARIO CORE Interface Navigation
echo "--------------------------------------------------"
if which am >/dev/null 2>&1; then
    echo "[•] Dispatching MARIO CORE Interface navigation intent..."
    am start -a android.intent.action.VIEW -d "http://127.0.0.1:8080/mario" >/dev/null 2>&1 || \
    am start -a android.intent.action.VIEW -d "http://localhost:8080/mario" >/dev/null 2>&1 || true
    echo "[✓] App navigation intent dispatched (http://127.0.0.1:8080/mario)"
else
    echo "[•] Interface Access : Open via KernelSU WebUI button or browser at http://127.0.0.1:8080/mario"
fi

echo "=================================================="
echo "KernelSU Next Action Task: COMPLETE"
exit 0
