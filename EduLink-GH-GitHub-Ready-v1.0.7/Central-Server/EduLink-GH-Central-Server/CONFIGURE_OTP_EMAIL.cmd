@echo off
setlocal
cd /d "%~dp0"
title EduLink GH Email Configuration

net session >nul 2>&1
if errorlevel 1 (
    echo Requesting administrator permission...
    powershell.exe -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0CONFIGURE_OTP_EMAIL.ps1"

endlocal
