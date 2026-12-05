# MARIO CORE — Official Project Rules & Maintenance Guidelines

This document defines the core architecture, operational constraints, and development standards for **MARIO CORE**. All AI agents, contributors, and automation workflows operating within this repository must strictly follow these rules.

---

## 1. Project Identity & Role

- **Project**: MARIO CORE — Root-level Android carrier SMS forwarding, Zygisk system overlay, and webhook alert distribution engine.
- **Role**: Maintenance, repair, and delivery of an EXISTING codebase.
- **Source of Truth**: The existing repository files and the official UI designs are the **sole source of truth**.
- **No Inventions**: If an implementation, component, or endpoint already exists, fix it in place. Do NOT redesign, replace, or invent parallel implementations.

---

## 2. Hard Constraints (Non-Negotiable)

1. **No New Floating Window Implementations**: Fix and maintain the existing Dalvik bytecode overlay (`FloatingMenuOverlay` in `classes.dex`). Do not introduce third-party floating window libraries.
2. **No New Main App UI**: Maintain the existing native Android UI (`mario_android/`) and Web UI (`index.html`).
3. **Architectural Separation**: Never merge the Main App UI into the Floating Window or vice versa. They are decoupled interfaces.
4. **No Stealth or Security Bypasses**: Do not add hidden-from-system, anti-detection, or security-evasion routines.
5. **Protect Credentials**: Do not expose raw tokens or private keys in public logs; keep credentials masked and secured.
6. **No Phantom Features**: Do not invent new database models, unrequested APIs, or external dependencies.
7. **Zero Fake Test Results**: Never claim a test passed without actually running it and inspecting real stdout/exit codes.
8. **Surgical Diffs**: Make focused, surgical edits. Do not rewrite whole modules to fix isolated bugs.
9. **Dual Execution Rule ("Under & Bahar")**: Every visual or functional change made to the Floating Window or configuration MUST be synchronized across BOTH:
   - **Bahar (Outside System Overlay)**: Dalvik bytecode in `mario_module/classes.dex` and `mario_clean_build/classes.dex`.
   - **Under (In-App Live Preview Demo)**: Mobile simulator in `index.html`, `mario.html`, `preview.html`, and webroots.
10. **Pre-Edit Backups**: Always create copies/backups before major modifications.

---

## 3. UI Architecture & Design Specifications

### A. Floating Window — Mode A: Collapsed Circular Bubble
- **Dimensions**: 56dp × 56dp circular frame.
- **Aesthetic**: Radial crimson-to-ruby gradient (`#FF3B38` to `#E52521` to `#8A0A08`), centered bold white "M" logo, glowing red aura elevation.
- **Interaction**: Draggable anywhere on the display; tap smoothly transitions to Mode B.

### B. Floating Window — Mode B: Expanded 2-Tab Console Card
- **Frame**: Width ~326dp, dark navy/slate card (`#0E121A`), rounded corners (18dp), subtle glowing crimson border (`1.5dp` solid `#99E52521`).
- **Header**:
  - Official red circular "M" badge (`26dp`).
  - Bold title `M A R I O` (white) followed by glowing ruby pulse dot `•` (`#FF3B38`).
  - Circular dark close button `✕` (`30dp`) — tap collapses back to Mode A bubble.
- **Tabs (2 Tabs Only)**:
  - **`LIVE CONSOLE`** (Active): Dark crimson fill (`#280E13`), red border (`#E52521`), bold white text.
  - **`INJECTION`** (Inactive): Transparent fill, subtle border (`#22FFFFFF`), dim slate text (`#8A90A2`).
- **`LIVE CONSOLE` Panel**:
  - **Diagnostic Mode**: Green `[ACTIVE]` pill badge + red glowing switch (ON).
  - **System Monitor**: Green `[ACTIVE]` pill badge + red glowing switch (ON).
  - **Remote Notification**: Single-line title, green `[ACTIVE]` pill badge + red glowing switch (ON).
  - **Telegram Bridge Box**:
    - 🔒 `BOT ACCESS KEY`: Masked password input (`••••••••`) with interactive eye icon toggle (`👁`).
    - # `DESTINATION ID`: Masked password input (`••••••••`) with interactive eye icon toggle (`👁`).
    - **Bold Glowing Red Gradient `CONNECT` Button**: `linear-gradient(135deg, #FF3B38 0%, #E52521 55%, #8A0A08 100%)`.
    - Real-time synchronous HTTP probe via `FloatingBridgeHelper.connectAndVerify()`.
- **`INJECTION` Panel**:
  - `INCOMING SMS MONITOR` + `[ACTIVE]` + red toggle.
  - `OUTGOING SMS MONITOR` + `[ACTIVE]` + red toggle.
  - Sender ID field (pre-filled `AD-TEST-S`).
  - Message Body field (multiline).
  - `Inject Local SMS` action button.

### C. In-App Mobile Simulator (Live Demo)
- Centered container with strict `overflow: hidden; max-width: 100%;` to prevent horizontal cutoffs on mobile viewports.
- Responsive scaling down to compact mobile displays (`@media (max-width: 480px)`).
- Mirrors the exact state, badges, toggles, and credentials of the external system overlay.

---

## 4. Key Directories & Core Files

| File / Directory | Purpose |
| :--- | :--- |
| `scripts/FloatingMenuOverlay.java` | Native Java implementation of the 2-Tab floating window & bubble overlay. |
| `scripts/FloatingBridgeHelper.java` | Memory cache, socket client, and Telegram HTTP probe engine. |
| `scripts/DexCleanPatcher.java` | Dalvik DEX smali-dexlib2 string sanitizer and `FloatingMenu.show()` rewriter. |
| `mario_module/classes.dex` | Injected Dalvik DEX payload executed by Zygisk inside Android apps. |
| `mario_module/sms_server.sh` | Root daemon socket handler (`127.0.0.1:48290`) managing `telegram.conf`. |
| `mario_android/` | Full native Android application module (MainActivity, Services, Layouts). |
| `index.html` | Unified web interface with Main App tabs and Live Interactive Mobile Simulator. |
| `server.py` | Python 3 standard-library backend, APK cloud storage engine, and Telegram forwarder. |
| `test_system.py` | Comprehensive verification test suite (all 70 tests must pass). |
| `scratch/package_all.py` | Automated generator for flashable Magisk zip and project archive. |

---

## 5. Build, Compilation & Packaging Commands

### A. Dalvik DEX Build Pipeline
```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
JAVAC="$JAVA_HOME/bin/javac"
JAVA="$JAVA_HOME/bin/java"
D8="/Users/spider/Library/Android/sdk/build-tools/36.0.0/d8"
ANDROID_JAR="/Users/spider/Library/Android/sdk/platforms/android-36/android.jar"
CP="scripts/bin:/Users/spider/.gradle/caches/modules-2/files-2.1/com.google.guava/guava/31.1-jre/60458f877d055d0c9114d9e1a2efb737b4bc282c/guava-31.1-jre.jar:/Applications/Android Studio.app/Contents/plugins/android/lib/*:/Applications/Android Studio.app/Contents/lib/*"

# 1. Compile Java Sources
mkdir -p scripts/bin scratch/merged_dir
$JAVAC -proc:none -cp "$ANDROID_JAR" -d scripts/bin scripts/FloatingBridgeHelper.java scripts/FloatingMenuOverlay.java

# 2. Package into Intermediate DEX JAR
$D8 --lib "$ANDROID_JAR" scripts/bin/com/floatingmenu/*.class --output scratch/overlay.jar

# 3. Merge with Clean Baseline DEX
rm -rf scratch/merged_dir && mkdir -p scratch/merged_dir
$D8 original_ref/classes.dex scratch/overlay.jar --output scratch/merged_dir

# 4. Patch FloatingMenu.show and Sort UTF-16 String IDs
$JAVAC -proc:none -cp "$CP" -d scripts/bin scripts/DexCleanPatcher.java
$JAVA -cp "$CP" com.mario.build.DexCleanPatcher scratch/merged_dir/classes.dex scratch/final_clean.dex

# 5. Deploy to Module Trees
cp scratch/final_clean.dex mario_module/classes.dex
cp scratch/final_clean.dex mario_clean_build/classes.dex
```

### B. Flashable ZIP Generation
```bash
python3 scratch/package_all.py
```
Outputs:
- `PHONE_MAGISK_MODULE_TO_FLASH.zip` (Flashable via Magisk / KernelSU on Android Phone)
- `PC_FULL_PROJECT_BACKUP.zip` (Complete repository distribution archive for PC)

### C. System Verification Suite
```bash
python3 test_system.py
```
**Acceptance Criterion**: 100% tests must pass (all 70 tests green).
