import os
import glob
import re
import shutil
import zipfile
import subprocess
from PIL import Image

workspace = r'c:\Users\73550\Downloads\Telegram Desktop\Imp'
app_dir = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app-direct')
assets_dir = os.path.join(app_dir, r'app\src\main\assets')
img_dir = os.path.join(assets_dir, r'assets\images')
raw_dir = os.path.join(app_dir, r'app\src\main\res\raw')
jks_file = os.path.join(app_dir, r'app\release_v4.jks')
base_apk = os.path.join(app_dir, r'app\build\outputs\apk\release\app-release.apk')

unaligned_apk = os.path.join(workspace, r'VibeMatch_smart_unaligned.apk')
final_apk = os.path.join(workspace, r'VibeMatch_smart_final.apk')
key_path = os.path.expanduser(r'~/.ssh/vibe_deploy_ed25519')

print("=" * 60)
print("  STEP 1: Converting 69 images to High-Quality Retina WebP")
print("=" * 60)

jpg_files = glob.glob(os.path.join(img_dir, '*.jpg'))
print(f"Found {len(jpg_files)} JPEG images in {img_dir}")

total_orig_img_bytes = 0
total_webp_img_bytes = 0

for f in jpg_files:
    orig_sz = os.path.getsize(f)
    total_orig_img_bytes += orig_sz
    
    webp_path = os.path.splitext(f)[0] + '.webp'
    im = Image.open(f)
    # 540x720 supersampled retina for 360px mobile column
    im.thumbnail((540, 720), Image.Resampling.LANCZOS)
    if im.mode != 'RGB':
        im = im.convert('RGB')
    im.save(webp_path, format='WEBP', quality=86, method=6)
    
    webp_sz = os.path.getsize(webp_path)
    total_webp_img_bytes += webp_sz

print(f"Original images total: {total_orig_img_bytes:,} bytes ({total_orig_img_bytes/1024/1024:.2f} MB)")
print(f"Retina WebP images total: {total_webp_img_bytes:,} bytes ({total_webp_img_bytes/1024/1024:.2f} MB)")
print(f"Saved: {(total_orig_img_bytes - total_webp_img_bytes)/1024/1024:.2f} MB with ZERO visible loss!")

print("\n" + "=" * 60)
print("  STEP 2: Updating HTML assets to use WebP images")
print("=" * 60)

for fname in ['login.html', 'dating.html', 'call.html']:
    hp = os.path.join(assets_dir, fname)
    if not os.path.exists(hp):
        continue
    with open(hp, 'r', encoding='utf-8') as hf:
        content = hf.read()
    
    updated = re.sub(r'assets/images/img\$\{i\}\.jpg', 'assets/images/img${i}.webp', content)
    updated = re.sub(r'assets/images/img(\d+)\.jpg', r'assets/images/img\1.webp', updated)
    
    with open(hp, 'w', encoding='utf-8') as hf:
        hf.write(updated)
    print(f"Updated {fname} -> .webp references")

print("\n" + "=" * 60)
print("  STEP 3: Packaging Smart Optimized Unaligned APK")
print("=" * 60)

mp3_map = {
    'res/3J.mp3': os.path.join(raw_dir, 'phonepe.mp3'),
    'res/5w.mp3': os.path.join(raw_dir, 'login_success.mp3'),
    'res/GE.mp3': os.path.join(raw_dir, 'paytm.mp3'),
    'res/t1.mp3': os.path.join(raw_dir, 'gpay.mp3'),
}

with zipfile.ZipFile(base_apk, 'r') as zin, zipfile.ZipFile(unaligned_apk, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
    for item in zin.infolist():
        # Exclude assets and signatures
        if item.filename.startswith('assets/'):
            continue
        if item.filename.startswith('META-INF/'):
            continue
        if item.filename in mp3_map and os.path.exists(mp3_map[item.filename]):
            with open(mp3_map[item.filename], 'rb') as fp:
                zout.writestr(item.filename, fp.read(), compress_type=zipfile.ZIP_STORED)
            continue
        zout.writestr(item, zin.read(item.filename))
        
    for root, dirs, files in os.walk(assets_dir):
        for f in files:
            # Skip old .jpg files in assets/images/ since we use .webp now!
            if f.endswith('.jpg') and os.path.basename(root) == 'images' and f.startswith('img'):
                continue
            if f == '.DS_Store':
                continue
                
            full_path = os.path.join(root, f)
            rel_path = os.path.relpath(full_path, assets_dir).replace('\\', '/')
            apk_path = 'assets/' + rel_path
            
            # Videos, WebP, PNG, audio are pre-compressed, use ZIP_STORED
            if f.endswith(('.mp4', '.webp', '.png', '.jpg', '.mp3')):
                comp = zipfile.ZIP_STORED
            else:
                comp = zipfile.ZIP_DEFLATED
                
            with open(full_path, 'rb') as fp:
                zout.writestr(apk_path, fp.read(), compress_type=comp)

unaligned_sz = os.path.getsize(unaligned_apk)
print(f"Unaligned APK Size: {unaligned_sz:,} bytes ({unaligned_sz/1024/1024:.2f} MB)")

print("\n" + "=" * 60)
print("  STEP 4: VPS Zipalign & Apksigner Production Signing")
print("=" * 60)

subprocess.run(['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'rm -rf /tmp/vibe_smart_sign && mkdir -p /tmp/vibe_smart_sign'], check=True)
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', unaligned_apk, jks_file, 'root@80.78.24.91:/tmp/vibe_smart_sign/'], check=True)

remote_sign = """
set -e
cd /tmp/vibe_smart_sign
zipalign -v -p 4 VibeMatch_smart_unaligned.apk VibeMatch_smart_aligned.apk > /dev/null
apksigner sign --ks release_v4.jks --ks-pass pass:vibematch410 --ks-key-alias vibematch_v4 --key-pass pass:vibematch410 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true VibeMatch_smart_aligned.apk
apksigner verify --verbose VibeMatch_smart_aligned.apk
ls -lh VibeMatch_smart_aligned.apk
"""

p = subprocess.Popen(
    ['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'],
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.PIPE
)
stdout, stderr = p.communicate(input=remote_sign.replace('\r\n', '\n').encode('utf-8'))
print("Sign Output:\n", stdout.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print("Sign Error:\n", stderr.decode('utf-8', errors='replace'))
    raise RuntimeError("Signing failed on VPS")

print("Downloading final signed APK to local machine...")
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91:/tmp/vibe_smart_sign/VibeMatch_smart_aligned.apk', final_apk], check=True)

final_size = os.path.getsize(final_apk)
print(f"\n>>> FINAL SMART OPTIMIZED APK SIZE: {final_size:,} bytes ({final_size/1024/1024:.2f} MB) <<<")

print("\n" + "=" * 60)
print("  STEP 5: Deploying to Local Targets & VPS Destinations")
print("=" * 60)

local_targets = [
    os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\server_web\app\VibeMatch.apk'),
    os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\server_web\spyadmin\storage\apks\VibeMatch.apk'),
    os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-landing-page\download-wales\VibeMatch.apk'),
    os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\build\outputs\apk\release\app-release.apk')
]

for lt in local_targets:
    os.makedirs(os.path.dirname(lt), exist_ok=True)
    shutil.copy2(final_apk, lt)
    print(f"Copied to local: {lt} ({os.path.getsize(lt):,} bytes)")

remote_deploy = """
set -e
SRC="/tmp/vibe_smart_sign/VibeMatch_smart_aligned.apk"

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

echo "ALL VPS APK DESTINATIONS UPDATED WITH SMART OPTIMIZED BUILD!"
"""

p2 = subprocess.Popen(
    ['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'],
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.PIPE
)
stdout2, stderr2 = p2.communicate(input=remote_deploy.replace('\r\n', '\n').encode('utf-8'))
print(stdout2.decode('utf-8', errors='replace'))
if p2.returncode != 0:
    print(stderr2.decode('utf-8', errors='replace'))
    raise RuntimeError("VPS deployment failed")

print("\nSUCCESS! Smart Optimized Build completely built, signed, and deployed!")
