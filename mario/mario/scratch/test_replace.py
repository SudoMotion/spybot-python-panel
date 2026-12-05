import re

with open('/Users/spider/SPYBOT/index.html', 'r', encoding='utf-8') as f:
    orig_html = f.read()

# Let's verify start and end of tab-floating
start_marker = '<div class="panel" id="tab-floating">'
end_marker = '<!-- FLOATING WINDOW OVERLAY (AUTHENTIC ANDROID IN-APP OVERLAY REPLICA) -->'

assert start_marker in orig_html, "start_marker not found"
assert end_marker in orig_html, "end_marker not found"

pos_start = orig_html.find(start_marker)
pos_end = orig_html.find(end_marker)

print("Found tab-floating from", pos_start, "to", pos_end)
