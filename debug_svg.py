with open(r"ping-vibe-match\ping-vibe-match\vibe-match-app-direct\app\src\main\assets\assets\icons\UPI-Logo-vector.svg", "r", encoding="utf-8") as f:
    lines = f.readlines()
for i, l in enumerate(lines[:30]):
    print(f"{i+1}: {l.strip()}")
