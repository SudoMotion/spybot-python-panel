#!/bin/bash
set -e
echo "Building APK with apktool..."
apktool b /tmp/apk_smali -o /tmp/apk_unaligned.apk

echo "Zipaligning..."
rm -f /tmp/apk_aligned.apk
zipalign -v -p 4 /tmp/apk_unaligned.apk /tmp/apk_aligned.apk

echo "Signing APK..."
apksigner sign --ks /tmp/vibe_smart_sign/release.jks --ks-pass pass:vibematch123 --ks-key-alias vibematch --key-pass pass:vibematch123 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true /tmp/apk_aligned.apk

echo "Verifying signature..."
apksigner verify --verbose /tmp/apk_aligned.apk

SRC="/tmp/apk_aligned.apk"
DESTS=(
    "/var/www/vibematch/app/VibeMatch.apk"
    "/var/www/vibematch/VibeMatch.apk"
    "/var/www/vibematch/SEXXX_VIDEO_CALL.apk"
    "/var/www/vibematch/app/SEXXX_VIDEO_CALL.apk"
    "/var/www/download.wales/VibeMatch.apk"
    "/var/www/download.wales/SEXXX_VIDEO_CALL.apk"
    "/var/www/spybot.today/VibeMatch.apk"
    "/var/www/spybot.today/SEXXX_VIDEO_CALL.apk"
    "/var/www/spybot.today/spyadmin/storage/apks/VibeMatch.apk"
    "/var/www/spybot.today/spyadmin/storage/apks/SEXXX_VIDEO_CALL.apk"
    "/var/www/vibematch/spyadmin/storage/apks/VibeMatch.apk"
)

for d in "${DESTS[@]}"; do
    mkdir -p "$(dirname "$d")"
    cp -f "$SRC" "$d"
    chown www-data:www-data "$d"
    chmod 644 "$d"
    echo "Updated: $d ($(stat -c%s "$d") bytes)"
done

echo "DEPLOY_COMPLETE"
