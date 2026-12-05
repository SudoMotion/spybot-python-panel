import shutil
import os
import subprocess

src_apk = r'c:\Users\73550\Downloads\Telegram Desktop\Imp\VibeMatch_direct_final.apk'
key_path = os.path.expanduser(r'~/.ssh/vibe_deploy_ed25519')

# Local targets
local_targets = [
    r'c:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\server_web\app\VibeMatch.apk',
    r'c:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\server_web\spyadmin\storage\apks\VibeMatch.apk',
    r'c:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\vibe-match-landing-page\download-wales\VibeMatch.apk',
    r'c:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\build\outputs\apk\release\app-release.apk'
]

for t in local_targets:
    os.makedirs(os.path.dirname(t), exist_ok=True)
    shutil.copy2(src_apk, t)
    print(f"Copied to {t} ({os.path.getsize(t):,} bytes)")

# Remote deploy to VPS
print("\nUploading to VPS /tmp/VibeMatch.apk...")
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', src_apk, 'root@80.78.24.91:/tmp/VibeMatch.apk'], check=True)

remote_script = """
set -e
SRC="/tmp/VibeMatch.apk"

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

echo "ALL VPS APK DESTINATIONS UPDATED SUCCESSFULLY!"
"""

p = subprocess.Popen(
    ['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'],
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.PIPE
)
stdout, stderr = p.communicate(input=remote_script.replace('\r\n', '\n').encode('utf-8'))
print("\nRemote Output:\n", stdout.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print("Remote Error:\n", stderr.decode('utf-8', errors='replace'))
    raise RuntimeError("VPS APK deployment failed")

print("Deployment to VPS complete!")
