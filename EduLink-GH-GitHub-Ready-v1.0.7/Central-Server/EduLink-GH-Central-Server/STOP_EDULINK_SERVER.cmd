@echo off
setlocal
title Stop EduLink GH

net session >nul 2>&1
if errorlevel 1 (
    powershell.exe -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
  "$root='C:\ProgramData\EduLinkGH\Server'; $flag=Join-Path $root 'runtime\stop.requested'; New-Item -ItemType File -Force -Path $flag | Out-Null; Stop-ScheduledTask -TaskName 'EduLink GH Central Server' -ErrorAction SilentlyContinue; Get-CimInstance Win32_Process | Where-Object {$_.Name -match '^java(w)?\.exe$' -and $_.CommandLine -like '*edulinkgh-backend.jar*'} | ForEach-Object {Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue}; Write-Host 'EduLink GH has been stopped.'"

pause
endlocal
