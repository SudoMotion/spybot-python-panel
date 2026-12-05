@echo off
REM ============================================
REM ZInject Telegram Channel Monitor - Windows Runner
REM ============================================
REM This script runs the ZInject monitor on Windows
REM You can run it directly or schedule it via Task Scheduler
REM ============================================

set PHP_PATH=php
set SCRIPT_DIR=%~dp0
set MONITOR_SCRIPT=%SCRIPT_DIR%include\telegram_channel_monitor.php
set STORAGE_DIR=%SCRIPT_DIR%storage

REM Create storage directory if it doesn't exist
if not exist "%STORAGE_DIR%" mkdir "%STORAGE_DIR%"

echo ============================================
echo ZInject Telegram Channel Monitor
echo ============================================
echo Script: %MONITOR_SCRIPT%
echo Storage: %STORAGE_DIR%
echo PHP: %PHP_PATH%
echo ============================================
echo.

REM Check if PHP is available
%PHP_PATH% -v >nul 2>&1
if errorlevel 1 (
    echo ERROR: PHP not found in PATH
    echo Please install PHP and add it to your system PATH
    echo Or set PHP_PATH variable in this script to your PHP executable
    pause
    exit /b 1
)

echo Starting ZInject Monitor...
echo Press Ctrl+C to stop
echo.

REM Run the monitor
%PHP_PATH% "%MONITOR_SCRIPT%"

echo.
echo Monitor stopped.
pause