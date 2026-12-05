#!/bin/bash
# ==========================================
# Test RCS Functionality on VPS
# Run after deployment: ./test_rcs_on_vps.sh
# ==========================================

set -e

# Load config
CONFIG_FILE="deploy_config.env"
if [[ -f "${CONFIG_FILE}" ]]; then
    source "${CONFIG_FILE}"
fi

VPS_HOST="${VPS_HOST:-your-vps-ip-or-domain}"
VPS_USER="${VPS_USER:-root}"
SSH_KEY="${SSH_KEY:-~/.ssh/id_rsa}"
SSH_PORT="${SSH_PORT:-22}"

run_remote() {
    ssh -i "${SSH_KEY}" -p "${SSH_PORT}" -o StrictHostKeyChecking=no "${VPS_USER}@${VPS_HOST}" "$1"
}

echo "=========================================="
echo "  Testing RCS Functionality on VPS"
echo "=========================================="
echo ""

# 1. Check service status
echo "[1] Checking WebSocket Gateway service..."
run_remote "sudo systemctl status ws_gateway --no-pager -l"

# 2. Check ports
echo ""
echo "[2] Checking ports 8001 and 8002..."
run_remote "ss -tlnp | grep -E ':8001|:8002'"

# 3. Test control port
echo ""
echo "[3] Testing control port (127.0.0.1:8002)..."
cat << 'TEST_EOF' | run_remote "cat > /tmp/test_control.php && php /tmp/test_control.php"
<?php
require_once '/var/www/html/server_web/spyadmin/include/ws_config.php';

$fp = @fsockopen('127.0.0.1', WS_CONTROL_PORT, $errno, $errstr, 3);
if (!$fp) {
    echo "FAILED: Cannot connect to WS_CONTROL_PORT ($errno: $errstr)\n";
    exit(1);
}

$req = json_encode([
    'action' => 'check_online',
    'device_id' => 'TEST_DEVICE'
]) . "\n";

fwrite($fp, $req);
$response = fgets($fp);
fclose($fp);

echo "SUCCESS: Control port responding\n";
echo "Response: $response\n";
TEST_EOF

# 4. Test broadcast_event (simulate RCS config update)
echo ""
echo "[4] Testing broadcast_event (RCS config simulation)..."
cat << 'TEST_EOF' | run_remote "cat > /tmp/test_broadcast.php && php /tmp/test_broadcast.php"
<?php
require_once '/var/www/html/server_web/spyadmin/include/ws_config.php';

$fp = @fsockopen('127.0.0.1', WS_CONTROL_PORT, $errno, $errstr, 3);
if (!$fp) {
    echo "FAILED: Cannot connect to WS_CONTROL_PORT ($errno: $errstr)\n";
    exit(1);
}

$req = json_encode([
    'action' => 'broadcast_event',
    'event' => 'rcs_status_change',
    'device_id' => 'TEST_DEVICE',
    'payload' => [
        'rcs_auto_disable' => 1,
        'rcs_sim_slot' => 0,
        'reason' => 'admin_config'
    ]
]) . "\n";

fwrite($fp, $req);
$response = fgets($fp);
fclose($fp);

echo "SUCCESS: Broadcast sent\n";
echo "Response: $response\n";
TEST_EOF

# 5. Check app-command table (requires DB access)
echo ""
echo "[5] To verify in database, run on VPS:"
echo "    mysql -u spybot_user -p spybot_db -e \"SELECT \\\`device-id\\\`, rcs_auto_disable, rcs_sim_slot FROM \\\`app-command\\\` WHERE \\\`device-id\\\`='YOUR_DEVICE_ID';\""

# 6. Test device_live_sync.php endpoint
echo ""
echo "[6] Test device_live_sync.php endpoint:"
echo "    curl -X POST https://${VPS_HOST}/spyadmin/include/device_live_sync.php \\"
echo "      -d \"device_id=YOUR_DEVICE_ID\" \\"
echo "      -H \"Cookie: PHPSESSID=YOUR_SESSION\""

echo ""
echo "=========================================="
echo "  If all tests pass, RCS is ready!"
echo "=========================================="