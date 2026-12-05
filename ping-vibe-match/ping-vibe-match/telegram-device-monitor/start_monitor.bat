@echo off
title Telegram Device Monitor
cd /d "%~dp0"
echo ===================================================
echo Starting Telegram Device Connection Status Monitor
echo ===================================================
py standalone_monitor.py
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Monitor stopped with error.
    pause
)
