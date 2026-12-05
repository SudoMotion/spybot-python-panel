import re
import os

with open('/Users/spider/SPYBOT/index.html', 'r', encoding='utf-8') as f:
    orig = f.read()

# =========================================================================
# 1. CSS INJECTION
# =========================================================================
css_anchor = '.android-phone-frame {'
assert css_anchor in orig, "css_anchor not found"

new_css = """
/* Responsive Viewport Sizing (Section 6.C) */
.android-phone-frame.size-compact {
  max-width: 360px !important;
  min-height: 680px !important;
}
.android-phone-frame.size-standard {
  max-width: 390px !important;
  min-height: 750px !important;
}
.android-phone-frame.size-large {
  max-width: 412px !important;
  min-height: 820px !important;
}

/* Simulator Top Controls Container */
.preview-controls-container {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.07);
  border-radius: 14px;
  padding: 12px;
}
.preview-nav-group {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.preview-group-label {
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.8px;
  color: var(--dim);
  text-transform: uppercase;
  min-width: 110px;
  flex-shrink: 0;
}

/* Main Native App Sim Inside Phone Frame (Section 6.A & 6.E) */
.android-app-sim {
  flex: 1;
  background: #090a10;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  height: 100%;
}
.app-sim-toolbar {
  height: 50px;
  background: #0f111a;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 14px;
  flex-shrink: 0;
}
.app-sim-title-wrap {
  display: flex;
  align-items: center;
  gap: 9px;
}
.app-sim-logo {
  width: 24px;
  height: 24px;
  border-radius: 5px;
  object-fit: contain;
}
.app-sim-title {
  font-size: 13.5px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 1px;
}
.app-sim-tabs {
  height: 40px;
  background: #0c0d15;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  flex-shrink: 0;
}
.app-sim-tab {
  flex: 1;
  background: none;
  border: none;
  border-bottom: 2.5px solid transparent;
  color: var(--dim);
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.6px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
  padding: 0 4px;
}
.app-sim-tab.active {
  color: #fff;
  border-bottom-color: var(--ruby-light);
  background: rgba(229, 37, 33, 0.08);
}
.app-sim-scroll-body {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 11px;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.15) transparent;
}
.app-sim-panel {
  display: none;
  flex-direction: column;
  gap: 11px;
}
.app-sim-panel.active {
  display: flex;
}
.app-sim-card {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.07);
  border-radius: 12px;
  padding: 12px;
}
.app-sim-card-header {
  font-size: 11.5px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 0.6px;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* Video Component Widget (Section 6.A & 6.D) */
.sim-video-card {
  background: #030306;
  border: 1px solid rgba(229, 37, 33, 0.35);
  border-radius: 12px;
  overflow: hidden;
  position: relative;
  box-shadow: 0 4px 18px rgba(0, 0, 0, 0.6);
}
.sim-video-viewport {
  aspect-ratio: 16/9;
  background: radial-gradient(circle at center, #171926 0%, #06060a 100%);
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.sim-video-canvas {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: repeating-linear-gradient(0deg, rgba(255,255,255,0.015) 0px, rgba(255,255,255,0.015) 1px, transparent 1px, transparent 4px);
  pointer-events: none;
}
.sim-video-scanline {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(229, 37, 33, 0.8), transparent);
  box-shadow: 0 0 10px var(--ruby-glow);
  animation: simScanlineAnim 2.5s linear infinite;
  display: none;
}
.sim-video-scanline.active {
  display: block;
}
@keyframes simScanlineAnim {
  0% { top: 0%; opacity: 0; }
  10% { opacity: 1; }
  90% { opacity: 1; }
  100% { top: 100%; opacity: 0; }
}
.sim-video-badge {
  position: absolute;
  top: 8px; left: 8px;
  background: rgba(0, 0, 0, 0.75);
  border: 1px solid rgba(255, 255, 255, 0.15);
  padding: 2px 7px;
  border-radius: 4px;
  font-size: 8.5px;
  font-weight: 700;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 5px;
  z-index: 2;
}
.sim-video-meta {
  position: absolute;
  bottom: 8px; left: 8px; right: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 9px;
  color: #94a3b8;
  z-index: 2;
  text-shadow: 0 1px 3px rgba(0,0,0,0.9);
}
.sim-video-controls {
  padding: 8px 12px;
  background: #090a12;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.sim-video-scrubber {
  height: 4px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  flex: 1;
  margin: 0 10px;
  position: relative;
  cursor: pointer;
  overflow: hidden;
}
.sim-video-progress {
  height: 100%;
  width: 25%;
  background: var(--ruby-light);
  box-shadow: 0 0 6px var(--ruby-glow);
  transition: width 0.2s linear;
}

/* System Soft Keys / Navigation Bar */
.android-phone-nav-bar {
  height: 36px;
  background: #000;
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 0 35px;
  flex-shrink: 0;
  z-index: 10;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}
.android-nav-btn {
  color: rgba(255, 255, 255, 0.45);
  font-size: 13.5px;
  cursor: pointer;
  padding: 5px 14px;
  transition: color 0.15s ease, transform 0.15s ease;
  user-select: none;
}
.android-nav-btn:hover {
  color: #fff;
}
.android-nav-btn:active {
  transform: scale(0.85);
  color: var(--ruby-light);
}

/* Monospace Terminal Logs */
.sim-terminal-box {
  background: #020305;
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 8px;
  padding: 8px 10px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 9.5px;
  line-height: 1.5;
  color: #94a3b8;
  height: 120px;
  overflow-y: auto;
  scrollbar-width: thin;
}
.sim-term-line {
  margin-bottom: 2px;
  word-break: break-all;
}
.sim-term-success { color: #34d399; }
.sim-term-info { color: #38bdf8; }
.sim-term-warn { color: #fbbf24; }
.sim-term-alert { color: var(--ruby-light); }

.app-sim-toast {
  position: absolute;
  bottom: 48px;
  left: 16px;
  right: 16px;
  background: rgba(14, 15, 24, 0.95);
  border: 1px solid rgba(229, 37, 33, 0.5);
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 10.5px;
  font-weight: 700;
  color: #fff;
  text-align: center;
  box-shadow: 0 4px 16px rgba(0,0,0,0.8);
  z-index: 50;
  display: none;
  animation: flFadeIn 0.2s ease;
}
"""

html = orig.replace(css_anchor, new_css + "\n" + css_anchor, 1)

# =========================================================================
# 2. EXTRACT EXISTING HOMESCREEN SIMULATION (PRESERVING EXACT TESTED IDs)
# =========================================================================
canvas_start = '<div class="android-homescreen-sim" id="prev-homescreen-canvas">'
canvas_end = '<!-- PREVIEW TOAST -->\n              <div id="prev-overlay-toast"'
# Let's find end of canvas: right after prev-overlay-toast closing tag
p_start = html.find(canvas_start)
assert p_start != -1, "canvas_start not found"
p_toast = html.find('id="prev-overlay-toast"', p_start)
assert p_toast != -1, "prev-overlay-toast not found"
p_canvas_end = html.find('</div>\n            </div>\n          </div>\n        </div>', p_toast)
if p_canvas_end == -1:
    p_canvas_end = html.find('</div>\n          </div>\n        </div>', p_toast)

# Let's inspect the exact lines around canvas end
print("p_start:", p_start, "p_toast:", p_toast, "p_canvas_end:", p_canvas_end)
