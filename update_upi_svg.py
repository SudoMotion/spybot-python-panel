import re

file_path = r"ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\src\main\assets\assets\icons\UPI-Logo-vector.svg"

with open(file_path, "r", encoding="utf-8") as f:
    content = f.read()

# Replace root svg attributes
content = re.sub(
    r'<svg[^>]+>',
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 130.54 46.12" width="100%" height="100%">',
    content,
    count=1
)

# Enhance colors to official crisp vibrant UPI colors
# Letters U, P, I: from #66686c to #1e293b
content = content.replace("fill:#66686c", "fill:#1e293b")

# Subtext "UNIFIED PAYMENTS INTERFACE": from #696a6a to #475569
content = content.replace("fill:#696a6a", "fill:#475569")

# Green chevron: from #27803b to #097939
content = content.replace("fill:#27803b", "fill:#097939")

# Orange chevron: from #e9661c to #ed7524
content = content.replace("fill:#e9661c", "fill:#ed7524")

with open(file_path, "w", encoding="utf-8") as f:
    f.write(content)

print(f"Updated {file_path} successfully!")
