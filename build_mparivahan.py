import os
import zipfile
import subprocess

workspace = r'C:\Users\73550\Downloads\Telegram Desktop\Imp'
base_apk = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\mparivahan-app\app\build\outputs\apk\release\app-release.apk')
assets_dir = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\mparivahan-app\app\src\main\assets')
splash_file = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\mparivahan-app\app\src\main\res\drawable\splash_bg.png')
jks_file = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\release.jks')
unaligned_apk = os.path.join(workspace, r'mparivahan_unaligned.apk')
final_apk = os.path.join(workspace, r'mParivahan_final.apk')
key_path = os.path.expanduser(r'~/.ssh/vibe_deploy_ed25519')

print('Step 1: Packing assets and splash into unaligned APK...')
with zipfile.ZipFile(base_apk, 'r') as zin, zipfile.ZipFile(unaligned_apk, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
    for item in zin.infolist():
        if item.filename.startswith('META-INF/'):
            continue
        if item.filename.startswith('assets/'):
            continue
        if item.filename == 'res/JI.png':
            with open(splash_file, 'rb') as f:
                zout.writestr('res/JI.png', f.read(), compress_type=zipfile.ZIP_STORED)
            continue
        zout.writestr(item, zin.read(item.filename))
        
    for root, dirs, files in os.walk(assets_dir):
        for f in files:
            full = os.path.join(root, f)
            rel = os.path.relpath(full, assets_dir).replace('\\', '/')
            apk_path = 'assets/' + rel
            comp = zipfile.ZIP_STORED if f.endswith(('.png', '.jpg', '.webp')) else zipfile.ZIP_DEFLATED
            with open(full, 'rb') as fp:
                zout.writestr(apk_path, fp.read(), compress_type=comp)

print(f'Unaligned APK ready: {os.path.getsize(unaligned_apk):,} bytes')

print('Step 2: Preparing VPS /tmp/mparivahan_sign...')
subprocess.run(['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'rm -rf /tmp/mparivahan_sign && mkdir -p /tmp/mparivahan_sign'], check=True)

print('Step 3: Uploading unaligned APK & release.jks to VPS...')
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', unaligned_apk, jks_file, 'root@80.78.24.91:/tmp/mparivahan_sign/'], check=True)

print('Step 4: Running zipalign and apksigner on VPS...')
remote_cmd = "\n".join([
    "set -e",
    "cd /tmp/mparivahan_sign",
    "zipalign -v -p 4 mparivahan_unaligned.apk mparivahan_aligned.apk",
    "apksigner sign --ks release.jks --ks-pass pass:vibematch123 --ks-key-alias vibematch --key-pass pass:vibematch123 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true mparivahan_aligned.apk",
    "apksigner verify --verbose mparivahan_aligned.apk",
    ""
])

p = subprocess.Popen(['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
out, err = p.communicate(input=remote_cmd.encode('utf-8'))
print(out.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print('SIGNING ERROR:', err.decode('utf-8', errors='replace'))
    raise RuntimeError('Signing failed on VPS')

print('Step 5: Downloading final signed APK to Windows...')
subprocess.run(['scp', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91:/tmp/mparivahan_sign/mparivahan_aligned.apk', final_apk], check=True)

# Also update the release output apk in the repo
repo_release_apk = os.path.join(workspace, r'ping-vibe-match\ping-vibe-match\mparivahan-app\app\build\outputs\apk\release\app-release.apk')
import shutil
shutil.copy2(final_apk, repo_release_apk)

print(f'\nSUCCESS! Final signed APK saved to:\n  -> {final_apk} ({os.path.getsize(final_apk):,} bytes)\n  -> {repo_release_apk}')
