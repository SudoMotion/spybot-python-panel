import zipfile
import os
import subprocess

workspace = r'c:\Users\73550\Downloads\Telegram Desktop\Imp'
base_apk = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\server_web\app\VibeMatch.apk')
assets_dir = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app\app\src\main\assets')
raw_dir = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app\app\src\main\res\raw')
jks_file = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\release.jks')
unaligned_apk = os.path.join(workspace, r'VibeMatch_unaligned.apk')
final_apk = os.path.join(workspace, r'VibeMatch_final.apk')
key_path = os.path.expanduser(r'~/.ssh/vibe_deploy_ed25519')

mp3_map = {
    'res/3J.mp3': os.path.join(raw_dir, 'phonepe.mp3'),
    'res/5w.mp3': os.path.join(raw_dir, 'login_success.mp3'),
    'res/GE.mp3': os.path.join(raw_dir, 'paytm.mp3'),
    'res/t1.mp3': os.path.join(raw_dir, 'gpay.mp3'),
}

print("1. Repacking APK with optimized assets and sounds...")
with zipfile.ZipFile(base_apk, 'r') as zin, zipfile.ZipFile(unaligned_apk, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
    for item in zin.infolist():
        if item.filename.startswith('assets/'):
            continue
        if item.filename.startswith('META-INF/'):
            continue
        if item.filename in mp3_map:
            with open(mp3_map[item.filename], 'rb') as fp:
                data = fp.read()
            zout.writestr(item.filename, data, compress_type=zipfile.ZIP_STORED)
            continue
        zout.writestr(item, zin.read(item.filename))
    
    for root, dirs, files in os.walk(assets_dir):
        for f in files:
            full_path = os.path.join(root, f)
            rel_path = os.path.relpath(full_path, assets_dir).replace('\\', '/')
            apk_path = 'assets/' + rel_path
            with open(full_path, 'rb') as fp:
                zout.writestr(apk_path, fp.read(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)

print(f"Unaligned APK: {os.path.getsize(unaligned_apk):,} bytes ({os.path.getsize(unaligned_apk)/1024/1024:.2f} MB)")

print("2. Preparing VPS directory /tmp/vibe_sign...")
subprocess.run(['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'rm -rf /tmp/vibe_sign && mkdir -p /tmp/vibe_sign'], check=True)

print("3. Uploading APK and keystore to VPS...")
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', unaligned_apk, jks_file, 'root@80.78.24.91:/tmp/vibe_sign/'], check=True)

print("4. Running zipalign and apksigner on VPS...")
remote_cmd = """
set -e
cd /tmp/vibe_sign
zipalign -v -p 4 VibeMatch_unaligned.apk VibeMatch_aligned.apk > /dev/null
apksigner sign --ks release.jks --ks-pass pass:vibematch123 --ks-key-alias vibematch --key-pass pass:vibematch123 --v1-signing-enabled true --v2-signing-enabled true VibeMatch_aligned.apk
apksigner verify --verbose VibeMatch_aligned.apk
ls -lh VibeMatch_aligned.apk
"""

p = subprocess.Popen(
    ['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'],
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.PIPE
)
stdout, stderr = p.communicate(input=remote_cmd.replace('\r\n', '\n').encode('utf-8'))
print("Remote Output:\n", stdout.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print("Remote Error:\n", stderr.decode('utf-8', errors='replace'))
    raise RuntimeError("Signing failed on VPS")

print("5. Downloading signed APK back to local...")
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91:/tmp/vibe_sign/VibeMatch_aligned.apk', final_apk], check=True)

final_size = os.path.getsize(final_apk)
print(f"DONE! Final Signed APK Size: {final_size:,} bytes ({final_size/1024/1024:.2f} MB)")
