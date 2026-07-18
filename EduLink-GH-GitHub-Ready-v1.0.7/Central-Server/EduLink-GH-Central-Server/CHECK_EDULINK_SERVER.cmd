@echo off
setlocal
title Check EduLink GH Central Server

powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
  "$url='http://127.0.0.1:8088/api/health'; try{$r=Invoke-RestMethod -Uri $url -TimeoutSec 5; Write-Host 'Central API status:' $r.status -ForegroundColor Green; Write-Host 'Public client URL: http://YOUR_SERVER_IP:8088/api'}catch{Write-Host 'Central API is not responding.' -ForegroundColor Red; Write-Host $_.Exception.Message}"

pause
endlocal
