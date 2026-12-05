#!/usr/bin/env bash
# ==============================================================================
# 🛡️ Production Server Security & Hardening Script
# Target OS: Ubuntu 22.04 / 24.04 LTS or Debian 11 / 12
# ==============================================================================

set -e

# Colors for terminal output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

echo -e "${CYAN}================================================================${NC}"
echo -e "${CYAN}   🚀 Starting Automated Production Server Security Setup      ${NC}"
echo -e "${CYAN}================================================================${NC}"

# 1. Root check
if [ "$EUID" -ne 0 ]; then
    echo -e "${RED}[ERROR] Please run this script as root or with sudo:${NC}"
    echo "sudo bash setup_security.sh"
    exit 1
fi

# 2. Update System Packages
echo -e "\n${BLUE}[1/7] Updating system package repository...${NC}"
apt-get update -y
DEBIAN_FRONTEND=noninteractive apt-get upgrade -y -o Dpkg::Options::="--force-confdef" -o Dpkg::Options::="--force-confold"

# 3. Install Essential Security Packages
echo -e "\n${BLUE}[2/7] Installing security tools (UFW, Fail2ban, Unattended-Upgrades)...${NC}"
DEBIAN_FRONTEND=noninteractive apt-get install -y ufw fail2ban unattended-upgrades curl git htop

# 4. Configure Automatic Security Updates
echo -e "\n${BLUE}[3/7] Enabling automatic security patches (Unattended Upgrades)...${NC}"
dpkg-reconfigure -f noninteractive -p low unattended-upgrades
echo -e "${GREEN}✓ Unattended security upgrades enabled.${NC}"

# 5. SSH Hardening (Custom Port & Root Login Restriction)
echo -e "\n${BLUE}[4/8] Checking SSH Configuration...${NC}"

# Detect active SSH port
SSH_PORT=$(grep -E "^Port [0-9]+" /etc/ssh/sshd_config 2>/dev/null | awk '{print $2}' || true)
if [ -z "$SSH_PORT" ]; then
    SSH_PORT=22
fi
echo -e "Current SSH port is: ${YELLOW}${SSH_PORT}${NC}"

# Optional prompt to change port
if [ -t 0 ]; then
    read -t 20 -p "Would you like to change default SSH Port (e.g. 2222)? [Press ENTER to keep ${SSH_PORT}]: " USER_SSH_PORT || true
    if [ -n "$USER_SSH_PORT" ] && [ "$USER_SSH_PORT" -ge 1024 ] && [ "$USER_SSH_PORT" -le 65535 ]; then
        SSH_PORT=$USER_SSH_PORT
        if grep -qE "^#?Port [0-9]+" /etc/ssh/sshd_config; then
            sed -i -E "s/^#?Port [0-9]+/Port ${SSH_PORT}/" /etc/ssh/sshd_config
        else
            echo "Port ${SSH_PORT}" >> /etc/ssh/sshd_config
        fi
        echo -e "${GREEN}✓ Updated SSH port to ${SSH_PORT} in /etc/ssh/sshd_config${NC}"
        systemctl restart sshd 2>/dev/null || systemctl restart ssh 2>/dev/null || true
    fi

    read -t 20 -p "Disable direct root password login? (Only if you have created a sudo user!) [y/N]: " DISABLE_ROOT || true
    if [[ "$DISABLE_ROOT" =~ ^[Yy]$ ]]; then
        sed -i -E 's/^#?PermitRootLogin.*/PermitRootLogin no/' /etc/ssh/sshd_config
        echo -e "${GREEN}✓ Disabled root login (PermitRootLogin no)${NC}"
        systemctl restart sshd 2>/dev/null || systemctl restart ssh 2>/dev/null || true
    fi
fi

# 6. Configure UFW Firewall
echo -e "\n${BLUE}[5/8] Configuring UFW Firewall...${NC}"

# Reset and configure UFW rules
ufw --force reset >/dev/null 2>&1
ufw default deny incoming
ufw default allow outgoing

# Allow SSH first to prevent lockout!
ufw allow ${SSH_PORT}/tcp comment 'SSH Port'
echo -e "${GREEN}✓ Allowed SSH port ${SSH_PORT}/tcp${NC}"

# Allow standard web traffic
ufw allow 80/tcp comment 'HTTP Web'
ufw allow 443/tcp comment 'HTTPS Secure Web'
echo -e "${GREEN}✓ Allowed Web ports 80/tcp and 443/tcp${NC}"

# Enable UFW
echo "y" | ufw enable
ufw status verbose

# 7. Configure Fail2ban (Anti-Brute Force)
echo -e "\n${BLUE}[6/8] Configuring Fail2ban anti-brute-force defense...${NC}"

cat <<EOF > /etc/fail2ban/jail.local
[DEFAULT]
bantime  = 86400
findtime = 600
maxretry = 3
banaction = ufw

[sshd]
enabled  = true
port     = ${SSH_PORT}
logpath  = %(sshd_log)s
backend  = %(default_backend)s
maxretry = 3
EOF

systemctl enable fail2ban >/dev/null 2>&1
systemctl restart fail2ban
echo -e "${GREEN}✓ Fail2ban configured and running (Bans IP for 24 hours after 3 failed attempts).${NC}"

# 8. Secure Localhost Database Binding (MySQL / MariaDB)
echo -e "\n${BLUE}[7/8] Checking Database Network Isolation...${NC}"
MYSQL_CONF_FOUND=false
for conf in /etc/mysql/mysql.conf.d/mysqld.cnf /etc/mysql/mariadb.conf.d/50-server.cnf /etc/mysql/my.cnf; do
    if [ -f "$conf" ]; then
        MYSQL_CONF_FOUND=true
        if grep -q "bind-address" "$conf"; then
            sed -i 's/^bind-address.*/bind-address = 127.0.0.1/' "$conf"
        else
            echo "bind-address = 127.0.0.1" >> "$conf"
        fi
        echo -e "${GREEN}✓ Bound MySQL strictly to localhost (127.0.0.1) in $conf${NC}"
        systemctl restart mysql 2>/dev/null || systemctl restart mariadb 2>/dev/null || true
        break
    fi
done

if [ "$MYSQL_CONF_FOUND" = false ]; then
    echo -e "${YELLOW}ℹ MySQL/MariaDB not detected yet. Make sure to bind it to 127.0.0.1 when installed.${NC}"
fi

# 9. Web File Permissions Protection (Optional if deployed in current or target directory)
echo -e "\n${BLUE}[8/8] Checking Sensitive File Permissions...${NC}"
TARGET_DIR="${1:-$(pwd)}"

if [ -f "$TARGET_DIR/server_web/.env" ]; then
    chmod 600 "$TARGET_DIR/server_web/.env"
    echo -e "${GREEN}✓ Protected $TARGET_DIR/server_web/.env (chmod 600)${NC}"
fi

if [ -f "$TARGET_DIR/server_web/spyadmin/include/firebase-service.json" ]; then
    chmod 600 "$TARGET_DIR/server_web/spyadmin/include/firebase-service.json"
    echo -e "${GREEN}✓ Protected firebase-service.json (chmod 600)${NC}"
fi

echo -e "\n${CYAN}================================================================${NC}"
echo -e "${GREEN}🎉 Production Server Hardening Complete!${NC}"
echo -e "${CYAN}================================================================${NC}"
echo -e "Summary of active security:"
echo -e "  1. ${GREEN}UFW Firewall Active:${NC} Only Web (80, 443) and SSH (${SSH_PORT}) allowed."
echo -e "  2. ${GREEN}Fail2ban Active:${NC} Repeated failed logins auto-banned."
echo -e "  3. ${GREEN}Auto Updates:${NC} System security patches install automatically."
echo -e "  4. ${GREEN}Database Isolated:${NC} MySQL port 3306 blocked from public internet."
echo -e "  5. ${YELLOW}Next Step:${NC} Connect your domain to Cloudflare and turn ON the Proxy (Orange Cloud)."
echo -e "${CYAN}================================================================${NC}\n"
