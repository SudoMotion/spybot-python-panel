import os
import zipfile
import subprocess

apks_to_check = {
    "Local VibeMatch_smart_final.apk": r"C:\Users\73550\Downloads\Telegram Desktop\Imp\VibeMatch_smart_final.apk",
    "Local VibeMatch_final.apk": r"C:\Users\73550\Downloads\Telegram Desktop\VibeMatch_final.apk",
    "Local server_web VibeMatch.apk": r"C:\Users\73550\Downloads\Telegram Desktop\Imp\ping-vibe-match\ping-vibe-match\server_web\app\VibeMatch.apk",
}

for name, path in apks_to_check.items():
    if os.path.exists(path):
        size = os.path.getsize(path)
        with zipfile.ZipFile(path, 'r') as z:
            payment_has_cross = b"fa-chevron-right" in z.read("assets/payment.html")
            pay_has_new_text = b"Enter UPI PIN To Connect Video Call Instantly" in z.read("assets/pay.html")
        print(f"[{name}] ({size:,} bytes)")
        print(f"  - Cross '[x]' in payment.html: {'YES (UNFIXED)' if payment_has_cross else 'NO (FIXED)'}")
        print(f"  - New UPI PIN design: {'YES (FIXED)' if pay_has_new_text else 'NO (UNFIXED)'}")
    else:
        print(f"[{name}] NOT FOUND")

# Check VPS
print("\nChecking VPS /var/www/download.wales/VibeMatch.apk...")
cmd = 'ssh -i ~/.ssh/vibe_deploy_ed25519 -o BatchMode=yes -o StrictHostKeyChecking=no root@80.78.24.91 "ls -l /var/www/download.wales/VibeMatch.apk; ls -l /var/www/vibematch/app/VibeMatch.apk"'
res = subprocess.run(cmd, shell=True, capture_output=True, text=True)
print(res.stdout)

