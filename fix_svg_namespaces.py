import xml.etree.ElementTree as ET

path = r"ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\src\main\assets\assets\icons\UPI-Logo-vector.svg"

with open(path, "r", encoding="utf-8") as f:
    txt = f.read()

# Replace root tag with full namespaces and responsive viewBox
header = '<svg xmlns="http://www.w3.org/2000/svg" xmlns:inkscape="http://www.inkscape.org/namespaces/inkscape" xmlns:sodipodi="http://sodipodi.sourceforge.net/DTD/sodipodi-0.dtd" xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#" xmlns:cc="http://creativecommons.org/ns#" xmlns:dc="http://purl.org/dc/elements/1.1/" viewBox="0 0 130.54 46.12" width="100%" height="100%">'

import re
txt = re.sub(r'<svg[^>]+>', header, txt, count=1)

tree = ET.fromstring(txt)
print("SUCCESS! ET parsed root:", tree.tag)

with open(path, "w", encoding="utf-8") as f:
    f.write(txt)

# Sync to vibe-match-app
with open(r"ping-vibe-match\ping-vibe-match\vibe-match-app\app\src\main\assets\assets\icons\UPI-Logo-vector.svg", "w", encoding="utf-8") as f:
    f.write(txt)

print("Saved cleanly!")
