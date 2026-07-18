@echo off
setlocal
title Start EduLink GH Central Server

net session >nul 2>&1
if errorlevel 1 (
    powershell.exe -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
  "$flag='C:\ProgramData\EduLinkGH\Server\runtime\stop.requested'; Remove-Item $flag -Force -ErrorAction SilentlyContinue; Start-ScheduledTask -TaskName 'EduLink GH Central Server'; Write-Host 'EduLink GH central server start requested.'"

pause
endlocal
