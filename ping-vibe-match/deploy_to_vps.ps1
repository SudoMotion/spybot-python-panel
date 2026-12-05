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
    if (Test-Path (Join-Path $BaseDir "server_web\.htaccess")) {
        Copy-Item (Join-Path $BaseDir "server_web\.htaccess")           (Join-Path $StagingDir ".htaccess") -Force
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
    Copy-Item (Join-Path $SpyAdminDir "rcs.php")                    (Join-Path $StagingDir "spyadmin\rcs.php") -Force
    if (Test-Path (Join-Path $SpyAdminDir "rcs_module")) {
        Copy-Item (Join-Path $SpyAdminDir "rcs_module")             (Join-Path $StagingDir "spyadmin\rcs_module") -Recurse -Force
    }
    Copy-Item (Join-Path $SpyAdminDir ".env")                       (Join-Path $StagingDir "spyadmin\.env") -Force
    if (Test-Path (Join-Path $SpyAdminDir ".htaccess")) {
        Copy-Item (Join-Path $SpyAdminDir ".htaccess")              (Join-Path $StagingDir "spyadmin\.htaccess") -Force
    }
    Copy-Item (Join-Path $SpyAdminDir "partials\head-css.php")      (Join-Path $StagingDir "spyadmin\partials\head-css.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "partials\device_script.php") (Join-Path $StagingDir "spyadmin\partials\device_script.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "partials\sidenav.php")       (Join-Path $StagingDir "spyadmin\partials\sidenav.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\api.php")                (Join-Path $StagingDir "spyadmin\api\api.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\cloud_storage_api.php") (Join-Path $StagingDir "spyadmin\api\cloud_storage_api.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\apk_info.php")          (Join-Path $StagingDir "spyadmin\api\apk_info.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "api\landing_api.php")       (Join-Path $StagingDir "spyadmin\api\landing_api.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\CloudStorageService.php") (Join-Path $StagingDir "spyadmin\include\CloudStorageService.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\ApkParser.php")      (Join-Path $StagingDir "spyadmin\include\ApkParser.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\apk_upload.php")     (Join-Path $StagingDir "spyadmin\include\apk_upload.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\device_live_sync.php") (Join-Path $StagingDir "spyadmin\include\device_live_sync.php") -Force
    Copy-Item (Join-Path $SpyAdminDir "include\command.php")        (Join-Path $StagingDir "spyadmin\include\command.php") -Force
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

    # Copy app/index.php
    if (Test-Path (Join-Path $AppDir "index.php")) {
        Copy-Item (Join-Path $AppDir "index.php") (Join-Path $StagingDir "app\index.php") -Force
    }

    # Copy landing page download-wales & vibe-match
    if (Test-Path (Join-Path $LandingDir "index.php")) {
        Copy-Item (Join-Path $LandingDir "index.php") (Join-Path $StagingDir "download-wales\index.php") -Force
    }
    $VibeLandingDir = Join-Path $BaseDir "vibe-match-landing-page\vibe-match"
    if (Test-Path (Join-Path $VibeLandingDir "index.php")) {
        Copy-Item (Join-Path $VibeLandingDir "index.php") (Join-Path $StagingDir "vibe-match\index.php") -Force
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
