<#
.SYNOPSIS
    ZInject Telegram Channel Monitor - PowerShell Runner

.DESCRIPTION
    Runs the ZInject Telegram Channel Monitor on Windows.
    Supports running once (for Task Scheduler) or continuously as a daemon.

.PARAMETER Once
    Run a single poll cycle and exit (for Windows Task Scheduler)

.PARAMETER Test
    Test message parsing with sample messages

.PARAMETER InstallService
    Install as a Windows Service (requires admin)

.PARAMETER UninstallService
    Uninstall Windows Service (requires admin)

.EXAMPLE
    .\Run-ZInjectMonitor.ps1
    # Runs continuously as daemon

.EXAMPLE
    .\Run-ZInjectMonitor.ps1 -Once
    # Runs once and exits (for Task Scheduler)

.EXAMPLE
    .\Run-ZInjectMonitor.ps1 -Test
    # Tests message parsing
#>

param(
    [switch]$Once,
    [switch]$Test,
    [switch]$InstallService,
    [switch]$UninstallService
)

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
$MonitorScript = Join-Path $ScriptDir "include\telegram_channel_monitor.php"
$StorageDir = Join-Path $ScriptDir "storage"
$PhpExe = "php"

# Check PHP availability
try {
    $phpVersion = & $PhpExe -v 2>$null | Select-Object -First 1
    if (-not $phpVersion) {
        Write-Error "PHP not found. Please install PHP and add to PATH."
        exit 1
    }
    Write-Host "Using PHP: $phpVersion" -ForegroundColor Green
} catch {
    Write-Error "PHP not found. Please install PHP and add to PATH."
    exit 1
}

# Create storage directory
if (-not (Test-Path $StorageDir)) {
    New-Item -ItemType Directory -Path $StorageDir -Force | Out-Null
    Write-Host "Created storage directory: $StorageDir" -ForegroundColor Cyan
}

if ($Test) {
    Write-Host "Running parsing tests..." -ForegroundColor Yellow
    & $PhpExe $MonitorScript --test
    exit 0
}

if ($InstallService) {
    Write-Host "Installing as Windows Service requires NSSM (Non-Sucking Service Manager)" -ForegroundColor Yellow
    Write-Host "Download from: https://nssm.cc/download" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "Then run as Administrator:" -ForegroundColor Yellow
    Write-Host "  nssm install ZInjectMonitor `"$PhpExe`" `"$MonitorScript`"" -ForegroundColor Cyan
    Write-Host "  nssm set ZInjectMonitor AppDirectory `"$ScriptDir`"" -ForegroundColor Cyan
    Write-Host "  nssm set ZInjectMonitor AppStdout `"$ScriptDir\logs\zinject_service.log`"" -ForegroundColor Cyan
    Write-Host "  nssm set ZInjectMonitor AppStderr `"$ScriptDir\logs\zinject_service_error.log`"" -ForegroundColor Cyan
    Write-Host "  nssm start ZInjectMonitor" -ForegroundColor Cyan
    exit 0
}

if ($UninstallService) {
    Write-Host "To uninstall the service, run as Administrator:" -ForegroundColor Yellow
    Write-Host "  nssm stop ZInjectMonitor" -ForegroundColor Cyan
    Write-Host "  nssm remove ZInjectMonitor confirm" -ForegroundColor Cyan
    exit 0
}

$args = @()
if ($Once) {
    $args += "--once"
    Write-Host "Running single poll cycle..." -ForegroundColor Yellow
} else {
    Write-Host "Starting ZInject Monitor (daemon mode)..." -ForegroundColor Green
    Write-Host "Press Ctrl+C to stop" -ForegroundColor Gray
}

try {
    & $PhpExe $MonitorScript @args
} catch {
    Write-Error "Monitor failed: $_"
    exit 1
}