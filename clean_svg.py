import re
import xml.etree.ElementTree as ET

path = r"ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\src\main\assets\assets\icons\UPI-Logo-vector.svg"

with open(path, "r", encoding="utf-8") as f:
    txt = f.read()

# Remove inkscape and sodipodi nodes & attributes
txt = re.sub(r'<(?:inkscape|sodipodi):[^>]*>.*?</(?:inkscape|sodipodi):[^>]*>', '', txt, flags=re.DOTALL)
txt = re.sub(r'<(?:inkscape|sodipodi):[^>]*/>', '', txt)
txt = re.sub(r'\s+(?:inkscape|sodipodi):[a-zA-Z0-9_-]+="[^"]*"', '', txt)
txt = re.sub(r'<metadata>.*?</metadata>', '', txt, flags=re.DOTALL)
txt = re.sub(r'<\?xml[^>]*\?>', '', txt).strip()

# Add standard svg root
txt = re.sub(r'<svg[^>]*>', '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 130.54 46.12">', txt, count=1)

# Test XML parse
ET.fromstring(txt)
print("SUCCESS: Valid XML parsed!")

with open(path, "w", encoding="utf-8") as f:
    f.write(txt)

# Also copy to vibe-match-app
with open(r"ping-vibe-match\ping-vibe-match\vibe-match-app\app\src\main\assets\assets\icons\UPI-Logo-vector.svg", "w", encoding="utf-8") as f:
    f.write(txt)

print("Saved clean SVG to both paths!")
