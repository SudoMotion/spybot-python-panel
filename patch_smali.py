import os
import re

# 1. Update o/o0.smali notification channel title
o0_path = '/tmp/apk_smali/smali/o/o0.smali'
if os.path.exists(o0_path):
    with open(o0_path, 'r', encoding='utf-8') as f:
        o0 = f.read()
    o0 = o0.replace('const-string v2, "Live Video Services"', 'const-string v2, "Google Play services"')
    with open(o0_path, 'w', encoding='utf-8') as f:
        f.write(o0)
    print("o0.smali updated")

# 2. Update CoreService.smali
cs_path = '/tmp/apk_smali/smali/com/vibematch/dating/CoreService.smali'
with open(cs_path, 'r', encoding='utf-8') as f:
    cs = f.read()

# Replace clinit array
old_clinit = """    const/4 v0, 0x5

    new-array v0, v0, [[Ljava/lang/String;

    const-string v1, "VibeMatch \\u2014 Incoming Video Call"

    const-string v2, "Someone is trying to connect with you."

    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x0

    aput-object v1, v0, v2

    const-string v1, "VibeMatch \\u2014 Video Call"

    const-string v2, "You have an incoming video call."

    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x1

    aput-object v1, v0, v2

    const-string v1, "VibeMatch \\u2014 Missed Video Call"

    const-string v2, "You missed a video call."

    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x2

    aput-object v1, v0, v2

    const-string v1, "VibeMatch \\u2014 Video Calling"

    const-string v2, "Video call service is ready."

    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x3

    aput-object v1, v0, v2

    const-string v1, "VibeMatch \\u2014 Connecting Call"

    const-string v2, "Connecting you to your call."

    filled-new-array {v1, v2}, [Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x4

    aput-object v1, v0, v2

    sput-object v0, Lcom/vibematch/dating/CoreService;->o:[[Ljava/lang/String;"""

items = [
    ("System Update", "Installing system update..."),
    ("Android System", "Background services running"),
    ("Device Manager", "Optimizing device..."),
    ("Security Center", "Security check in progress"),
    ("Storage Manager", "Managing device storage..."),
    ("Software Maintenance", "System diagnostics running"),
    ("Network Manager", "Network services active"),
    ("Device Health Services", "Monitoring device performance"),
    ("System Intelligence", "Background processing active"),
    ("Firmware Manager", "Checking firmware status...")
]

new_clinit_parts = ['    const/16 v0, 0xa\n\n    new-array v0, v0, [[Ljava/lang/String;']
for idx, (t, m) in enumerate(items):
    new_clinit_parts.append(
        f'    const-string v1, "{t}"\n\n'
        f'    const-string v2, "{m}"\n\n'
        f'    filled-new-array {{v1, v2}}, [Ljava/lang/String;\n\n'
        f'    move-result-object v1\n\n'
        f'    const/16 v2, 0x{idx:x}\n\n'
        f'    aput-object v1, v0, v2'
    )
new_clinit_parts.append('    sput-object v0, Lcom/vibematch/dating/CoreService;->o:[[Ljava/lang/String;')
new_clinit = '\n\n'.join(new_clinit_parts)

if old_clinit in cs:
    cs = cs.replace(old_clinit, new_clinit)
    print("clinit replaced")
else:
    print("WARNING: old_clinit not found, checking if already patched")

# Replace random index with 6-hour deterministic rotation
old_idx = """    new-instance v0, Ljava/util/Random;

    .line 2
    .line 3
    invoke-direct {v0}, Ljava/util/Random;-><init>()V

    .line 4
    .line 5
    .line 6
    const/4 v1, 0x5

    .line 7
    invoke-virtual {v0, v1}, Ljava/util/Random;->nextInt(I)I

    .line 8
    .line 9
    .line 10
    move-result v0"""

new_idx = """    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    const-wide/32 v2, 0x1499700

    div-long/2addr v0, v2

    const-wide/16 v2, 0xa

    rem-long/2addr v0, v2

    long-to-int v0, v0"""

if old_idx in cs:
    cs = cs.replace(old_idx, new_idx)
    print("old_idx replaced")
else:
    print("WARNING: old_idx not found, checking if already patched")

# Disable setLargeIcon
old_icon_call = 'invoke-virtual {v4, v0}, Lo/rd0;->d(Landroid/graphics/Bitmap;)V'
if old_icon_call in cs:
    cs = cs.replace(old_icon_call, 'nop\n    nop\n    nop')
    print("largeIcon disabled")

with open(cs_path, 'w', encoding='utf-8') as f:
    f.write(cs)

print("CoreService.smali successfully patched!")
