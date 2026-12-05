import re

p3 = 'ping-vibe-match/ping-vibe-match/vibe-match-app-direct/app/src/main/assets/payment.html'
with open(p3, 'r', encoding='utf-8') as f:
    c = f.read()

c = re.sub(r'<link[^>]*cdnjs\.cloudflare\.com[^>]*>', '<link href="assets/css/fontawesome.css" rel="stylesheet" />', c, flags=re.DOTALL)
with open(p3, 'w', encoding='utf-8') as f:
    f.write(c)

print('Updated payment.html')
