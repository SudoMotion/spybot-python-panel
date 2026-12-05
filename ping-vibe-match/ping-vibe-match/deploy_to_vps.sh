#!/bin/bash
# ==========================================
# Deploy WebSocket Gateway to VPS
# Run from project root: ./deploy_to_vps.sh
# ==========================================

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Load config file if exists
CONFIG_FILE="deploy_config.env"
if [[ -f "${CONFIG_FILE}" ]]; then
    print_step "Loading config from ${CONFIG_FILE}"
    set -a
    source "${CONFIG_FILE}"
    set +a
fi

# Configuration - EDIT THESE VALUES OR USE deploy_config.env
VPS_HOST="${VPS_HOST:-your-vps-ip-or-domain}"
VPS_USER="${VPS_USER:-root}"
VPS_PATH="${VPS_PATH:-/var/www/html}"
SSH_KEY="${SSH_KEY:-~/.ssh/dummy_deploy_key}"
SSH_PORT="${SSH_PORT:-22}"

# Derived paths
LOCAL_SERVER_WEB="server_web"
REMOTE_SERVER_WEB="${VPS_PATH}/server_web"
SERVICE_FILE="ws_gateway.service"

print_step() {
    echo -e "${BLUE}[STEP]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[OK]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if we're in the right directory
if [[ ! -f "${LOCAL_SERVER_WEB}/ws_gateway.php" ]]; then
    print_error "Run this script from project root (where server_web/ folder exists)"
    exit 1
fi

if [[ ! -f "${LOCAL_SERVER_WEB}/${SERVICE_FILE}" ]]; then
    print_error "Service file ${LOCAL_SERVER_WEB}/${SERVICE_FILE} not found"
    exit 1
fi

echo "=========================================="
echo "  WebSocket Gateway VPS Deployment"
echo "=========================================="
echo "VPS Host: ${VPS_HOST}"
echo "VPS User: ${VPS_USER}"
echo "VPS Path: ${VPS_PATH}"
echo "SSH Port: ${SSH_PORT}"
echo "=========================================="
echo ""

# Function to run command on VPS
run_remote() {
    ssh -i "${SSH_KEY}" -p "${SSH_PORT}" -o StrictHostKeyChecking=no "${VPS_USER}@${VPS_HOST}" "$1"
}

# Function to copy file to VPS
copy_to_vps() {
    local local_file=$1
    local remote_file=$2
    scp -i "${SSH_KEY}" -P "${SSH_PORT}" -o StrictHostKeyChecking=no "${local_file}" "${VPS_USER}@${VPS_HOST}:${remote_file}"
}

print_step "Testing SSH connection to VPS..."
if run_remote "echo 'SSH OK'"; then
    print_success "SSH connection successful"
else
    print_error "SSH connection failed. Check VPS_HOST, VPS_USER, SSH_KEY, SSH_PORT"
    exit 1
fi

print_step "Creating remote directory structure..."
run_remote "mkdir -p ${REMOTE_SERVER_WEB} ${VPS_PATH}/logs"
print_success "Remote directories created"

print_step "Copying ws_gateway.php to VPS..."
copy_to_vps "${LOCAL_SERVER_WEB}/ws_gateway.php" "${REMOTE_SERVER_WEB}/ws_gateway.php"
print_success "ws_gateway.php copied"

print_step "Copying ws_config.php to VPS..."
copy_to_vps "${LOCAL_SERVER_WEB}/spyadmin/include/ws_config.php" "${REMOTE_SERVER_WEB}/spyadmin/include/ws_config.php"
print_success "ws_config.php copied"

print_step "Copying db.php to VPS..."
copy_to_vps "${LOCAL_SERVER_WEB}/spyadmin/include/db.php" "${REMOTE_SERVER_WEB}/spyadmin/include/db.php"
print_success "db.php copied"

print_step "Copying child_auth_helper.php to VPS..."
copy_to_vps "${LOCAL_SERVER_WEB}/spyadmin/include/child_auth_helper.php" "${REMOTE_SERVER_WEB}/spyadmin/include/child_auth_helper.php" 2>/dev/null || print_warning "child_auth_helper.php not found (optional)"

print_step "Copying systemd service file..."
copy_to_vps "${LOCAL_SERVER_WEB}/${SERVICE_FILE}" "/tmp/${SERVICE_FILE}"
print_success "Service file copied to /tmp"

print_step "Installing systemd service on VPS..."
run_remote "sudo cp /tmp/${SERVICE_FILE} /etc/systemd/system/${SERVICE_FILE} && sudo systemctl daemon-reload"
print_success "Service installed and daemon reloaded"

print_step "Enabling and starting WebSocket Gateway service..."
run_remote "sudo systemctl enable ws_gateway && sudo systemctl restart ws_gateway"
print_success "Service enabled and started"

print_step "Waiting for service to stabilize..."
sleep 3

print_step "Checking service status..."
if run_remote "sudo systemctl is-active --quiet ws_gateway && echo 'ACTIVE'"; then
    print_success "WebSocket Gateway service is RUNNING"
else
    print_error "Service failed to start. Checking logs..."
    run_remote "sudo journalctl -u ws_gateway -n 30 --no-pager"
    exit 1
fi

print_step "Verifying ports are listening..."
run_remote "ss -tlnp | grep -E ':8001|:8002' || netstat -tlnp | grep -E ':8001|:8002'"
print_success "Ports verified"

print_step "Testing control port connectivity..."
cat << 'TEST_EOF' | run_remote "cat > /tmp/test_ws_control.php && php /tmp/test_ws_control.php"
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

print_step "Testing WebSocket device port (8001)..."
run_remote "timeout 2 bash -c 'cat < /dev/null > /dev/tcp/127.0.0.1/8001' 2>/dev/null && echo 'Port 8001: OPEN' || echo 'Port 8001: CHECK MANUALLY'"

echo ""
echo "=========================================="
echo -e "${GREEN}  DEPLOYMENT COMPLETE!${NC}"
echo "=========================================="
echo ""
echo "WebSocket Gateway is now running on VPS:"
echo "  - Device WebSocket:  ws://${VPS_HOST}:8001"
echo "  - Control Port:      127.0.0.1:8002 (internal)"
echo ""
echo "Useful commands:"
echo "  Check status:   ssh ${VPS_USER}@${VPS_HOST} 'sudo systemctl status ws_gateway'"
echo "  View logs:      ssh ${VPS_USER}@${VPS_HOST} 'sudo journalctl -u ws_gateway -f'"
echo "  Restart:        ssh ${VPS_USER}@${VPS_HOST} 'sudo systemctl restart ws_gateway'"
echo "  Stop:           ssh ${VPS_USER}@${VPS_HOST} 'sudo systemctl stop ws_gateway'"
echo ""
echo "Now test RCS functionality in SpyAdmin UI!"
echo "=========================================="