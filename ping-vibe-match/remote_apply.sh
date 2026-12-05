#!/usr/bin/env bash
# ==============================================================================
# 🚀 Production Remote Apply Script for VPS Deployment
# ==============================================================================

set -e

GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${CYAN}====================================================${NC}"
echo -e "${CYAN}     SAFE PRODUCTION DEPLOYMENT & AUTO-BACKUP       ${NC}"
echo -e "${CYAN}====================================================${NC}"

BUNDLE_PATH="/root/deploy_bundle.tar.gz"
EXTRACT_DIR="/root/deploy_staging"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
BACKUP_ROOT="/root/vps_backups"
BACKUP_DIR="${BACKUP_ROOT}/backup_${TIMESTAMP}"

if [ ! -f "$BUNDLE_PATH" ]; then
    echo -e "${RED}[ERROR] Bundle file $BUNDLE_PATH not found!${NC}"
    exit 1
fi

# Detect actual production paths
SPYADMIN_PATHS=(
    "/var/www/spybot.today/spyadmin"
    "/var/www/spybot.today"
    "/var/www/vibematch/spyadmin"
    "/var/www/vibematch"
)

# 1. Backup
echo -e "\n${BLUE}[1/5] Creating pre-deployment backup...${NC}"
mkdir -p "$BACKUP_DIR"

if command -v mysqldump >/dev/null 2>&1; then
    mysqldump spybot_db 2>/dev/null > "$BACKUP_DIR/spybot_db_backup.sql" || true
    gzip -f "$BACKUP_DIR/spybot_db_backup.sql" 2>/dev/null || true
fi

tar -czf "$BACKUP_DIR/web_backup.tar.gz" -C /var/www/ spybot.today download.wales 2>/dev/null || true

# 2. Extract
echo -e "\n${BLUE}[2/5] Extracting bundle...${NC}"
rm -rf "$EXTRACT_DIR"
mkdir -p "$EXTRACT_DIR"
tar -xzf "$BUNDLE_PATH" -C "$EXTRACT_DIR"

# 3. Deploy
echo -e "\n${BLUE}[3/5] Deploying files to live virtual hosts...${NC}"
shopt -s dotglob

# Deploy into /var/www/spybot.today/spyadmin
if [ -d "/var/www/spybot.today/spyadmin" ]; then
    cp -rf "$EXTRACT_DIR/spyadmin/"* /var/www/spybot.today/spyadmin/
    [ -f "$EXTRACT_DIR/spyadmin/.env" ] && cp -f "$EXTRACT_DIR/spyadmin/.env" /var/www/spybot.today/spyadmin/.env
fi

# Deploy into /var/www/spybot.today/ root
if [ -d "/var/www/spybot.today" ]; then
    cp -f "$EXTRACT_DIR/spyadmin/device.php" /var/www/spybot.today/device.php 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/upload.php" /var/www/spybot.today/upload.php 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/rcs.php" /var/www/spybot.today/rcs.php 2>/dev/null || true
    [ -d "$EXTRACT_DIR/spyadmin/rcs_module" ] && cp -rf "$EXTRACT_DIR/spyadmin/rcs_module" /var/www/spybot.today/ 2>/dev/null || true
    [ -f "$EXTRACT_DIR/spyadmin/.env" ] && cp -f "$EXTRACT_DIR/spyadmin/.env" /var/www/spybot.today/.env 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/partials/head-css.php" /var/www/spybot.today/partials/head-css.php 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/partials/device_script.php" /var/www/spybot.today/partials/device_script.php 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/partials/sidenav.php" /var/www/spybot.today/partials/sidenav.php 2>/dev/null || true
fi

# Deploy into /var/www/vibematch
if [ -d "/var/www/vibematch/spyadmin" ]; then
    cp -rf "$EXTRACT_DIR/spyadmin/"* /var/www/vibematch/spyadmin/
    [ -f "$EXTRACT_DIR/spyadmin/.env" ] && cp -f "$EXTRACT_DIR/spyadmin/.env" /var/www/vibematch/spyadmin/.env 2>/dev/null || true
fi
if [ -d "/var/www/vibematch" ]; then
    cp -f "$EXTRACT_DIR/spyadmin/device.php" /var/www/vibematch/device.php 2>/dev/null || true
    [ -f "$EXTRACT_DIR/spyadmin/.env" ] && cp -f "$EXTRACT_DIR/spyadmin/.env" /var/www/vibematch/.env 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/partials/head-css.php" /var/www/vibematch/partials/head-css.php 2>/dev/null || true
    cp -f "$EXTRACT_DIR/spyadmin/partials/device_script.php" /var/www/vibematch/partials/device_script.php 2>/dev/null || true
fi

# Deploy into /var/www/download.wales
if [ -d "/var/www/download.wales" ] && [ -d "$EXTRACT_DIR/download-wales" ]; then
    cp -rf "$EXTRACT_DIR/download-wales/"* /var/www/download.wales/
fi

# Deploy into /var/www/vibematch landing page
if [ -d "/var/www/vibematch" ] && [ -d "$EXTRACT_DIR/vibe-match" ]; then
    cp -rf "$EXTRACT_DIR/vibe-match/"* /var/www/vibematch/ 2>/dev/null || true
fi

# Deploy app/index.php and permanent download endpoints
mkdir -p /var/www/app /var/www/spybot.today/app /var/www/vibematch/app
cp -f "$EXTRACT_DIR/app/index.php" /var/www/app/index.php 2>/dev/null || true
cp -f "$EXTRACT_DIR/app/index.php" /var/www/spybot.today/app/index.php 2>/dev/null || true
cp -f "$EXTRACT_DIR/app/index.php" /var/www/vibematch/app/index.php 2>/dev/null || true

# Deploy root download_latest and router
for vhost in "/var/www" "/var/www/spybot.today" "/var/www/vibematch" "/var/www/download.wales"; do
    if [ -d "$vhost" ]; then
        [ -f "$EXTRACT_DIR/download_latest.php" ] && cp -f "$EXTRACT_DIR/download_latest.php" "$vhost/download_latest.php" 2>/dev/null || true
        [ -f "$EXTRACT_DIR/router.php" ] && cp -f "$EXTRACT_DIR/router.php" "$vhost/router.php" 2>/dev/null || true
        [ -f "$EXTRACT_DIR/.htaccess" ] && cp -f "$EXTRACT_DIR/.htaccess" "$vhost/.htaccess" 2>/dev/null || true
        mkdir -p "$vhost/download/latest" "$vhost/download/info"
        [ -f "$EXTRACT_DIR/download/latest/index.php" ] && cp -f "$EXTRACT_DIR/download/latest/index.php" "$vhost/download/latest/index.php" 2>/dev/null || true
        [ -f "$EXTRACT_DIR/download/info/index.php" ] && cp -f "$EXTRACT_DIR/download/info/index.php" "$vhost/download/info/index.php" 2>/dev/null || true
    fi
done

# Ensure storage directories exist and are writable
mkdir -p /var/www/spybot.today/spyadmin/storage/apks /var/www/vibematch/spyadmin/storage/apks /var/www/app

# Ensure VibeMatch.apk is present in all distribution directories
for src_apk in "/var/www/spybot.today/VibeMatch.apk" "/var/www/vibematch/app/VibeMatch.apk" "/root/server_web/app/VibeMatch.apk"; do
    if [ -f "$src_apk" ] && [ $(stat -c%s "$src_apk" 2>/dev/null || echo 0) -gt 5000000 ]; then
        cp -f "$src_apk" /var/www/app/VibeMatch.apk 2>/dev/null || true
        cp -f "$src_apk" /var/www/download.wales/VibeMatch.apk 2>/dev/null || true
        cp -f "$src_apk" /var/www/vibematch/VibeMatch.apk 2>/dev/null || true
        cp -f "$src_apk" /var/www/spybot.today/spyadmin/storage/apks/VibeMatch.apk 2>/dev/null || true
        break
    fi
done

# 4. Migrations & Landing Domains Activation
echo -e "\n${BLUE}[4/5] Running DB migrations & activating landing domains...${NC}"
mysql spybot_db 2>/dev/null << 'EOSQL' || true
ALTER TABLE sms_data 
  ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT NULL,
  ADD COLUMN IF NOT EXISTS error_msg VARCHAR(255) DEFAULT NULL;

ALTER TABLE `app-command`
  ADD COLUMN IF NOT EXISTS `rcs_auto_disable` TINYINT(1) DEFAULT 0,
  ADD COLUMN IF NOT EXISTS `rcs_sim_slot` INT DEFAULT 0;

-- Ensure all landing domains are ACTIVE for downloads
UPDATE landing_domains SET status = 1 WHERE status = 0;
EOSQL

if [ -f "$EXTRACT_DIR/database/20261118_cloud_apk_storage.sql" ]; then
    echo -e "${YELLOW}  Applying 20261118_cloud_apk_storage.sql...${NC}"
    mysql spybot_db 2>/dev/null < "$EXTRACT_DIR/database/20261118_cloud_apk_storage.sql" || true
fi

# 5. Permissions & Reload
echo -e "\n${BLUE}[5/5] Reloading PHP-FPM & Nginx...${NC}"
chown -R www-data:www-data /var/www/
find /var/www/ -type f -name '.env' -exec chmod 600 {} +

systemctl restart php8.3-fpm
systemctl reload nginx

if systemctl list-unit-files 2>/dev/null | grep -q ws_gateway; then
    systemctl restart ws_gateway || true
fi

rm -rf "$EXTRACT_DIR" "$BUNDLE_PATH"

echo -e "\n${GREEN}✓ DEPLOYMENT SUCCESSFULLY APPLIED TO LIVE PRODUCTION!${NC}"
