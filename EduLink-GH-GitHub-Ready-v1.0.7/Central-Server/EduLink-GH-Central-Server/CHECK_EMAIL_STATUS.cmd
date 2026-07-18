@echo off
setlocal
title EduLink GH Email Status

set "SECRETS=C:\ProgramData\EduLinkGH\Server\config\server-secrets.ps1"
set "LOG=C:\ProgramData\EduLinkGH\Server\logs\server-combined.log"

echo.
echo ==============================================
echo       EduLink GH Email Status
echo ==============================================
echo.

if not exist "%SECRETS%" (
    echo ERROR: The server email configuration was not found.
    pause
    exit /b 1
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
  "$p='%SECRETS%'; . $p; " ^
  "Write-Host ('Email enabled: ' + $env:OTP_EMAIL_ENABLED); " ^
  "Write-Host ('SMTP host: ' + $env:SPRING_MAIL_HOST); " ^
  "Write-Host ('SMTP username: ' + $env:SPRING_MAIL_USERNAME); " ^
  "Write-Host ('Sender: ' + $env:OTP_EMAIL_FROM); " ^
  "Write-Host ('Password configured: ' + (-not [string]::IsNullOrWhiteSpace($env:SPRING_MAIL_PASSWORD)))"

echo.
echo Recent email-delivery log entries:
echo.

if exist "%LOG%" (
    powershell.exe -NoProfile -Command ^
      "Get-Content -LiteralPath '%LOG%' -Tail 250 | Select-String -Pattern 'Security email|mail|SMTP' | Select-Object -Last 25"
) else (
    echo No server log was found yet.
)

echo.
pause
endlocal
