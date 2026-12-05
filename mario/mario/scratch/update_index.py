import re

with open('index.html', 'r', encoding='utf-8') as f:
    content = f.read()

# 1. Update .mario-header CSS
old_css = '''/* ── RESTORED MARIO LOGO & BRAND HEADER ── */
.mario-header{
  position:relative;
  display:flex;
  flex-direction:column;
  align-items:center;
  justify-content:center;
  padding:34px 16px 22px;
  background:linear-gradient(180deg, rgba(16,16,28,0.95) 0%, rgba(7,7,12,0.98) 100%);
  border-bottom:1px solid rgba(229,37,33,0.25);
  box-shadow:0 8px 30px rgba(0,0,0,0.65), 0 2px 20px rgba(229,37,33,0.18);
  overflow:hidden;
  text-align:center;
}
.mario-ambient-glow{
  position:absolute;
  top:-50px;
  width:420px;
  height:260px;
  background:radial-gradient(ellipse at 50% 40%, rgba(229,37,33,0.32) 0%, rgba(138,10,8,0.15) 45%, transparent 72%);
  pointer-events:none;
  z-index:0;
}
.mario-logo-wrap{
  position:relative;
  z-index:2;
  width:104px;
  height:104px;
  border-radius:50%;
  border:2.5px solid var(--ruby);
  box-shadow:0 0 35px var(--ruby-glow), 0 4px 18px rgba(0,0,0,0.6);
  overflow:hidden;
  margin:0 auto 14px;
  background:#fff;
  transition:transform 0.3s cubic-bezier(0.16,1,0.3,1), box-shadow 0.3s ease;
}
.mario-logo-wrap:hover{
  transform:scale(1.05);
  box-shadow:0 0 45px rgba(229,37,33,0.65);
}
.mario-logo-wrap img{
  width:100%;
  height:100%;
  object-fit:cover;
  display:block;
}
.mario-brand-title{
  position:relative;
  z-index:2;
  font-family:-apple-system, BlinkMacSystemFont, 'SF Pro Display', 'Inter', 'Segoe UI', Roboto, sans-serif;
  font-size:32px;
  font-weight:900;
  letter-spacing:7px;
  text-transform:uppercase;
  background:linear-gradient(135deg, #FFFFFF 0%, #FFDADA 40%, #E52521 100%);
  -webkit-background-clip:text;
  -webkit-text-fill-color:transparent;
  background-clip:text;
  filter:drop-shadow(0 2px 14px rgba(229,37,33,0.6));
  line-height:1;
  margin:0;
}'''

new_css = '''/* ── MODERN COMPACT 56DP ANDROID APP BAR ── */
.mario-header{
  position:sticky;
  top:0;
  z-index:100;
  display:flex;
  flex-direction:row;
  align-items:center;
  justify-content:space-between;
  height:56px;
  min-height:56px;
  max-height:56px;
  padding:0 16px;
  background:rgba(12,12,20,0.96);
  border-bottom:1px solid rgba(229,37,33,0.3);
  box-shadow:0 4px 20px rgba(0,0,0,0.65), 0 1px 12px rgba(229,37,33,0.2);
  overflow:hidden;
  backdrop-filter:blur(16px);
  -webkit-backdrop-filter:blur(16px);
}
.mario-ambient-glow{
  display:none;
}
.mario-header-brand{
  display:flex;
  flex-direction:row;
  align-items:center;
  gap:12px;
}
.mario-logo-wrap{
  position:relative;
  z-index:2;
  width:34px;
  height:34px;
  border-radius:50%;
  border:1.5px solid var(--ruby);
  box-shadow:0 0 14px var(--ruby-glow), 0 2px 8px rgba(0,0,0,0.5);
  overflow:hidden;
  margin:0;
  background:#fff;
  flex-shrink:0;
  transition:transform 0.25s cubic-bezier(0.16,1,0.3,1), box-shadow 0.25s ease;
}
.mario-logo-wrap:hover{
  transform:scale(1.08);
  box-shadow:0 0 20px rgba(229,37,33,0.7);
}
.mario-logo-wrap img{
  width:100%;
  height:100%;
  object-fit:cover;
  display:block;
}
.mario-brand-title{
  position:relative;
  z-index:2;
  font-family:-apple-system, BlinkMacSystemFont, 'SF Pro Display', 'Inter', 'Segoe UI', Roboto, sans-serif;
  font-size:16px;
  font-weight:900;
  letter-spacing:5px;
  text-transform:uppercase;
  background:linear-gradient(135deg, #FFFFFF 0%, #FFDADA 40%, #E52521 100%);
  -webkit-background-clip:text;
  -webkit-text-fill-color:transparent;
  background-clip:text;
  filter:drop-shadow(0 2px 8px rgba(229,37,33,0.5));
  line-height:1;
  margin:0;
}
.mario-header-badge{
  display:inline-flex;
  align-items:center;
  gap:6px;
  padding:4px 10px;
  border-radius:20px;
  font-size:10px;
  font-weight:700;
  letter-spacing:0.08em;
  background:rgba(46, 213, 115, 0.12);
  color:#2ed573;
  border:1px solid rgba(46, 213, 115, 0.35);
  flex-shrink:0;
}'''

assert old_css in content, "old_css not found"
content = content.replace(old_css, new_css, 1)

# 2. Update .tabs sticky position from top:0 to top:56px
content = content.replace('background:rgba(9,9,18,0.92);position:sticky;top:0;z-index:90;', 'background:rgba(9,9,18,0.95);position:sticky;top:56px;z-index:90;', 1)

# 3. Update header HTML
header_pattern = re.compile(r'<!-- RESTORED PREVIOUS BIG MARIO LOGO[^\n]*\n<header class="mario-header">[\s\S]*?</header>')
match = header_pattern.search(content)
assert match, "header pattern not found"

with open('logo.b64', 'r') as bf:
    b64_data = bf.read().strip()

new_header_html = f'''<!-- COMPACT MODERN ANDROID APP BAR (56DP COMPACT) -->
<header class="mario-header">
  <div class="mario-header-brand">
    <div class="mario-logo-wrap">
      <img src="logo.png" alt="MARIO" onerror="this.onerror=null;this.src='data:image/png;base64,{b64_data}'"/>
    </div>
    <h1 class="mario-brand-title">M A R I O</h1>
  </div>
  <div class="mario-header-badge">
    <span class="pulse-dot active"></span>DAEMON READY
  </div>
</header>'''

content = content[:match.start()] + new_header_html + content[match.end():]

# 4. Update tab button label: SECURITY CODE -> SECURITY CORE
content = content.replace('<span>SECURITY CODE</span>', '<span>SECURITY CORE</span>', 1)

# 5. Add Hardware-Accelerated Video Streaming card to tab-console (Panel 01)
target_console_card = '''    <!-- FLOATING WINDOW & OVERLAY ACCESS -->
    <div class="card" id="card-floating-overlay">'''

video_stream_card = '''    <!-- HARDWARE-ACCELERATED VIDEO STREAM (RFC 7233 & FASTSTART) -->
    <div class="card" id="card-video-stream">
      <div class="card-title">
        <div class="card-header-main">
          <div class="header-icon-wrap" style="color:var(--ruby-light);border-color:var(--ruby-border)">
            <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <polygon points="5 3 19 12 5 21 5 3"/>
            </svg>
          </div>
          <div>
            <div class="card-heading-text">Hardware Accelerated Video Stream</div>
          </div>
        </div>
        <span class="card-badge badge-green"><span class="pulse-dot active"></span>RFC 7233 ACTIVE</span>
      </div>

      <div style="position:relative;width:100%;aspect-ratio:16/9;background:#06060c;border-radius:10px;overflow:hidden;border:1px solid rgba(255,255,255,0.08);box-shadow:inset 0 0 25px rgba(0,0,0,0.8)">
        <video id="mario-native-video" playsinline controls preload="metadata" style="width:100%;height:100%;object-fit:contain;background:#000" poster="logo.png">
          <source src="stream.mp4" type="video/mp4">
          Your browser does not support HTML5 video streaming.
        </video>
      </div>

      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:10px;font-size:11px;color:var(--text-secondary)">
        <span>Codec: H.264 / AVC1 (Faststart Byte 32)</span>
        <span style="color:var(--success);font-weight:600">● 1080p @ 60 FPS</span>
      </div>
    </div>

    <!-- FLOATING WINDOW & OVERLAY ACCESS -->
    <div class="card" id="card-floating-overlay">'''

assert target_console_card in content, "target_console_card not found"
content = content.replace(target_console_card, video_stream_card, 1)

with open('index.html', 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated index.html successfully!")

