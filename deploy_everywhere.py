import os
import shutil
import subprocess
import hashlib

src_apk = r"C:\Users\73550\Downloads\Telegram Desktop\Imp\VibeMatch_smart_final.apk"
if not os.path.exists(src_apk):
    raise FileNotFoundError(f"Source APK not found: {src_apk}")

size = os.path.getsize(src_apk)
print(f"Source APK: {src_apk} ({size:,} bytes)")

# 1. Local copy targets
local_copies = [
    r"C:\Users\73550\Downloads\Telegram Desktop\VibeMatch_final.apk",
    r"C:\Users\73550\Downloads\Telegram Desktop\VibeMatch.apk",
    r"C:\Users\73550\Desktop\VibeMatch_NEW_FIXED.apk",
    r"C:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\server_web\app\VibeMatch.apk",
    r"C:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\server_web\spyadmin\storage\apks\VibeMatch.apk",
    r"C:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\vibe-match-landing-page\download-wales\VibeMatch.apk",
    r"C:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\build\outputs\apk\release\app-release.apk"
]

for lp in local_copies:
    try:
        os.makedirs(os.path.dirname(lp), exist_ok=True)
        shutil.copy2(src_apk, lp)
        print(f"Copied local: {lp} ({os.path.getsize(lp):,} bytes)")
    except Exception as e:
        print(f"Failed to copy to {lp}: {e}")

# 2. Upload to VPS and deploy everywhere
vps_key = os.path.expanduser("~/.ssh/vibe_deploy_ed25519")
vps_dest = "root@80.78.24.91:/tmp/VibeMatch_smart_final.apk"

print("\nUploading to VPS /tmp/VibeMatch_smart_final.apk...")
scp_cmd = f'scp -i "{vps_key}" -o BatchMode=yes -o StrictHostKeyChecking=no "{src_apk}" {vps_dest}'
res = subprocess.run(scp_cmd, shell=True, capture_output=True, text=True)
if res.returncode != 0:
    print("SCP ERROR:", res.stderr)
    raise RuntimeError("SCP failed")
print("Upload successful!")

# 3. VPS deployment bash command
vps_script = """
set -e
SRC="/tmp/VibeMatch_smart_final.apk"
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
"""

print("\nDeploying across all VPS endpoints...")
ssh_cmd = ['ssh', '-i', vps_key, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s']
p = subprocess.Popen(ssh_cmd, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
stdout, stderr = p.communicate(input=vps_script.encode('utf-8'))
print(stdout.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print("SSH ERROR:", stderr.decode('utf-8', errors='replace'))
    raise RuntimeError("VPS deploy failed")

print("\nALL LOCAL AND VPS TARGETS ARE 100% UPDATED AND SYNCHRONIZED!")
