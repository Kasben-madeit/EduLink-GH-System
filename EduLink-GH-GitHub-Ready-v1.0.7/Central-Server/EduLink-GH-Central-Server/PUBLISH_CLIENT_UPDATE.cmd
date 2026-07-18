@echo off
setlocal EnableExtensions
title EduLink GH - Publish Client Update

:: The PowerShell publisher requires administrator rights.
:: Relaunch this CMD automatically with elevation when needed.
net session >nul 2>&1
if not "%errorlevel%"=="0" (
    echo Requesting administrator permission...
    powershell.exe -NoProfile -ExecutionPolicy Bypass ^
      -Command "Start-Process -FilePath '%ComSpec%' -ArgumentList '/c','\"%~f0\"' -Verb RunAs"
    exit /b
)

if not exist "%~dp0PUBLISH_CLIENT_UPDATE.ps1" (
    echo.
    echo ERROR: PUBLISH_CLIENT_UPDATE.ps1 was not found beside this file.
    echo.
    pause
    exit /b 1
)

powershell.exe -NoProfile -ExecutionPolicy Bypass ^
  -File "%~dp0PUBLISH_CLIENT_UPDATE.ps1"

set "publisherExit=%errorlevel%"

if not "%publisherExit%"=="0" (
    echo.
    echo The update publisher stopped with error code %publisherExit%.
    echo.
    pause
)

endlocal & exit /b %publisherExit%
