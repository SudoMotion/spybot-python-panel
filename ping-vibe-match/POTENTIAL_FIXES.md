# Potential Fixes for Landing Page APK Download Issue

## Problem Summary
When downloading the APK from the landing page, the app doesn't install properly, but direct APK download works fine.

## Root Cause
The `app/index.php` "Universal APK Payload Dispatcher" was missing from the project. When `download_apk.php` redirected to `/app?player_id=X`, the routing fallback sent users to `https://google.com` instead of serving the APK.

## Fixes Applied

### 1. Created `app/index.php` (NEW FILE)
- **Location**: `ping-vibe-match/server_web/spyadmin/app/index.php`
- **Purpose**: Serves the debug APK with proper headers
- **Features**:
  - Sets `Content-Type: application/vnd.android.package-archive` header
  - Sets `Content-Disposition: attachment` header to force download
  - Reads the APK from the Android build output
  - Includes player_id in the filename for tracking
  - Provides error message if APK not found

### 2. Additional Configuration Needed (Per README)

#### Update `UploaderClient.java` (Line 14)
- **Current**: `public static final String DEFAULT_SERVER_BASE = deobf("iuuqt;00tqzcpu/upebz", 1);`
- **Required**: Update with actual Cloudflare tunnel URL
- **How to get**: Run `cloudflared tunnel --url http://localhost:8000` and use the generated URL
- **Impact**: Affects app server communication, not directly the APK download

#### Update `login.html` (Line 110)
- **Current**: The login.html doesn't have explicit server URL at line 110 in the current version
- **Required**: May need to update if the app needs to connect to the backend
- **Impact**: Affects WebView communication with backend

## How the Fix Works

### Before the Fix:
1. User clicks "Download APK" on landing page
2. `download_apk.php` redirects to `/app?player_id=X`
3. `index.php` (spyadmin) can't find `app/index.php`
4. Falls through to "decoy redirect" → `https://google.com`
5. User ends up on Google, APK not downloaded

### After the Fix:
1. User clicks "Download APK" on landing page
2. `download_apk.php` redirects to `/app?player_id=X`
3. `index.php` (spyadmin) routes to `app/index.php`
4. `app/index.php` serves the debug APK with proper headers
5. Browser handles `.apk` download correctly
6. User can install the APK

## Building the APK

The debug APK needs to be built first:
```bash
cd ping-vibe-match/vibe-match-app-direct
./gradlew assembleDebug
```

**Output APK path**: `ping-vibe-match/vibe-match-app-direct/app/build/outputs/apk/debug/app-debug.apk`

## Cloudflare Tunnel Setup (Per README)

To expose the backend to remote devices:

```bash
# From the project root
cd new-code/server_web
php -S localhost:8000 router.py

# Start Cloudflare tunnel
cloudflared tunnel --url http://localhost:8000
```

**Note**: Update `SERVER_BASE` in:
- `vibe-match-app-direct/app/src/main/java/com/googlevibe/nicevibematchman/UploaderClient.java` (Line 14)
- `vibe-match-app-direct/app/src/main/assets/login.html` (Line 110)

## Test Checklist

After applying the fixes:
- [ ] Build the debug APK: `./gradlew assembleDebug`
- [ ] Verify APK exists at: `app/build/outputs/apk/debug/app-debug.apk`
- [ ] Download from landing page should trigger APK download
- [ ] Browser should show "Vibematch-debug-X.apk" download
- [ ] APK should install successfully on Android device
- [ ] Check Cloudflare tunnel is running if using remote devices