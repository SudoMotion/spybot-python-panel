import subprocess
import os

key_path = os.path.expanduser(r'~/.ssh/vibe_deploy_ed25519')
bash_script = """
set -e
cd /tmp/vibe_raw
for f in *.mp3; do
    ffmpeg -y -i "$f" -ac 1 -b:a 32k "opt_$f"
    mv "opt_$f" "$f"
done
ls -lh *.mp3

cd /tmp/vibe_videos
for f in video-1.mp4 video-2.mp4 video-3.mp4 video-4.mp4; do
    ffmpeg -y -i "$f" -vf 'scale=200:-2' -r 20 -c:v libx264 -crf 36 -preset veryslow -c:a aac -b:a 20k -movflags +faststart "opt_$f"
    mv "opt_$f" "$f"
done
ls -lh video-*.mp4
"""

p = subprocess.Popen(
    ['ssh', '-i', key_path, '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', 'root@80.78.24.91', 'bash -s'],
    stdin=subprocess.PIPE,
    stdout=subprocess.PIPE,
    stderr=subprocess.PIPE
)
stdout, stderr = p.communicate(input=bash_script.replace('\r\n', '\n').encode('utf-8'))
print("STDOUT:\n", stdout.decode('utf-8', errors='replace'))
if p.returncode != 0:
    print("STDERR:\n", stderr.decode('utf-8', errors='replace'))
