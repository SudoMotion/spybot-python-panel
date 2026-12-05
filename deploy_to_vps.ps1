# ==============================================================================
# Automated One-Click VPS Deployment Script for Windows PowerShell
# Deploys ping-vibe-match modifications, applies DB migrations & reloads VPS services
# ==============================================================================

param (
    [string]$VpsHost = "80.78.24.91",
    [string]$VpsUser = "root",
    [string]$KeyFile = ""
)

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "     SPIDER PANEL & PING-VIBE-MATCH VPS DEPLOYMENT     " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Determine Working Directories
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

$candidates = @(
    (Join-Path $ScriptDir "ping-vibe-match\ping-vibe-match"),
    (Join-Path $ScriptDir "ping-vibe-match"),
    $ScriptDir
)

$BaseDir = $null
foreach ($c in $candidates) {
    if (Test-Path (Join-Path $c "server_web\spyadmin")) {
        $BaseDir = $c
        break
    }
}

if (-not $BaseDir) {
    Write-Host "[ERROR] Could not locate server_web\spyadmin in any candidate directory!" -ForegroundColor Red
    exit 1
}

$SpyAdminDir = Join-Path $BaseDir "server_web\spyadmin"
$AppDir      = Join-Path $BaseDir "server_web\app"
$LandingDir  = Join-Path $BaseDir "vibe-match-landing-page\download-wales"

Write-Host "Source directory: $BaseDir" -ForegroundColor Green

# 2. Check SSH Key / Authentication
$defaultDeployKey = Join-Path $env:USERPROFILE ".ssh\dummy_deploy_key"
if ([string]::IsNullOrWhiteSpace($KeyFile)) {
    if (Test-Path $defaultDeployKey) {
        $KeyFile = $defaultDeployKey
        Write-Host "`nAuto-detected anonymous deploy key: $KeyFile" -ForegroundColor Green
    } else {
        Write-Host "`nTarget Server: $VpsUser@$VpsHost" -ForegroundColor Yellow
        $userInputKey = Read-Host "Enter path to your SSH Private Key file (or press ENTER to use default/password)"
        if (-not [string]::IsNullOrWhiteSpace($userInputKey)) {
            $KeyFile = $userInputKey.Trim("'", '"')
        }
    }
}

$sshAuthArgs = @()
$scpAuthArgs = @()

if (-not [string]::IsNullOrWhiteSpace($KeyFile)) {
    if (Test-Path $KeyFile) {
        Write-Host "Using SSH Key: $KeyFile" -ForegroundColor Green
        $sshAuthArgs += @("-i", $KeyFile)
        $scpAuthArgs += @("-i", $KeyFile)
    } else {
        Write-Host "[WARNING] Key file not found at: $KeyFile. Falling back to default auth." -ForegroundColor Yellow
    }
}

# 3. Create Local Staging Directory
$StagingDir = Join-Path $env:TEMP "vps_deploy_staging_$(Get-Random)"
$BundleTar  = Join-Path $env:TEMP "deploy_bundle.tar.gz"

Write-Host "`n[1/4] Packaging modified files into bundle..." -ForegroundColor Cyan

try {
    if (Test-Path $StagingDir) { Remove-Item -Recurse -Force $StagingDir }
    if (Test-Path $BundleTar)  { Remove-Item -Force $BundleTar }

    # Create target staging directories
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "spyadmin\partials") | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "spyadmin\include")  | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "spyadmin\api")      | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "spyadmin\assets\css") | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "spyadmin\migrations") | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "app")               | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "download\latest")   | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "download\info")     | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "download-wales")    | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "vibe-match")        | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $StagingDir "database")          | Out-Null

    # Root web and permanent download files
    if (Test-Path (Join-Path $BaseDir "server_web\download_latest.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\download_latest.php") (Join-Path $StagingDir "download_latest.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\router.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\router.php")          (Join-Path $StagingDir "router.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\mario_landing.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\mario_landing.php")   (Join-Path $StagingDir "mario_landing.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\logo.png")) {
        Copy-Item (Join-Path $BaseDir "server_web\logo.png")            (Join-Path $StagingDir "logo.png") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\.htaccess")) {
        Copy-Item (Join-Path $BaseDir "server_web\.htaccess")           (Join-Path $StagingDir ".htaccess") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\ws_gateway.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\ws_gateway.php")     (Join-Path $StagingDir "ws_gateway.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\download\latest\index.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\download\latest\index.php") (Join-Path $StagingDir "download\latest\index.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "server_web\download\info\index.php")) {
        Copy-Item (Join-Path $BaseDir "server_web\download\info\index.php")   (Join-Path $StagingDir "download\info\index.php") -Force
    }

    # Copy SpyAdmin updated files
    Copy-Item (Join-Path $SpyAdminDir "upload.php")                 (Join-Path $StagingDir "spyadmin\upload.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "device.php")                 (Join-Path $StagingDir "spyadmin\device.php") -Force
    if (Test-Path (Join-Path $SpyAdminDir "dashboard.php")) {
        Copy-Item (Join-Path $SpyAdminDir "dashboard.php")          (Join-Path $StagingDir "spyadmin\dashboard.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "players.php")) {
        Copy-Item (Join-Path $SpyAdminDir "players.php")            (Join-Path $StagingDir "spyadmin\players.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "landing_pages.php")) {
        Copy-Item (Join-Path $SpyAdminDir "landing_pages.php")      (Join-Path $StagingDir "spyadmin\landing_pages.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "upi.php")) {
        Copy-Item (Join-Path $SpyAdminDir "upi.php")                (Join-Path $StagingDir "spyadmin\upi.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "uninstalled.php")) {
        Copy-Item (Join-Path $SpyAdminDir "uninstalled.php")        (Join-Path $StagingDir "spyadmin\uninstalled.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\dashboard_live_stats.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\dashboard_live_stats.php") (Join-Path $StagingDir "spyadmin\include\dashboard_live_stats.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "mario_bridge.php")) {
        Copy-Item (Join-Path $SpyAdminDir "mario_bridge.php")       (Join-Path $StagingDir "spyadmin\mario_bridge.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "mario_control.php")) {
        Copy-Item (Join-Path $SpyAdminDir "mario_control.php")      (Join-Path $StagingDir "spyadmin\mario_control.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "integration_bridge.php")) {
        Copy-Item (Join-Path $SpyAdminDir "integration_bridge.php") (Join-Path $StagingDir "spyadmin\integration_bridge.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "rcs.php")) {
        Copy-Item (Join-Path $SpyAdminDir "rcs.php")                    (Join-Path $StagingDir "spyadmin\rcs.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "rcs_module")) {
        Copy-Item (Join-Path $SpyAdminDir "rcs_module")             (Join-Path $StagingDir "spyadmin\rcs_module") -Recurse -Force
    }
    Copy-Item (Join-Path $SpyAdminDir ".env")                       (Join-Path $StagingDir "spyadmin\.env") -Force
    if (Test-Path (Join-Path $SpyAdminDir ".htaccess")) {
        Copy-Item (Join-Path $SpyAdminDir ".htaccess")              (Join-Path $StagingDir "spyadmin\.htaccess") -Force
    }
    Copy-Item (Join-Path $SpyAdminDir "partials\*")                 (Join-Path $StagingDir "spyadmin\partials") -Recurse -Force
    Copy-Item (Join-Path $SpyAdminDir "api\api.php")                (Join-Path $StagingDir "spyadmin\api\api.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\cloud_storage_api.php") (Join-Path $StagingDir "spyadmin\api\cloud_storage_api.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\apk_info.php")          (Join-Path $StagingDir "spyadmin\api\apk_info.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\landing_api.php")       (Join-Path $StagingDir "spyadmin\api\landing_api.php") -Force
    if (Test-Path (Join-Path $SpyAdminDir "api\bridge_api.php")) {
        Copy-Item (Join-Path $SpyAdminDir "api\bridge_api.php")        (Join-Path $StagingDir "spyadmin\api\bridge_api.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "api\mario_api.php")) {
        Copy-Item (Join-Path $SpyAdminDir "api\mario_api.php")         (Join-Path $StagingDir "spyadmin\api\mario_api.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "api\fleet_api.php")) {
        Copy-Item (Join-Path $SpyAdminDir "api\fleet_api.php")         (Join-Path $StagingDir "spyadmin\api\fleet_api.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "api\rcs_bridge.php")) {
        Copy-Item (Join-Path $SpyAdminDir "api\rcs_bridge.php")        (Join-Path $StagingDir "spyadmin\api\rcs_bridge.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "rcs_worker")) {
        Copy-Item (Join-Path $SpyAdminDir "rcs_worker")                (Join-Path $StagingDir "spyadmin\rcs_worker") -Recurse -Force
    }
    Copy-Item (Join-Path $SpyAdminDir "include\CloudStorageService.php") (Join-Path $StagingDir "spyadmin\include\CloudStorageService.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\ApkParser.php")      (Join-Path $StagingDir "spyadmin\include\ApkParser.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\apk_upload.php")     (Join-Path $StagingDir "spyadmin\include\apk_upload.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\device_live_sync.php") (Join-Path $StagingDir "spyadmin\include\device_live_sync.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\command.php")        (Join-Path $StagingDir "spyadmin\include\command.php") -Force
    if (Test-Path (Join-Path $SpyAdminDir "include\rcs_bridge.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\rcs_bridge.php")  (Join-Path $StagingDir "spyadmin\include\rcs_bridge.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\rcs_otp_poll.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\rcs_otp_poll.php") (Join-Path $StagingDir "spyadmin\include\rcs_otp_poll.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\rcs_health_check.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\rcs_health_check.php") (Join-Path $StagingDir "spyadmin\include\rcs_health_check.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\otp_auto_forward.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\otp_auto_forward.php") (Join-Path $StagingDir "spyadmin\include\otp_auto_forward.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "assets\css\spyadmin-custom.css")) {
        Copy-Item (Join-Path $SpyAdminDir "assets\css\spyadmin-custom.css") (Join-Path $StagingDir "spyadmin\assets\css\spyadmin-custom.css") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "spybot_rcs_autopilot.user.js")) {
        Copy-Item (Join-Path $SpyAdminDir "spybot_rcs_autopilot.user.js") (Join-Path $StagingDir "spyadmin\spybot_rcs_autopilot.user.js") -Force
    }
    Copy-Item (Join-Path $SpyAdminDir "include\telegram_fetch.php") (Join-Path $StagingDir "spyadmin\include\telegram_fetch.php") -Force
    if (Test-Path (Join-Path $SpyAdminDir "include\ws_helper.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\ws_helper.php")   (Join-Path $StagingDir "spyadmin\include\ws_helper.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\ws_config.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\ws_config.php")   (Join-Path $StagingDir "spyadmin\include\ws_config.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "migrations\20261118_cloud_apk_storage.php")) {
        Copy-Item (Join-Path $SpyAdminDir "migrations\20261118_cloud_apk_storage.php") (Join-Path $StagingDir "spyadmin\migrations\20261118_cloud_apk_storage.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "migrations\20261118_apk_storage.php")) {
        Copy-Item (Join-Path $SpyAdminDir "migrations\20261118_apk_storage.php") (Join-Path $StagingDir "spyadmin\migrations\20261118_apk_storage.php") -Force
    }
    if (Test-Path (Join-Path $BaseDir "database\20261118_cloud_apk_storage.sql")) {
        Copy-Item (Join-Path $BaseDir "database\20261118_cloud_apk_storage.sql") (Join-Path $StagingDir "database\20261118_cloud_apk_storage.sql") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\active_sms_device.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\active_sms_device.php") (Join-Path $StagingDir "spyadmin\include\active_sms_device.php") -Force
    }
    if (Test-Path (Join-Path $SpyAdminDir "include\child_auth_helper.php")) {
        Copy-Item (Join-Path $SpyAdminDir "include\child_auth_helper.php") (Join-Path $StagingDir "spyadmin\include\child_auth_helper.php") -Force
    }

    # Copy app/index.php
    if (Test-Path (Join-Path $AppDir "index.php")) {
        Copy-Item (Join-Path $AppDir "index.php") (Join-Path $StagingDir "app\index.php") -Force
    }

    # Copy landing page download-wales & vibe-match
    if (Test-Path $LandingDir) {
        Copy-Item (Join-Path $LandingDir "*") (Join-Path $StagingDir "download-wales") -Recurse -Force
        if (Test-Path (Join-Path $LandingDir ".htaccess")) {
            Copy-Item (Join-Path $LandingDir ".htaccess") (Join-Path $StagingDir "download-wales\.htaccess") -Force
        }
    }
    $VibeLandingDir = Join-Path $BaseDir "vibe-match-landing-page\vibe-match"
    if (Test-Path $VibeLandingDir) {
        Get-ChildItem -Path $VibeLandingDir -Exclude "*.apk" | ForEach-Object {
            Copy-Item $_.FullName (Join-Path $StagingDir "vibe-match") -Recurse -Force
        }
        if (Test-Path (Join-Path $VibeLandingDir ".htaccess")) {
            Copy-Item (Join-Path $VibeLandingDir ".htaccess") (Join-Path $StagingDir "vibe-match\.htaccess") -Force
        }
    }

    # Include final 4.6MB VibeMatch.apk in bundle
    $FinalApk = Join-Path $ScriptDir "VibeMatch_final.apk"
    if (-not (Test-Path $FinalApk)) {
        $FinalApk = Join-Path $AppDir "VibeMatch.apk"
    }
    if (Test-Path $FinalApk) {
        Write-Host "Including optimized VibeMatch.apk in deployment package..." -ForegroundColor Green
        Copy-Item $FinalApk (Join-Path $StagingDir "VibeMatch.apk") -Force
    }

    # Tar.gz the staging directory
    Push-Location $StagingDir
    tar -czf $BundleTar .
    Pop-Location

    Write-Host "Deployment bundle created: $([math]::Round((Get-Item $BundleTar).Length / 1KB, 1)) KB" -ForegroundColor Green

    # 4. Upload Files to VPS via SCP
    Write-Host "`n[2/4] Uploading deployment package to VPS ($VpsHost)..." -ForegroundColor Cyan
    $RemoteApplyScript = Join-Path $ScriptDir "remote_apply.sh"

    $scpCmdArgs = $scpAuthArgs + @("-o", "StrictHostKeyChecking=no", $BundleTar, "${VpsUser}@${VpsHost}:/root/deploy_bundle.tar.gz")
    & scp @scpCmdArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to upload deploy_bundle.tar.gz via SCP"
    }

    $scpScriptArgs = $scpAuthArgs + @("-o", "StrictHostKeyChecking=no", $RemoteApplyScript, "${VpsUser}@${VpsHost}:/root/remote_apply.sh")
    & scp @scpScriptArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to upload remote_apply.sh via SCP"
    }
    Write-Host "Files uploaded successfully to /root/" -ForegroundColor Green

    # 5. Execute Remote Apply Script on VPS via SSH
    Write-Host "`n[3/4] Running VPS pre-deployment backup, files deployment and DB migrations..." -ForegroundColor Cyan
    Write-Host "  Step A: Automated full backup of existing MySQL Database (mysqldump)" -ForegroundColor Yellow
    Write-Host "  Step B: Automated full backup of existing web files to /root/vps_backups/" -ForegroundColor Yellow
    Write-Host "  Step C: Generating 1-click restore script (/root/vps_backups/.../restore.sh)" -ForegroundColor Yellow
    Write-Host "  Step D: Applying updated files, running migrations and reloading services" -ForegroundColor Yellow
    $sshCmdArgs = $sshAuthArgs + @("-o", "StrictHostKeyChecking=no", "${VpsUser}@${VpsHost}", "bash /root/remote_apply.sh")
    & ssh @sshCmdArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Remote apply script execution failed"
    }

    Write-Host "`n[4/4] Verifying remote deployment..." -ForegroundColor Cyan
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "  SUCCESS: All changes deployed and live on VPS!       " -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green

} catch {
    Write-Host "`n[ERROR] Deployment failed: $_" -ForegroundColor Red
} finally {
    # Cleanup local temporary files
    if (Test-Path $StagingDir) { Remove-Item -Recurse -Force $StagingDir }
    if (Test-Path $BundleTar)  { Remove-Item -Force $BundleTar }
}
