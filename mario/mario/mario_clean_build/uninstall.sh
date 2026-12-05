#!/system/bin/sh
################################################################################
# M A R I O — Safe Uninstallation & Cleanup Script
# Triggered automatically by Magisk / KernelSU / APatch upon module removal
################################################################################

MODDIR="${0%/*}"
[ -d "$MODDIR" ] || MODDIR="/data/adb/modules/zygisk_floating_menu"

DATA_DIR="/data/system/mario"
PID_FILE="$DATA_DIR/daemon.pid"

# 1. Terminate running daemon process
if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE" 2>/dev/null)
    if [ -n "$PID" ] && kill -0 "$PID" 2>/dev/null; then
        kill "$PID" 2>/dev/null
        sleep 1
        kill -9 "$PID" 2>/dev/null
    fi
    rm -f "$PID_FILE" 2>/dev/null
fi

# Kill any orphaned port 48290 listener process
pkill -f "48290" 2>/dev/null || true

# 2. Remove dual compatibility symlink
rm -rf /data/adb/modules/mario_core 2>/dev/null

# 3. Clean temporary logs and PID files
rm -rf "$DATA_DIR" 2>/dev/null

exit 0
