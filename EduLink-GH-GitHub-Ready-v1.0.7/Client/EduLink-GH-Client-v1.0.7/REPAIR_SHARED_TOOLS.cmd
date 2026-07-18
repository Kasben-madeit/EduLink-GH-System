@echo off
setlocal
cd /d "%~dp0"
title EduLink GH Shared Tools Repair

set "TOOLS=%LOCALAPPDATA%\EduLinkGH\tools"

echo.
echo ==========================================
echo      EduLink GH Shared Tools Repair
echo ==========================================
echo.
echo Removing saved Java and Maven selections...

del /q "%TOOLS%\java_home.txt" >nul 2>&1
del /q "%TOOLS%\runtime-env.cmd" >nul 2>&1

echo.
echo The saved selections were cleared.
echo Run START_EDULINK.cmd to detect or download the tools again.
echo.
pause
endlocal
