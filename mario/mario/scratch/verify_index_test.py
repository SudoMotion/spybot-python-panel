import re

with open('/Users/spider/SPYBOT/scratch/index_test.html', 'r', encoding='utf-8') as f:
    html_src = f.read()

# 1. 12 required elements
req_elements = [
    "fl-sw-alwtg",              # 1. Telegram Forwarder Toggle
    "fl-status-alwtg",          # 1. Forwarder Status Badge
    "fl-inp-bot-token",         # 2. Bot Token Input
    "fl-status-bot",            # 2. Bot Connection Status
    "fl-inp-chat-id",           # 4. Channel ID Input
    "fl-status-channel",        # 4. Channel Status
    "fl-sw-hook-sms",           # 6. Incoming SMS Toggle
    "fl-sw-intercept-out",      # 7. Outgoing SMS Toggle
    "fl-inp-sender",            # 8. Sender ID Input
    "fl-inp-body",              # 9. Message Body Multiline Input
    "fl-char-counter",          # 9. Character Counter
    "fl-btn-dispatch",          # 10. SEND Button
    "prev-sw-alwtg",            # 12. Dummy Preview Forwarder
    "prev-inp-sender",          # 12. Dummy Preview Sender
    "prev-inp-body",            # 12. Dummy Preview Body
    "prev-char-counter",        # 12. Dummy Preview Counter
    "btn-prev-dispatch"         # 12. Dummy Preview Send
]
for el in req_elements:
    assert el in html_src, f"Missing required element: {el}"
print("✓ 12 required elements: PASS")

# 2. UI checks
ui_checks = [
    ("Bot Token" in html_src or "BOT SETTINGS" in html_src or "BOT ACCESS KEY" in html_src),
    ("Channel ID" in html_src or "CHANNEL SETTINGS" in html_src or "DESTINATION ID" in html_src),
    "INCOMING SMS" in html_src,
    "OUTGOING SMS" in html_src,
    "ABOUT MARIO" not in html_src,
    "RUNTIME INTEGRATION" in html_src,
    ("DIAGNOSTIC MODE" in html_src or "Diagnostics Mode" in html_src),
    "about-mario-modal" in html_src,
    "toggleFieldVisibility" in html_src,
    "connectTelegramAction" in html_src,
    "fl-btn-connect" in html_src,
    "prev-btn-connect" in html_src,
    bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']fl-inp-bot-token[\"\']|id=[\"\']fl-inp-bot-token[\"\'].*?type=[\"\']password[\"\']', html_src)),
    bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']fl-inp-chat-id[\"\']|id=[\"\']fl-inp-chat-id[\"\'].*?type=[\"\']password[\"\']', html_src)),
    bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']prev-inp-bot-token[\"\']|id=[\"\']prev-inp-bot-token[\"\'].*?type=[\"\']password[\"\']', html_src)),
    bool(re.search(r'type=[\"\']password[\"\'].*?id=[\"\']prev-inp-chat-id[\"\']|id=[\"\']prev-inp-chat-id[\"\'].*?type=[\"\']password[\"\']', html_src)),
    "Telegram Forwarding</h3>" not in html_src,
    "Message Composer</h3>" not in html_src
]
assert all(ui_checks), "UI checks failed"
print("✓ UI refinement checks: PASS")

# 3. Notification checks
no_sending_test = ("Sending Text Message" not in html_src) and ("Sending Test Message" not in html_src)
has_binding_successfully = "Binding Successfully" in html_src
has_binding_func = "showBindingSuccess" in html_src
has_success_icon = "binding-success-icon" in html_src
no_bank_brands = ("VM-HDFCBNK-S" not in html_src) and ("VM-ICICIBK-S" not in html_src) and ("VM-SBIINB-S" not in html_src) and ("VM-AXISBK-S" not in html_src)
assert all([no_sending_test, has_binding_successfully, has_binding_func, has_success_icon, no_bank_brands]), "Notification checks failed"
print("✓ Notification checks: PASS")

# 4. Bubble mode checks
bubble_mode_checks = [
    "preview-floating-bubble" in html_src,
    "preview-bubble-logo" in html_src,
    "initBubbleDragAndDrop" in html_src,
    "MODE A: COLLAPSED (CIRCULAR LOGO)" in html_src,
    "MODE B: EXPANDED (FULL FLOATING PANEL)" in html_src,
    "pointerdown" in html_src,
    "pointermove" in html_src,
    "pointerup" in html_src
]
assert all(bubble_mode_checks), "Bubble mode checks failed"
print("✓ Bubble mode checks: PASS")

# 5. Cross-app checks
cross_app_checks = [
    "switchPreviewMockApp" in html_src,
    "TYPE_APPLICATION_OVERLAY (2038)" in html_src,
    "insp-coords" in html_src,
    "insp-mode" in html_src,
    "ACTIVE OVER ALL APPS" in html_src,
    "sim-app-banner" in html_src
]
assert all(cross_app_checks), "Cross-app checks failed"
print("✓ Cross-app checks: PASS")

print("ALL PREVIEW VERIFICATION CHECKS PASSED!")
