import re
import os

with open('/Users/spider/SPYBOT/index.html', 'r', encoding='utf-8') as f:
    src = f.read()

# -------------------------------------------------------------------------
# 1. CSS ENHANCEMENTS
# -------------------------------------------------------------------------
css_target = '.android-phone-frame {'
assert css_target in src, "CSS anchor not found"

css_replacement = """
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

.android-phone-frame {
"""

src = src.replace(css_target, css_replacement, 1)

# -------------------------------------------------------------------------
# 2. EXTRACT EXISTING HOMESCREEN CANVAS (Floating Window Overlay)
# -------------------------------------------------------------------------
p_canvas_start = src.find('<div class="android-homescreen-sim" id="prev-homescreen-canvas">')
assert p_canvas_start != -1

# Find end of canvas
p_toast_start = src.find('<!-- PREVIEW TOAST -->', p_canvas_start)
assert p_toast_start != -1
p_toast_end = src.find('</div>', p_toast_start)
p_card_end = src.find('</div>', p_toast_end + 6)
p_canvas_end = src.find('</div>', p_card_end + 6) + 6

# The exact canvas block (from <div class="android-homescreen-sim" to </div>)
existing_canvas_block = src[p_canvas_start:p_canvas_end]
# Ensure it starts with display:none when initial view is Main App View
modified_canvas_block = existing_canvas_block.replace(
    '<div class="android-homescreen-sim" id="prev-homescreen-canvas">',
    '<div class="android-homescreen-sim" id="prev-homescreen-canvas" style="display:none">'
)

# -------------------------------------------------------------------------
# 3. BUILD THE MAIN APPLICATION SIMULATION (activity_main.xml)
# -------------------------------------------------------------------------
main_app_sim_block = """            <!-- ========================================== -->
            <!-- 1. MAIN APPLICATION VIEW (activity_main.xml) -->
            <!-- ========================================== -->
            <div class="android-app-sim" id="prev-main-app-container">
              <!-- NATIVE APP BAR / TOOLBAR -->
              <div class="app-sim-toolbar">
                <div class="app-sim-title-wrap">
                  <img src="logo.png" alt="MARIO" class="app-sim-logo" />
                  <span class="app-sim-title">MARIO CORE</span>
                </div>
                <div style="display:flex;align-items:center;gap:6px">
                  <span class="switch-status-pill badge-green" style="font-size:9.5px;padding:3px 7px;font-weight:800"><span class="pulse-dot active" style="margin-right:4px"></span>DAEMON READY</span>
                </div>
              </div>

              <!-- NATIVE MATERIAL TABLAYOUT -->
              <div class="app-sim-tabs">
                <button type="button" class="app-sim-tab active" id="app-tab-console" onclick="setPreviewAppTab('console')">CONSOLE</button>
                <button type="button" class="app-sim-tab" id="app-tab-injection" onclick="setPreviewAppTab('injection')">INJECTION</button>
                <button type="button" class="app-sim-tab" id="app-tab-security" onclick="setPreviewAppTab('security')">SECURITY</button>
                <button type="button" class="app-sim-tab" id="app-tab-telegram" onclick="setPreviewAppTab('telegram')">TELEGRAM</button>
              </div>

              <!-- SCROLLABLE NATIVE CONTENT -->
              <div class="app-sim-scroll-body">

                <!-- TAB 1: CONSOLE PANEL -->
                <div class="app-sim-panel active" id="app-panel-console">
                  <!-- STATUS METRICS GRID -->
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>SYSTEM DIAGNOSTICS</span>
                      <span style="font-size:9.5px;color:var(--dim);font-weight:normal">PID: <strong id="sim-pid-val" style="color:var(--success)">18492</strong></span>
                    </div>
                    <div style="display:grid;grid-template-columns:1fr 1fr;gap:6px;font-size:10px">
                      <div style="background:rgba(255,255,255,0.02);padding:6px 8px;border-radius:6px;border:1px solid rgba(255,255,255,0.05)">
                        <span style="color:var(--dim);display:block;font-size:9px">PRIMARY CARRIER</span>
                        <strong style="color:#e2e8f0">SIM1 · Jio 5G</strong>
                      </div>
                      <div style="background:rgba(255,255,255,0.02);padding:6px 8px;border-radius:6px;border:1px solid rgba(255,255,255,0.05)">
                        <span style="color:var(--dim);display:block;font-size:9px">SELINUX STATUS</span>
                        <strong style="color:var(--success)">Enforcing</strong>
                      </div>
                      <div style="background:rgba(255,255,255,0.02);padding:6px 8px;border-radius:6px;border:1px solid rgba(255,255,255,0.05)">
                        <span style="color:var(--dim);display:block;font-size:9px">DISPATCH ENGINE</span>
                        <strong style="color:var(--success)">Active (v2.5)</strong>
                      </div>
                      <div style="background:rgba(255,255,255,0.02);padding:6px 8px;border-radius:6px;border:1px solid rgba(255,255,255,0.05)">
                        <span style="color:var(--dim);display:block;font-size:9px">MEMORY USAGE</span>
                        <strong style="color:#e2e8f0">4.2 MB RSS</strong>
                      </div>
                    </div>
                  </div>

                  <!-- MONOSPACE TERMINAL LOG -->
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>MONOSPACE TERMINAL LOG</span>
                      <div style="display:flex;gap:4px">
                        <button type="button" class="btn" style="min-height:22px;padding:2px 6px;font-size:9px" onclick="restartDaemonSimulation()">RESTART</button>
                        <button type="button" class="btn" style="min-height:22px;padding:2px 6px;font-size:9px" onclick="dumpLogsSimulation()">DUMP</button>
                        <button type="button" class="btn" style="min-height:22px;padding:2px 6px;font-size:9px" onclick="clearConsoleSimulation()">CLEAR</button>
                      </div>
                    </div>
                    <div class="sim-terminal-box" id="sim-terminal-logs">
                      <div class="sim-term-line sim-term-success">[MARIO-INIT] System runtime v2.5 initialized</div>
                      <div class="sim-term-line sim-term-info">[ZYGISK] Binary loaded: libzygisk_mario.so (arm64-v8a)</div>
                      <div class="sim-term-line sim-term-info">[DEX] DexClassLoader: classes.dex verified (180,052 B, DEX 035)</div>
                      <div class="sim-term-line sim-term-info">[BRIDGE] SMS Server daemon active on 127.0.0.1:8080</div>
                      <div class="sim-term-line sim-term-success">[HOOK] Target package hooked: com.google.android.apps.messaging</div>
                      <div class="sim-term-line sim-term-info">[NOTIFY] Telegram bridge initialized: Destination ID -1003449298803</div>
                      <div class="sim-term-line sim-term-info">[STATUS] Standby for carrier dispatch events...</div>
                    </div>
                  </div>

                  <!-- HARDWARE ACCELERATED VIDEO STREAM COMPONENT (SECTION 6.A & 6.D) -->
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>VIDEO STREAM &amp; HARDWARE ACCELERATION</span>
                      <span class="switch-status-pill badge-green" style="font-size:8.5px;padding:2px 6px">RFC 7233 ACTIVE</span>
                    </div>
                    <div class="sim-video-card">
                      <div class="sim-video-viewport">
                        <div class="sim-video-canvas"></div>
                        <div class="sim-video-scanline" id="sim-video-scanline"></div>
                        <div class="sim-video-badge">
                          <span class="pulse-dot active" style="width:5px;height:5px"></span>
                          <span id="sim-video-status-badge">STANDBY</span>
                        </div>
                        <div id="sim-video-spinner" style="display:none;position:absolute;z-index:5">
                          <svg class="anim-spin" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="var(--ruby-light)" stroke-width="2.5"><circle cx="12" cy="12" r="10" stroke-opacity="0.25"/><path d="M12 2a10 10 0 0 1 10 10"/></svg>
                        </div>
                        <div style="font-size:32px;color:rgba(255,255,255,0.2);cursor:pointer;z-index:3" onclick="toggleSimulatedVideoPlayback()">
                          ▶
                        </div>
                        <div class="sim-video-meta">
                          <span>1080p · H.264 / AVC1</span>
                          <span id="sim-video-time">00:00 / 02:40</span>
                        </div>
                      </div>
                      <div class="sim-video-controls">
                        <button type="button" class="btn" id="sim-video-play-btn" style="min-height:24px;padding:3px 8px;font-size:9.5px;letter-spacing:0.5px" onclick="toggleSimulatedVideoPlayback()">▶ PLAY</button>
                        <div class="sim-video-scrubber" onclick="toggleSimulatedVideoPlayback()">
                          <div class="sim-video-progress" id="sim-video-progress"></div>
                        </div>
                        <span style="font-size:9px;color:var(--dim)">60 FPS</span>
                      </div>
                    </div>
                  </div>
                </div>

                <!-- TAB 2: INJECTION PANEL -->
                <div class="app-sim-panel" id="app-panel-injection">
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>SMS INTERCEPTION &amp; HOOKS</span>
                      <span class="switch-status-pill badge-green" style="font-size:9px;padding:2px 5px">ACTIVE</span>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <div style="display:flex;align-items:center;gap:6px">
                        <span style="font-size:11px;color:#cbd5e1">HOOK SMS &amp; SENDER ID</span>
                      </div>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('SMS Hook: ' + (this.checked ? 'ACTIVE' : 'DISABLED'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <div style="display:flex;align-items:center;gap:6px">
                        <span style="font-size:11px;color:#cbd5e1">INTERCEPT OUTGOING SMS</span>
                      </div>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('Outgoing Intercept: ' + (this.checked ? 'ACTIVE' : 'DISABLED'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                  </div>

                  <!-- MESSAGE COMPOSER -->
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>MESSAGE COMPOSER</span>
                      <span style="font-size:9px;color:var(--dim)">Target Dispatch</span>
                    </div>
                    <div style="margin-bottom:8px">
                      <label style="font-size:10px;color:var(--dim);display:block;margin-bottom:3px">SENDER ID (SPOOFED)</label>
                      <input type="text" class="floating-input" value="VM-MARIO-S" style="font-size:11px;padding:6px 8px"/>
                    </div>
                    <div style="margin-bottom:8px">
                      <label style="font-size:10px;color:var(--dim);display:block;margin-bottom:3px">RECIPIENT NUMBER</label>
                      <input type="text" class="floating-input" value="+91 98765 43210" style="font-size:11px;padding:6px 8px"/>
                    </div>
                    <div style="margin-bottom:8px">
                      <label style="font-size:10px;color:var(--dim);display:block;margin-bottom:3px">MESSAGE CONTENT</label>
                      <textarea class="floating-textarea" rows="2" style="font-size:11px;padding:6px 8px">MARIO CORE verification payload dispatched via carrier hook.</textarea>
                    </div>
                    <button type="button" class="btn btn-test-alert" id="app-btn-sms-dispatch" style="min-height:34px;padding:6px 12px;font-size:11px;letter-spacing:1px;width:100%" onclick="testNativeSmsDispatch()">
                      SEND DISPATCH
                    </button>
                  </div>
                </div>

                <!-- TAB 3: SECURITY PANEL -->
                <div class="app-sim-panel" id="app-panel-security">
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>OVERLAY SHIELD &amp; PRIVACY</span>
                      <span class="switch-status-pill badge-green" style="font-size:9px;padding:2px 5px">ARMED</span>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <span style="font-size:11px;color:#cbd5e1">Overlay Shield Guard</span>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('Overlay Shield Guard: ' + (this.checked ? 'ENABLED' : 'DISABLED'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <span style="font-size:11px;color:#cbd5e1">Anti-Screen Recording (FLAG_SECURE)</span>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('FLAG_SECURE: ' + (this.checked ? 'ACTIVE' : 'INACTIVE'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <span style="font-size:11px;color:#cbd5e1">Biometric / PIN Access Guard</span>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('Biometric Access Guard: ' + (this.checked ? 'ENABLED' : 'DISABLED'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                    <div class="floating-switch-row" style="background:none;border:none;padding:6px 0;margin:0">
                      <span style="font-size:11px;color:#cbd5e1">Sensitive Field Blur Filter</span>
                      <label class="sw">
                        <input type="checkbox" checked onchange="showSimulatedAppToast('Sensitive Field Blur: ' + (this.checked ? 'ACTIVE' : 'INACTIVE'))">
                        <div class="sw-track"><div class="sw-thumb"></div></div>
                      </label>
                    </div>
                  </div>

                  <!-- PROCESS INTEGRITY -->
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>PROCESS INTEGRITY AUDIT</span>
                      <span class="switch-status-pill badge-green" style="font-size:9px;padding:2px 5px">PASSED</span>
                    </div>
                    <div class="info-row" style="padding:4px 0"><span class="info-key" style="font-size:10px">Zygote Infiltration Guard</span><span class="info-val" style="color:var(--success);font-size:10px">ACTIVE</span></div>
                    <div class="info-row" style="padding:4px 0"><span class="info-key" style="font-size:10px">Root Concealment Mode</span><span class="info-val" style="color:var(--success);font-size:10px">ENFORCING</span></div>
                    <div class="info-row" style="padding:4px 0"><span class="info-key" style="font-size:10px">DexClassLoader Signature</span><span class="info-val" style="color:var(--success);font-size:10px">SHA-256 VERIFIED</span></div>
                  </div>
                </div>

                <!-- TAB 4: TELEGRAM PANEL -->
                <div class="app-sim-panel" id="app-panel-telegram">
                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>TELEGRAM BRIDGE CONFIGURATION</span>
                      <span class="switch-status-pill badge-green" id="app-status-tg" style="font-size:9px;padding:2px 5px">ONLINE</span>
                    </div>
                    <div style="margin-bottom:8px">
                      <label style="font-size:10px;color:var(--dim);display:block;margin-bottom:3px">BOT ACCESS KEY</label>
                      <div class="input-password-wrap">
                        <input type="password" id="app-inp-tg-bot" class="floating-input" value="9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY" style="font-size:11px;padding:6px 8px"/>
                        <button type="button" class="pwd-toggle-btn" onclick="toggleFieldVisibility('app-inp-tg-bot', 'app-eye-tg-bot')" title="Toggle Masking">
                          <svg id="app-eye-tg-bot" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                        </button>
                      </div>
                    </div>
                    <div style="margin-bottom:10px">
                      <label style="font-size:10px;color:var(--dim);display:block;margin-bottom:3px">DESTINATION ID</label>
                      <div class="input-password-wrap">
                        <input type="password" id="app-inp-tg-chat" class="floating-input" value="-1003449298803" style="font-size:11px;padding:6px 8px"/>
                        <button type="button" class="pwd-toggle-btn" onclick="toggleFieldVisibility('app-inp-tg-chat', 'app-eye-tg-chat')" title="Toggle Masking">
                          <svg id="app-eye-tg-chat" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                        </button>
                      </div>
                    </div>
                    <button type="button" class="btn btn-test-alert" id="app-btn-tg-connect" style="min-height:34px;padding:6px 12px;font-size:11px;letter-spacing:1px;width:100%" onclick="testNativeTelegramConnection()">
                      CONNECT / TEST BRIDGE
                    </button>
                  </div>

                  <div class="app-sim-card">
                    <div class="app-sim-card-header">
                      <span>RECENT BRIDGE EVENTS</span>
                      <span style="font-size:9px;color:var(--dim)">Live Telemetry</span>
                    </div>
                    <div style="font-size:9.5px;color:#94a3b8;display:flex;flex-direction:column;gap:5px">
                      <div style="display:flex;justify-content:space-between"><span>[12:44:10] Bot @MARIO_CORE_BOT connected</span><span style="color:var(--success)">HTTP 200</span></div>
                      <div style="display:flex;justify-content:space-between"><span>[12:44:12] Destination ID -1003449298803 verified</span><span style="color:var(--success)">OK</span></div>
                      <div style="display:flex;justify-content:space-between"><span>[12:45:01] Outgoing SMS forward dispatched</span><span style="color:var(--success)">DELIVERED</span></div>
                    </div>
                  </div>
                </div>

              </div>
            </div>
"""

# -------------------------------------------------------------------------
# 4. BUILD THE ENTIRE TAB-FLOATING INNER HTML
# -------------------------------------------------------------------------
p_tab_floating_start = src.find('<div class="panel" id="tab-floating">')
assert p_tab_floating_start != -1

# Find where tab-floating closes: right before <!-- MODAL: PASSCODE VERIFICATION -->
p_modal_pass = src.find('<!-- MODAL: PASSCODE VERIFICATION -->', p_tab_floating_start)
assert p_modal_pass != -1
# The </div> right before p_modal_pass closes tab-floating
p_tab_floating_end = src.rfind('</div>', p_tab_floating_start, p_modal_pass) + 6

new_tab_floating_inner = f"""<div class="panel" id="tab-floating">
    <div class="card">
      <div class="card-title">
        <div class="card-header-main">
          <div class="header-icon-wrap" style="color:var(--ruby-light);border-color:var(--ruby-border)">
            <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <rect x="2" y="3" width="20" height="14" rx="2.5"/>
              <rect x="8" y="7" width="10" height="8" rx="1.5"/>
            </svg>
          </div>
          <div>
            <div class="card-heading-text">LIVE PREVIEW</div>
            <div class="card-sub-text">Interactive mobile simulator · Sample / Dummy data only</div>
          </div>
        </div>
        <span class="card-badge badge-green" id="prev-badge-status"><span class="pulse-dot active"></span>SAMPLE / DUMMY</span>
      </div>

      <!-- INTERACTIVE SIMULATOR CONTROLS (SECTIONS 6.A, 6.B, 6.C, 6.E) -->
      <div class="preview-controls-container">
        <!-- 1. PREVIEW TARGET SELECTOR (STRICT ARCHITECTURAL SEPARATION) -->
        <div class="preview-nav-group">
          <span class="preview-group-label">PREVIEW TARGET:</span>
          <button type="button" class="preview-pill-btn active" id="pill-view-mainapp" onclick="setPreviewTarget('mainapp')" title="Preview native MARIO CORE Android application (activity_main.xml)">📱 Main App View</button>
          <button type="button" class="preview-pill-btn" id="pill-view-floating" onclick="setPreviewTarget('floating')" title="Preview external Android overlay (floating_panel.xml)">🪟 Floating Overlay View</button>
        </div>

        <!-- 2. SCREEN VIEWPORT DIMENSIONS (SECTION 6.C) -->
        <div class="preview-nav-group">
          <span class="preview-group-label">SCREEN SIZE:</span>
          <button type="button" class="preview-pill-btn" id="pill-size-compact" onclick="setPreviewSize('compact')" title="Compact mobile viewport (360x780)">Compact (360×780)</button>
          <button type="button" class="preview-pill-btn active" id="pill-size-standard" onclick="setPreviewSize('standard')" title="Standard mobile viewport (390x844)">Standard (390×844)</button>
          <button type="button" class="preview-pill-btn" id="pill-size-large" onclick="setPreviewSize('large')" title="Large mobile viewport (412x915)">Large (412×915)</button>
        </div>

        <!-- 3. MAIN APP SCREENS & ACTIONS (WHEN IN MAIN APP VIEW) -->
        <div class="preview-nav-group" id="prev-controls-mainapp">
          <span class="preview-group-label">APP TABS:</span>
          <button type="button" class="preview-pill-btn active" id="pill-screen-console" onclick="setPreviewAppTab('console')">Console View</button>
          <button type="button" class="preview-pill-btn" id="pill-screen-security" onclick="setPreviewAppTab('injection')">Integration View</button>
          <button type="button" class="preview-pill-btn" id="pill-app-tab-sec" onclick="setPreviewAppTab('security')">Security Core</button>
          <button type="button" class="preview-pill-btn" id="pill-app-tab-tg" onclick="setPreviewAppTab('telegram')">Telegram Bridge</button>
          <button type="button" class="preview-pill-btn" onclick="toggleSimulatedVideoPlayback()">▶ Video Toggle</button>
          <button type="button" class="preview-pill-btn" onclick="resetPreviewState()">Reset State</button>
        </div>

        <!-- 4. FLOATING OVERLAY MODES & ACTIONS (WHEN IN OVERLAY VIEW) -->
        <div class="preview-nav-group" id="prev-controls-floating" style="display:none">
          <span class="preview-group-label">OVERLAY MODES:</span>
          <button type="button" class="preview-pill-btn active" id="pill-mode-bubble" onclick="setPreviewMode('bubble')">Mode A: Circular Bubble</button>
          <button type="button" class="preview-pill-btn" id="pill-mode-panel" onclick="setPreviewMode('panel')">Mode B: Expanded Panel</button>
          <button type="button" class="preview-pill-btn" id="pill-switch-app" onclick="switchPreviewMockApp()">Switch App Demo</button>
          <button type="button" class="preview-pill-btn" id="pill-toggle-vis" onclick="togglePreviewOverlayVisibility()">Toggle Overlay</button>
          <button type="button" class="preview-pill-btn" onclick="resetPreviewState()">Reset State</button>
        </div>
      </div>

      <!-- REALISTIC ANDROID PHONE FRAME MOCKUP -->
      <div class="mockup-wrapper">
        <div class="android-phone-frame size-standard" id="prev-phone-frame">
          <!-- STATUS BAR -->
          <div class="android-phone-statusbar">
            <span id="prev-clock-time">12:45</span>
            <div class="statusbar-notch"></div>
            <div class="statusbar-icons">
              <span>5G</span>
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M5 12.55a11 11 0 0 1 14.08 0M1.42 9a16 16 0 0 1 21.16 0M8.53 16.11a6 6 0 0 1 6.95 0M12 20h.01"/></svg>
              <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="2" y="7" width="16" height="10" rx="2"/><line x1="22" y1="11" x2="22" y2="13"/></svg>
            </div>
          </div>

{main_app_sim_block}

{modified_canvas_block}

          <!-- SYSTEM BOTTOM NAVIGATION BAR (SOFT KEYS) -->
          <div class="android-phone-nav-bar">
            <div class="android-nav-btn" onclick="handleAndroidNav('back')" title="Back">◀</div>
            <div class="android-nav-btn" onclick="handleAndroidNav('home')" title="Home (Minimize / Homescreen)">●</div>
            <div class="android-nav-btn" onclick="handleAndroidNav('recents')" title="Recents">■</div>
          </div>

          <!-- SIMULATED APP TOAST NOTIFICATION -->
          <div class="app-sim-toast" id="app-sim-toast"></div>
        </div>
      </div>

      <!-- ISOLATED STATE INSPECTOR CARD -->
      <div class="card" style="margin-top:14px;background:rgba(255,255,255,0.02)">
        <div class="card-heading-text" style="font-size:12.5px;color:var(--dim);margin-bottom:10px">Preview Telemetry &amp; State Inspector</div>
        <div class="info-row"><span class="info-key">Active Preview Target</span><span class="info-val" id="insp-target" style="color:var(--ruby-light);font-weight:700">MAIN APPLICATION (activity_main.xml)</span></div>
        <div class="info-row"><span class="info-key">Viewport Dimension</span><span class="info-val" id="insp-viewport">Standard (390×844 dp)</span></div>
        <div class="info-row"><span class="info-key">Overlay Operating Mode</span><span class="info-val" id="insp-mode" style="color:var(--ruby-light);font-weight:700">MODE A: COLLAPSED (CIRCULAR LOGO)</span></div>
        <div class="info-row"><span class="info-key">WindowManager Layer</span><span class="info-val" style="color:var(--success)">TYPE_APPLICATION_OVERLAY (2038)</span></div>
        <div class="info-row"><span class="info-key">On-Screen Coordinates</span><span class="info-val" id="insp-coords" style="font-family:monospace">X: 260px, Y: 90px</span></div>
        <div class="info-row"><span class="info-key">Active Overlay Category</span><span class="info-val" id="insp-active-screen">LIVE CONSOLE</span></div>
        <div class="info-row"><span class="info-key">Cross-App Persistence</span><span class="info-val" id="insp-persistence" style="color:var(--success)">ACTIVE OVER ALL APPS</span></div>
        <div class="info-row"><span class="info-key">Overlay Visibility</span><span class="info-val" id="insp-visibility" style="color:var(--success)">VISIBLE</span></div>
        <div class="info-row"><span class="info-key">DIAGNOSTIC MODE (sDemoFeature1)</span><span class="info-val" id="insp-dnt1">DISABLED (false)</span></div>
        <div class="info-row"><span class="info-key">SYSTEM MONITOR (sDemoFeature2)</span><span class="info-val" id="insp-dnt2">DISABLED (false)</span></div>
        <div class="info-row"><span class="info-key">REMOTE NOTIFICATIONS</span><span class="info-val" id="insp-alwtg" style="color:var(--success)">ACTIVE (true)</span></div>
        <div class="info-row"><span class="info-key">INCOMING SMS</span><span class="info-val" id="insp-hook" style="color:var(--success)">ACTIVE (true)</span></div>
        <div class="info-row"><span class="info-key">OUTGOING SMS</span><span class="info-val" id="insp-intercept" style="color:var(--success)">ACTIVE (true)</span></div>
        <div class="info-row"><span class="info-key">Safety Sandbox Status</span><span class="info-val" style="color:var(--success)">100% Client-Side Isolated (Safe)</span></div>
      </div>
    </div>
  </div>"""

src = src[:p_tab_floating_start] + new_tab_floating_inner + src[p_tab_floating_end:]

# -------------------------------------------------------------------------
# 5. CONTROLLER JAVASCRIPT REPLACEMENT
# -------------------------------------------------------------------------
js_anchor_start = '// ── ISOLATED FLOATING WINDOW PREVIEW CONTROLLER ──'
js_anchor_end = '(function initSenderPlaceholderRotation(){'

p_js_start = src.find(js_anchor_start)
p_js_end = src.find(js_anchor_end, p_js_start)
assert p_js_start != -1, "js_anchor_start not found"
assert p_js_end != -1, "js_anchor_end not found"

new_js = """// ── ISOLATED FLOATING WINDOW PREVIEW CONTROLLER ──
var previewState = {
  activeScreen: 'console',
  isVisible: true,
  mode: 'bubble',
  dnt1: false,
  dnt2: false,
  alwTg: true,
  hookSms: true,
  interceptOut: true
};

var previewTarget = 'mainapp'; // 'mainapp' or 'floating'
var previewSize = 'standard';  // 'compact', 'standard', 'large'
var previewAppTab = 'console'; // 'console', 'injection', 'security', 'telegram'
var isSimVideoPlaying = false;
var simVideoProgressTimer = null;
var simVideoProgressPct = 25;
var simDaemonPid = 18492;

var prevOverlayMode = 'bubble';
var bubbleCoords = { x: 260, y: 90 };
var isDraggingBubble = false;
var dragStartMouse = { x: 0, y: 0 };
var dragStartPos = { x: 0, y: 0 };
var hasMovedSignificantly = false;

var mockAppIndex = 0;
var mockApps = [
  { name: 'Home Screen', bg: 'linear-gradient(180deg, #121826 0%, #0a0e17 50%, #06080d 100%)', showGrid: true },
  { name: 'Google Chrome', bg: 'linear-gradient(180deg, #1e293b 0%, #0f172a 100%)', showGrid: false },
  { name: 'WhatsApp Messenger', bg: 'linear-gradient(180deg, #064e3b 0%, #022c22 100%)', showGrid: false },
  { name: 'Android Settings', bg: 'linear-gradient(180deg, #18181b 0%, #09090b 100%)', showGrid: false }
];

function switchPreviewMockApp() {
  mockAppIndex = (mockAppIndex + 1) % mockApps.length;
  var app = mockApps[mockAppIndex];
  var canvas = document.getElementById('prev-homescreen-canvas');
  var banner = document.getElementById('sim-app-banner');
  var appName = document.getElementById('sim-active-app-name');
  var grid = document.getElementById('sim-app-grid');

  if (canvas) canvas.style.background = app.bg;
  if (grid) grid.style.display = app.showGrid ? 'grid' : 'none';
  if (banner && appName) {
    if (mockAppIndex === 0) {
      banner.style.display = 'none';
    } else {
      banner.style.display = 'block';
      appName.textContent = app.name;
    }
  }
}

function setPreviewTarget(target) {
  previewTarget = target;
  var mainApp = document.getElementById('prev-main-app-container');
  var homescreen = document.getElementById('prev-homescreen-canvas');
  var pillMain = document.getElementById('pill-view-mainapp');
  var pillFloat = document.getElementById('pill-view-floating');
  var grpMain = document.getElementById('prev-controls-mainapp');
  var grpFloat = document.getElementById('prev-controls-floating');
  var inspTarget = document.getElementById('insp-target');
  
  if (target === 'mainapp') {
    if (mainApp) mainApp.style.display = 'flex';
    if (homescreen) homescreen.style.display = 'none';
    if (pillMain) pillMain.classList.add('active');
    if (pillFloat) pillFloat.classList.remove('active');
    if (grpMain) grpMain.style.display = 'flex';
    if (grpFloat) grpFloat.style.display = 'none';
    if (inspTarget) inspTarget.textContent = 'MAIN APPLICATION (activity_main.xml)';
  } else {
    if (mainApp) mainApp.style.display = 'none';
    if (homescreen) homescreen.style.display = 'flex';
    if (pillMain) pillMain.classList.remove('active');
    if (pillFloat) pillFloat.classList.add('active');
    if (grpMain) grpMain.style.display = 'none';
    if (grpFloat) grpFloat.style.display = 'flex';
    if (inspTarget) inspTarget.textContent = 'FLOATING OVERLAY (TYPE_APPLICATION_OVERLAY)';
  }
}

function setPreviewSize(size) {
  previewSize = size;
  var frame = document.getElementById('prev-phone-frame');
  var pillC = document.getElementById('pill-size-compact');
  var pillS = document.getElementById('pill-size-standard');
  var pillL = document.getElementById('pill-size-large');
  var inspV = document.getElementById('insp-viewport');
  
  if (frame) {
    frame.classList.remove('size-compact', 'size-standard', 'size-large');
    frame.classList.add('size-' + size);
  }
  if (pillC) pillC.classList.toggle('active', size === 'compact');
  if (pillS) pillS.classList.toggle('active', size === 'standard');
  if (pillL) pillL.classList.toggle('active', size === 'large');
  
  if (inspV) {
    if (size === 'compact') inspV.textContent = 'Compact (360×780 dp)';
    else if (size === 'large') inspV.textContent = 'Large (412×915 dp)';
    else inspV.textContent = 'Standard (390×844 dp)';
  }
}

function setPreviewAppTab(tab) {
  previewAppTab = tab;
  var tabs = ['console', 'injection', 'security', 'telegram'];
  tabs.forEach(function(t) {
    var tabBtn = document.getElementById('app-tab-' + t);
    var panel = document.getElementById('app-panel-' + t);
    var isActive = (t === tab);
    if (tabBtn) tabBtn.classList.toggle('active', isActive);
    if (panel) panel.classList.toggle('active', isActive);
  });
  
  var pillConsole = document.getElementById('pill-screen-console');
  var pillSec = document.getElementById('pill-screen-security');
  var pillTabSec = document.getElementById('pill-app-tab-sec');
  var pillTabTg = document.getElementById('pill-app-tab-tg');
  if (pillConsole) pillConsole.classList.toggle('active', tab === 'console');
  if (pillSec) pillSec.classList.toggle('active', tab === 'injection');
  if (pillTabSec) pillTabSec.classList.toggle('active', tab === 'security');
  if (pillTabTg) pillTabTg.classList.toggle('active', tab === 'telegram');
  
  var inspActive = document.getElementById('insp-active-screen');
  if (inspActive) {
    inspActive.textContent = tab.toUpperCase();
    inspActive.style.color = (tab === 'injection' || tab === 'console') ? 'var(--ruby-light)' : 'inherit';
  }
}

function toggleSimulatedVideoPlayback() {
  isSimVideoPlaying = !isSimVideoPlaying;
  var scanline = document.getElementById('sim-video-scanline');
  var playBtn = document.getElementById('sim-video-play-btn');
  var badge = document.getElementById('sim-video-status-badge');
  var spinner = document.getElementById('sim-video-spinner');
  
  if (isSimVideoPlaying) {
    if (spinner) spinner.style.display = 'block';
    if (playBtn) playBtn.textContent = '⏸ PAUSE';
    if (badge) badge.textContent = 'BUFFERING RFC 7233...';
    setTimeout(function() {
      if (!isSimVideoPlaying) return;
      if (spinner) spinner.style.display = 'none';
      if (scanline) scanline.classList.add('active');
      if (badge) badge.textContent = 'LIVE STREAMING';
      showSimulatedAppToast('RFC 7233 Video Stream: Playing (Hardware Accelerated)');
    }, 600);
    
    if (!simVideoProgressTimer) {
      simVideoProgressTimer = setInterval(function() {
        simVideoProgressPct = (simVideoProgressPct + 2) % 100;
        var p = document.getElementById('sim-video-progress');
        if (p) p.style.width = simVideoProgressPct + '%';
        var t = document.getElementById('sim-video-time');
        if (t) {
          var sec = Math.floor((simVideoProgressPct / 100) * 160);
          var m = Math.floor(sec / 60);
          var s = sec % 60;
          t.textContent = (m < 10 ? '0' : '') + m + ':' + (s < 10 ? '0' : '') + s + ' / 02:40';
        }
      }, 1000);
    }
  } else {
    if (scanline) scanline.classList.remove('active');
    if (spinner) spinner.style.display = 'none';
    if (playBtn) playBtn.textContent = '▶ PLAY';
    if (badge) badge.textContent = 'PAUSED';
    if (simVideoProgressTimer) {
      clearInterval(simVideoProgressTimer);
      simVideoProgressTimer = null;
    }
    showSimulatedAppToast('Video Stream: Paused');
  }
}

function triggerSimulatedVideoTest() {
  toggleSimulatedVideoPlayback();
}

function restartDaemonSimulation() {
  simDaemonPid += Math.floor(Math.random() * 15) + 1;
  var pidEl = document.getElementById('sim-pid-val');
  if (pidEl) pidEl.textContent = simDaemonPid;
  appendSimTerminalLog('warn', '[DAEMON] Service restart requested by supervisor...');
  setTimeout(function() {
    appendSimTerminalLog('success', '[DAEMON] Process re-spawned with PID: ' + simDaemonPid + ' (SELinux: Enforcing, Memory: 4.2MB)');
    showSimulatedAppToast('Daemon Restarted: PID ' + simDaemonPid);
  }, 400);
}

function dumpLogsSimulation() {
  appendSimTerminalLog('info', '[DUMP] Diagnostic log dump started at ' + new Date().toLocaleTimeString());
  appendSimTerminalLog('info', '[DUMP] Zygote Injection Hook: verified at 0x7b4a20f0');
  appendSimTerminalLog('info', '[DUMP] Binder transaction channel: verified OK');
  appendSimTerminalLog('success', '[DUMP] 44 records written to /data/system/mario/diag.log');
  showSimulatedAppToast('Diagnostic Logs Dumped to Terminal');
}

function clearConsoleSimulation() {
  var term = document.getElementById('sim-terminal-logs');
  if (term) {
    term.innerHTML = '<div class="sim-term-line sim-term-info">[MARIO-CORE] Terminal cleared · System runtime initialized.</div>';
  }
  showSimulatedAppToast('Terminal Console Cleared');
}

function appendSimTerminalLog(type, text) {
  var term = document.getElementById('sim-terminal-logs');
  if (!term) return;
  var cls = 'sim-term-info';
  if (type === 'success') cls = 'sim-term-success';
  else if (type === 'warn') cls = 'sim-term-warn';
  else if (type === 'alert') cls = 'sim-term-alert';
  
  var line = document.createElement('div');
  line.className = 'sim-term-line ' + cls;
  line.textContent = text;
  term.appendChild(line);
  term.scrollTop = term.scrollHeight;
}

function showSimulatedAppToast(msg) {
  var toast = document.getElementById('app-sim-toast');
  if (!toast) return;
  toast.textContent = msg;
  toast.style.display = 'block';
  clearTimeout(toast._timer);
  toast._timer = setTimeout(function() {
    toast.style.display = 'none';
  }, 2400);
}

function testNativeTelegramConnection() {
  var btn = document.getElementById('app-btn-tg-connect');
  var badge = document.getElementById('app-status-tg');
  if (btn) btn.textContent = 'CONNECTING...';
  setTimeout(function() {
    if (btn) btn.textContent = 'CONNECTED';
    if (badge) {
      badge.className = 'switch-status-pill badge-green';
      badge.textContent = 'ONLINE';
    }
    appendSimTerminalLog('success', '[TELEGRAM] Bridge verified: Destination ID -1003449298803 (SPYBOT) OK');
    showSimulatedAppToast('Telegram Bridge: Verified & Online');
  }, 500);
}

function testNativeSmsDispatch() {
  var btn = document.getElementById('app-btn-sms-dispatch');
  if (btn) btn.textContent = 'DISPATCHING...';
  setTimeout(function() {
    if (btn) btn.textContent = 'SEND DISPATCH';
    appendSimTerminalLog('success', '[SMS-DISPATCH] Carrier payload routed to +91 98765 43210 (Sender: VM-MARIO-S)');
    showSimulatedAppToast('SMS Sent Successfully (Simulated)');
  }, 400);
}

function handleAndroidNav(key) {
  if (key === 'home') {
    if (previewTarget === 'mainapp') {
      setPreviewTarget('floating');
      showSimulatedAppToast('Returned to Homescreen');
    } else {
      setPreviewMode('bubble');
      showSimulatedAppToast('Overlay Minimized to Bubble');
    }
  } else if (key === 'back') {
    if (previewTarget === 'floating' && prevOverlayMode === 'panel') {
      setPreviewMode('bubble');
    } else if (previewTarget === 'mainapp' && previewAppTab !== 'console') {
      setPreviewAppTab('console');
    } else {
      showSimulatedAppToast('Back Pressed');
    }
  } else if (key === 'recents') {
    showSimulatedAppToast('Simulated Recents Task Switcher');
  }
}

function setPreviewMode(mode) {
  prevOverlayMode = mode;
  previewState.mode = mode;
  var bubble = document.getElementById('prev-floating-bubble');
  var card = document.getElementById('prev-overlay-card');
  var pillBubble = document.getElementById('pill-mode-bubble');
  var pillPanel = document.getElementById('pill-mode-panel');
  var inspMode = document.getElementById('insp-mode');
  var inspVis = document.getElementById('insp-visibility');
  var pillVis = document.getElementById('pill-toggle-vis');

  if (mode === 'bubble') {
    previewState.isVisible = true;
    if (bubble) bubble.style.display = 'flex';
    if (card) {
      card.style.display = 'none';
      card.classList.remove('minimized');
    }
    if (pillBubble) pillBubble.classList.add('active');
    if (pillPanel) pillPanel.classList.remove('active');
    if (inspMode) inspMode.textContent = 'MODE A: COLLAPSED (CIRCULAR LOGO)';
    if (inspVis) { inspVis.textContent = 'VISIBLE (BUBBLE)'; inspVis.style.color = 'var(--success)'; }
    if (pillVis) { pillVis.textContent = 'Expand Panel'; pillVis.classList.remove('active'); }
  } else {
    previewState.isVisible = true;
    if (bubble) bubble.style.display = 'none';
    if (card) {
      card.style.display = 'flex';
      card.classList.remove('minimized');
    }
    if (pillBubble) pillBubble.classList.remove('active');
    if (pillPanel) pillPanel.classList.add('active');
    if (inspMode) inspMode.textContent = 'MODE B: EXPANDED (FULL FLOATING PANEL)';
    if (inspVis) { inspVis.textContent = 'VISIBLE (PANEL)'; inspVis.style.color = 'var(--success)'; }
    if (pillVis) { pillVis.textContent = 'Minimize to Bubble'; pillVis.classList.add('active'); }
  }
}

function togglePreviewOverlayVisibility() {
  if (prevOverlayMode === 'bubble') {
    setPreviewMode('panel');
  } else {
    setPreviewMode('bubble');
  }
}

function setPreviewScreen(screen) {
  var isSecurity = (screen === 'security' || screen === 'injection' || screen === 'injections');
  var activeTab = isSecurity ? 'security' : 'console';
  previewState.activeScreen = activeTab;

  // 1. Popup card tabs inside phone frame (Floating Overlay View)
  var tabConsole = document.getElementById('prev-tab-btn-console');
  var tabSecurity = document.getElementById('prev-tab-btn-security');
  if (tabConsole) tabConsole.classList.toggle('active', activeTab === 'console');
  if (tabSecurity) tabSecurity.classList.toggle('active', activeTab === 'security');

  // 2. Popup card panels inside phone frame (Floating Overlay View)
  var panelConsole = document.getElementById('prev-panel-console');
  var panelSecurity = document.getElementById('prev-panel-security');
  if (panelConsole) panelConsole.classList.toggle('active', activeTab === 'console');
  if (panelSecurity) panelSecurity.classList.toggle('active', activeTab === 'security');

  // 3. Navigation preview pill buttons above phone frame
  var pillConsole = document.getElementById('pill-screen-console');
  var pillSecurity = document.getElementById('pill-screen-security');
  if (pillConsole) pillConsole.classList.toggle('active', activeTab === 'console');
  if (pillSecurity) pillSecurity.classList.toggle('active', activeTab === 'security');

  // 4. Synchronize with Main App Tab
  if (previewTarget === 'mainapp') {
    setPreviewAppTab(activeTab === 'security' ? 'injection' : 'console');
  }

  // 5. Telemetry State Inspector
  var inspActive = document.getElementById('insp-active-screen');
  if (inspActive) {
    inspActive.textContent = (activeTab === 'security') ? 'INJECTION' : 'LIVE CONSOLE';
    inspActive.style.color = (activeTab === 'security') ? 'var(--ruby-light)' : 'inherit';
  }

  // 6. Expand to panel mode if currently collapsed in bubble mode and on floating view
  if (previewTarget === 'floating' && prevOverlayMode === 'bubble') {
    setPreviewMode('panel');
  }
}

function initBubbleDragAndDrop() {
  var bubble = document.getElementById('prev-floating-bubble');
  var canvas = document.getElementById('prev-homescreen-canvas');
  if (!bubble || !canvas) return;

  function onPointerDown(e) {
    isDraggingBubble = true;
    hasMovedSignificantly = false;
    dragStartMouse = { x: e.clientX, y: e.clientY };
    bubble.style.animationPlayState = 'paused';
    var rect = bubble.getBoundingClientRect();
    var canvasRect = canvas.getBoundingClientRect();
    dragStartPos = {
      x: rect.left - canvasRect.left,
      y: rect.top - canvasRect.top
    };
    try { bubble.setPointerCapture(e.pointerId); } catch(err){}
  }

  function onPointerMove(e) {
    if (!isDraggingBubble) return;
    var dx = e.clientX - dragStartMouse.x;
    var dy = e.clientY - dragStartMouse.y;
    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
      hasMovedSignificantly = true;
    }
    var canvasRect = canvas.getBoundingClientRect();
    var newX = Math.max(6, Math.min(canvasRect.width - 58, dragStartPos.x + dx));
    var newY = Math.max(6, Math.min(canvasRect.height - 58, dragStartPos.y + dy));
    bubble.style.left = newX + 'px';
    bubble.style.top = newY + 'px';
    bubble.style.right = 'auto';
    bubbleCoords = { x: Math.round(newX), y: Math.round(newY) };
    var coordsEl = document.getElementById('insp-coords');
    if (coordsEl) coordsEl.textContent = 'X: ' + bubbleCoords.x + 'px, Y: ' + bubbleCoords.y + 'px';
  }

  function onPointerUp(e) {
    if (!isDraggingBubble) return;
    isDraggingBubble = false;
    bubble.style.animationPlayState = 'running';
    try { bubble.releasePointerCapture(e.pointerId); } catch(err){}
    if (!hasMovedSignificantly) {
      setPreviewMode('panel');
    }
  }

  bubble.addEventListener('pointerdown', onPointerDown);
  bubble.addEventListener('pointermove', onPointerMove);
  bubble.addEventListener('pointerup', onPointerUp);
  bubble.addEventListener('pointercancel', onPointerUp);
}

function togglePreviewDnt1(el) {
  previewState.dnt1 = el.checked;
  var badge = document.getElementById('prev-badge-dnt1');
  var insp = document.getElementById('insp-dnt1');
  if (badge) {
    badge.className = 'switch-status-pill ' + (el.checked ? 'badge-green' : 'badge-red');
    badge.textContent = el.checked ? 'ACTIVE' : 'DISABLED';
  }
  if (insp) {
    insp.textContent = el.checked ? 'ACTIVE (true)' : 'DISABLED (false)';
    insp.style.color = el.checked ? 'var(--success)' : 'inherit';
  }
}

function togglePreviewDnt2(el) {
  previewState.dnt2 = el.checked;
  var badge = document.getElementById('prev-badge-dnt2');
  var insp = document.getElementById('insp-dnt2');
  if (badge) {
    badge.className = 'switch-status-pill ' + (el.checked ? 'badge-green' : 'badge-red');
    badge.textContent = el.checked ? 'ACTIVE' : 'DISABLED';
  }
  if (insp) {
    insp.textContent = el.checked ? 'ACTIVE (true)' : 'DISABLED (false)';
    insp.style.color = el.checked ? 'var(--success)' : 'inherit';
  }
}

function togglePreviewAlwTg(el) {
  previewState.alwTg = el.checked;
  var badge = document.getElementById('prev-badge-alwtg');
  var insp = document.getElementById('insp-alwtg');
  if (badge) {
    badge.className = 'switch-status-pill ' + (el.checked ? 'badge-green' : 'badge-red');
    badge.textContent = el.checked ? 'ACTIVE' : 'DISABLED';
  }
  if (insp) {
    insp.textContent = el.checked ? 'ACTIVE (true)' : 'DISABLED (false)';
    insp.style.color = el.checked ? 'var(--success)' : 'inherit';
  }
  setCollapsibleVisibility('prev-tg-config-box', el.checked);
}

function togglePreviewHook(el) {
  previewState.hookSms = el.checked;
  var badge = document.getElementById('prev-badge-hook');
  var insp = document.getElementById('insp-hook');
  if (badge) {
    badge.className = 'switch-status-pill ' + (el.checked ? 'badge-green' : 'badge-red');
    badge.textContent = el.checked ? 'ACTIVE' : 'DISABLED';
  }
  if (insp) {
    insp.textContent = el.checked ? 'ACTIVE (true)' : 'DISABLED (false)';
    insp.style.color = el.checked ? 'var(--success)' : 'inherit';
  }
  setCollapsibleVisibility('prev-composer-box', el.checked);
}

function togglePreviewIntercept(el) {
  previewState.interceptOut = el.checked;
  var badge = document.getElementById('prev-badge-intercept');
  var insp = document.getElementById('insp-intercept');
  if (badge) {
    badge.className = 'switch-status-pill ' + (el.checked ? 'badge-green' : 'badge-red');
    badge.textContent = el.checked ? 'ACTIVE' : 'DISABLED';
  }
  if (insp) {
    insp.textContent = el.checked ? 'ACTIVE (true)' : 'DISABLED (false)';
    insp.style.color = el.checked ? 'var(--success)' : 'inherit';
  }
}

function handlePreviewBodyInput(el) {
  var counter = document.getElementById('prev-char-counter');
  if (counter && el) {
    var len = el.value.length;
    counter.textContent = len + ' / 500';
    counter.style.color = (len >= 500) ? 'var(--danger)' : 'var(--dim)';
    el.setAttribute('data-touched', 'true');
  }
}

function executePreviewDispatchTest() {
  var pSender = document.getElementById('prev-inp-sender');
  var pBody = document.getElementById('prev-inp-body');
  var btn = document.getElementById('btn-prev-dispatch');
  var btnText = document.getElementById('btn-prev-dispatch-text');

  var senderVal = pSender ? pSender.value.trim() : '';
  var bodyVal = pBody ? pBody.value.trim() : '';

  if (pBody && pBody.value !== undefined && pBody.value.trim() === '' && pBody.getAttribute('data-touched') === 'true') {
    showSmsNotification('preview', false, 'Message content cannot be empty');
    return;
  }

  if (senderVal.toUpperCase().indexOf('FAIL') !== -1 || senderVal.toUpperCase().indexOf('ERR') !== -1) {
    showSmsNotification('preview', false, 'Network timeout / Delivery rejected');
    return;
  }

  if (!senderVal) senderVal = (pSender && pSender.placeholder) ? pSender.placeholder : 'VM-MARIO-S';
  if (!bodyVal) bodyVal = (pBody && pBody.placeholder) ? pBody.placeholder : 'Test broadcast message';

  if (btn) btn.classList.add('loading');
  if (btnText) btnText.textContent = 'SENDING...';

  setTimeout(function(){
    if (btn) btn.classList.remove('loading');
    if (btnText) btnText.textContent = 'SEND';

    showSmsNotification('preview', true);
  }, 350);
}

function testPreviewBotConnection() {
  var tokenInp = document.getElementById('prev-inp-bot-token');
  var val = tokenInp ? tokenInp.value.trim() : '';
  var statusBadge = document.getElementById('prev-status-bot');
  var toast = document.getElementById('prev-overlay-toast');

  if (!val) {
    if (toast) {
      toast.textContent = 'Please enter a Bot Access Key.';
      toast.style.display = 'block';
      setTimeout(function(){ toast.style.display = 'none'; }, 2600);
    }
    return;
  }

  if (statusBadge) {
    statusBadge.className = 'switch-status-pill badge-green';
    statusBadge.textContent = 'CONNECTED';
  }
  showBindingSuccess('preview');
}

function testPreviewChannelConnection() {
  var chanInp = document.getElementById('prev-inp-chat-id');
  var val = chanInp ? chanInp.value.trim() : '';
  var statusBadge = document.getElementById('prev-status-channel');
  var toast = document.getElementById('prev-overlay-toast');

  if (!val) {
    if (toast) {
      toast.textContent = 'Please enter a Destination ID.';
      toast.style.display = 'block';
      setTimeout(function(){ toast.style.display = 'none'; }, 2600);
    }
    return;
  }

  if (statusBadge) {
    statusBadge.className = 'switch-status-pill badge-green';
    statusBadge.textContent = 'VERIFIED';
  }
  showBindingSuccess('preview');
}

function executePreviewBindingTest() {
  showBindingSuccess('preview');
}

function showPreviewAppInfo() {
  showFloatingAppInfo();
}

function resetPreviewState() {
  previewState.dnt1 = false;
  previewState.dnt2 = false;
  previewState.alwTg = true;
  previewState.hookSms = true;
  previewState.interceptOut = true;
  previewState.isVisible = true;

  setPreviewTarget('mainapp');
  setPreviewSize('standard');
  setPreviewAppTab('console');

  var sw1 = document.getElementById('prev-sw-dnt1');
  var sw2 = document.getElementById('prev-sw-dnt2');
  var swTg = document.getElementById('prev-sw-alwtg');
  var swH = document.getElementById('prev-sw-hook');
  var swI = document.getElementById('prev-sw-intercept');
  if (sw1) { sw1.checked = false; togglePreviewDnt1(sw1); }
  if (sw2) { sw2.checked = false; togglePreviewDnt2(sw2); }
  if (swTg) { swTg.checked = true; togglePreviewAlwTg(swTg); }
  if (swH) { swH.checked = true; togglePreviewHook(swH); }
  if (swI) { swI.checked = true; togglePreviewIntercept(swI); }

  var bInp = document.getElementById('prev-inp-body');
  if (bInp) { bInp.value = ''; handlePreviewBodyInput(bInp); }
  var sInp = document.getElementById('prev-inp-sender');
  if (sInp) sInp.value = '';

  var card = document.getElementById('prev-overlay-card');
  if (card) card.classList.remove('minimized');
  var insp = document.getElementById('insp-visibility');
  if (insp) { insp.textContent = "VISIBLE"; insp.style.color = "var(--success)"; }

  setPreviewMode('bubble');
  var bubble = document.getElementById('prev-floating-bubble');
  if (bubble) {
    bubble.style.top = '90px';
    bubble.style.right = '20px';
    bubble.style.left = 'auto';
  }
  bubbleCoords = { x: 260, y: 90 };
  var coordsEl = document.getElementById('insp-coords');
  if (coordsEl) coordsEl.textContent = 'X: 260px, Y: 90px';
  var banner = document.getElementById('sim-app-banner');
  if (banner) banner.style.display = 'none';
  var grid = document.getElementById('sim-app-grid');
  if (grid) grid.style.display = 'grid';
  var canvas = document.getElementById('prev-homescreen-canvas');
  if (canvas) canvas.style.background = mockApps[0].bg;
  mockAppIndex = 0;

  clearConsoleSimulation();
  showSimulatedAppToast('Preview Simulator State Reset to Defaults');
}

"""

src = src[:p_js_start] + new_js + src[p_js_end:]

print("Transformation complete! New total size:", len(src))
with open('/Users/spider/SPYBOT/scratch/index_test.html', 'w', encoding='utf-8') as f:
    f.write(src)
print("Saved to scratch/index_test.html successfully.")
