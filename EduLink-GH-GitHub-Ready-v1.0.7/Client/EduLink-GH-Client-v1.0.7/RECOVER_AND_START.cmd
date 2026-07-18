@echo off
setlocal
cd /d "%~dp0"

set "EDULINK_VERSION=1.0.7"
if exist "%~dp0CLIENT_VERSION.txt" (
    for /f "usebackq delims=" %%V in ("%~dp0CLIENT_VERSION.txt") do (
        set "EDULINK_VERSION=%%V"
    )
)

title EduLink GH v%EDULINK_VERSION% - Java Recovery

echo.
echo ==========================================
echo  EduLink GH v%EDULINK_VERSION% Java Recovery
echo ==========================================
echo.
echo Rechecking the Java copy already downloaded on this computer...
echo.

del /q "%LOCALAPPDATA%\EduLinkGH\tools\java_home.txt" >nul 2>&1
del /q "%LOCALAPPDATA%\EduLinkGH\tools\runtime-env.cmd" >nul 2>&1

powershell.exe ^
    -NoProfile ^
    -ExecutionPolicy Bypass ^
    -File "%~dp0PREPARE_SHARED_TOOLS.ps1" ^
    -ProjectRoot "%~dp0"

if errorlevel 1 (
    echo.
    echo Java recovery failed.
    echo Upload this file:
    echo   %LOCALAPPDATA%\EduLinkGH\tools\tool-setup.log
    echo.
    pause
    exit /b 1
)

echo.
echo Java is ready.
echo Starting EduLink GH v%EDULINK_VERSION%...
echo.

call "%~dp0START_EDULINK.cmd"

endlocal
