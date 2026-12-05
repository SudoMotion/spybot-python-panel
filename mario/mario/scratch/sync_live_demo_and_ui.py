import os
import re

TARGET_FILES = [
    'index.html',
    'mario.html',
    'preview.html',
    'mario_module/webroot/index.html',
    'mario_clean_build/webroot/index.html'
]

DEFAULT_TOKEN = "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY"
DEFAULT_CHAT_ID = "-1003449298803"

def update_file(path):
    if not os.path.exists(path):
        print(f"File not found: {path}")
        return

    with open(path, 'r', encoding='utf-8') as f:
        content = f.read()

    orig_len = len(content)

    # 1. Update previewState default values
    content = re.sub(
        r'var previewState = \{([^}]+)\};',
        '''var previewState = {
  activeScreen: 'console',
  isVisible: true,
  mode: 'bubble',
  dnt1: true,
  dnt2: true,
  alwTg: true,
  hookSms: true,
  interceptOut: true
};''',
        content
    )

    # 2. Update prev-sw-dnt1 & prev-sw-dnt2 to checked and active
    content = content.replace(
        '<span class="switch-status-pill badge-red" id="prev-badge-dnt1" style="font-size:9.5px;padding:2px 6px">DISABLED</span>',
        '<span class="switch-status-pill badge-green" id="prev-badge-dnt1" style="font-size:9.5px;padding:2px 6px">ACTIVE</span>'
    )
    content = content.replace(
        '<input type="checkbox" id="prev-sw-dnt1" onchange="togglePreviewDnt1(this)">',
        '<input type="checkbox" id="prev-sw-dnt1" checked onchange="togglePreviewDnt1(this)">'
    )

    content = content.replace(
        '<span class="switch-status-pill badge-red" id="prev-badge-dnt2" style="font-size:9.5px;padding:2px 6px">DISABLED</span>',
        '<span class="switch-status-pill badge-green" id="prev-badge-dnt2" style="font-size:9.5px;padding:2px 6px">ACTIVE</span>'
    )
    content = content.replace(
        '<input type="checkbox" id="prev-sw-dnt2" onchange="togglePreviewDnt2(this)">',
        '<input type="checkbox" id="prev-sw-dnt2" checked onchange="togglePreviewDnt2(this)">'
    )

    # Modal equivalents (fl-sw-dnt1, fl-sw-dnt2)
    content = content.replace(
        '<span class="switch-status-pill badge-red" id="fl-badge-dnt1" style="font-size:9.5px;padding:2px 6px">DISABLED</span>',
        '<span class="switch-status-pill badge-green" id="fl-badge-dnt1" style="font-size:9.5px;padding:2px 6px">ACTIVE</span>'
    )
    content = content.replace(
        '<input type="checkbox" id="fl-sw-dnt1" onchange="toggleOverlayDnt1(this)">',
        '<input type="checkbox" id="fl-sw-dnt1" checked onchange="toggleOverlayDnt1(this)">'
    )
    content = content.replace(
        '<span class="switch-status-pill badge-red" id="fl-badge-dnt2" style="font-size:9.5px;padding:2px 6px">DISABLED</span>',
        '<span class="switch-status-pill badge-green" id="fl-badge-dnt2" style="font-size:9.5px;padding:2px 6px">ACTIVE</span>'
    )
    content = content.replace(
        '<input type="checkbox" id="fl-sw-dnt2" onchange="toggleOverlayDnt2(this)">',
        '<input type="checkbox" id="fl-sw-dnt2" checked onchange="toggleOverlayDnt2(this)">'
    )

    # 3. Default input values for BOT ACCESS KEY in both simulator and overlay modal
    content = content.replace(
        '<input type="password" id="prev-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value=""/>',
        f'<input type="password" id="prev-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value="{DEFAULT_TOKEN}"/>'
    )
    content = content.replace(
        '<input type="password" id="fl-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value=""/>',
        f'<input type="password" id="fl-inp-bot-token" class="floating-input" spellcheck="false" autocomplete="off" placeholder="Enter Bot Access Key" value="{DEFAULT_TOKEN}"/>'
    )

    # 4. Fix .mockup-wrapper overflow & centering
    old_mockup_css = """.mockup-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  margin: 18px 0 24px;
  width: 100%;
  overflow-x: auto;
  box-sizing: border-box;
}"""
    new_mockup_css = """.mockup-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  margin: 18px 0 24px;
  width: 100%;
  max-width: 100%;
  overflow: hidden;
  box-sizing: border-box;
}"""
    content = content.replace(old_mockup_css, new_mockup_css)

    old_media_css = """@media (max-width: 480px) {
  .mockup-wrapper {
    margin: 12px 0 16px;
    padding: 0 4px;
  }
  .android-phone-frame {
    max-width: 100% !important;
    min-height: 580px !important;
    border-radius: 24px !important;
  }
  .android-phone-frame.size-standard,
  .android-phone-frame.size-large,
  .android-phone-frame.size-compact {
    max-width: 100% !important;
  }
}"""
    new_media_css = """@media (max-width: 480px) {
  .mockup-wrapper {
    margin: 12px 0 16px;
    padding: 0;
    overflow: hidden;
  }
  .android-phone-frame {
    width: 100% !important;
    max-width: 100% !important;
    min-height: 560px !important;
    border-radius: 20px !important;
    margin: 0 auto !important;
    box-sizing: border-box !important;
  }
  .android-phone-frame.size-standard,
  .android-phone-frame.size-large,
  .android-phone-frame.size-compact {
    width: 100% !important;
    max-width: 100% !important;
  }
}"""
    content = content.replace(old_media_css, new_media_css)

    # 5. Fix html overflow-x
    if 'html {' in content and 'overflow-x: hidden;' not in content:
        content = content.replace('html {', 'html {\n  overflow-x: hidden;\n  max-width: 100vw;')
    elif 'html{' in content and 'overflow-x:hidden;' not in content:
        content = content.replace('html{', 'html{\n  overflow-x:hidden;\n  max-width:100vw;')

    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

    print(f"Updated {path} ({orig_len} -> {len(content)} bytes)")

for p in TARGET_FILES:
    update_file(p)
