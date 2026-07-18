#requires -Version 5.1
#requires -RunAsAdministrator

$ErrorActionPreference = "Stop"

$ServerRoot =
    "C:\ProgramData\EduLinkGH\Server"

$SecretsPath =
    Join-Path $ServerRoot "config\server-secrets.ps1"

$StopFlag =
    Join-Path $ServerRoot "runtime\stop.requested"

$TaskName =
    "EduLink GH Central Server"

function Fail {
    param([string]$Message)

    Write-Host ""
    Write-Host (
        "ERROR: " + $Message
    ) -ForegroundColor Red
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 1
}

function Convert-SecureToPlain {
    param(
        [Security.SecureString]$SecureValue
    )

    $pointer =
        [Runtime.InteropServices.Marshal]::
            SecureStringToBSTR($SecureValue)

    try {
        return (
            [Runtime.InteropServices.Marshal]::
                PtrToStringBSTR($pointer)
        )
    }
    finally {
        [Runtime.InteropServices.Marshal]::
            ZeroFreeBSTR($pointer)
    }
}

function Set-SecretLine {
    param(
        [string]$Name,
        [string]$Value
    )

    $content =
        Get-Content -LiteralPath $SecretsPath

    $pattern =
        '^\$env:' +
        [Regex]::Escape($Name) +
        '\s*='

    $replacement =
        '$env:' +
        $Name +
        " = '" +
        $Value.Replace("'", "''") +
        "'"

    $found = $false

    $updated = foreach ($line in $content) {
        if ($line -match $pattern) {
            $found = $true
            $replacement
        }
        else {
            $line
        }
    }

    if (-not $found) {
        $updated += $replacement
    }

    Set-Content `
        -LiteralPath $SecretsPath `
        -Value $updated `
        -Encoding UTF8
}

function Stop-EduLink {
    New-Item `
        -ItemType File `
        -Force `
        -Path $StopFlag |
        Out-Null

    Stop-ScheduledTask `
        -TaskName $TaskName `
        -ErrorAction SilentlyContinue

    Get-CimInstance Win32_Process |
        Where-Object {
            $_.Name -match
                "^java(w)?\.exe$" -and
            $_.CommandLine -like
                "*edulinkgh-backend.jar*"
        } |
        ForEach-Object {
            Stop-Process `
                -Id $_.ProcessId `
                -Force `
                -ErrorAction SilentlyContinue
        }

    Start-Sleep -Seconds 2
}

function Wait-ForHealth {
    for (
        $attempt = 0;
        $attempt -lt 120;
        $attempt++
    ) {
        try {
            $response =
                Invoke-RestMethod `
                    -Uri "http://127.0.0.1:8088/api/health" `
                    -TimeoutSec 3

            if ($response.status -eq "UP") {
                return $true
            }
        }
        catch {
        }

        Start-Sleep -Seconds 1
    }

    return $false
}

Clear-Host

Write-Host ""
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host " EduLink GH - Configure Security Emails" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Security codes will be emailed to each user's registered email address."
Write-Host "The email password is stored only in the protected server configuration." -ForegroundColor Yellow
Write-Host ""

if (-not (Test-Path $SecretsPath)) {
    Fail (
        "The central server is not installed."
    )
}

$hostName =
    Read-Host "SMTP host [smtp.gmail.com]"

if (
    [string]::IsNullOrWhiteSpace(
        $hostName
    )
) {
    $hostName = "smtp.gmail.com"
}

$portText =
    Read-Host "SMTP port [587]"

if (
    [string]::IsNullOrWhiteSpace(
        $portText
    )
) {
    $portText = "587"
}

if ($portText -notmatch '^\d+$') {
    Fail "The SMTP port must be a number."
}

$senderEmail =
    Read-Host "Sender email address"

if (
    [string]::IsNullOrWhiteSpace(
        $senderEmail
    ) -or
    $senderEmail -notmatch
        '^[^@\s]+@[^@\s]+\.[^@\s]+$'
) {
    Fail "Enter a valid sender email address."
}

$smtpUsername =
    Read-Host (
        "SMTP username [" +
        $senderEmail +
        "]"
    )

if (
    [string]::IsNullOrWhiteSpace(
        $smtpUsername
    )
) {
    $smtpUsername = $senderEmail
}

$securePassword =
    Read-Host (
        "SMTP or app password"
    ) -AsSecureString

$smtpPassword =
    Convert-SecureToPlain $securePassword

if (
    [string]::IsNullOrWhiteSpace(
        $smtpPassword
    )
) {
    Fail "The SMTP password cannot be empty."
}

$demoRecipient =
    Read-Host (
        "Email to receive codes for built-in demo accounts [" +
        $senderEmail +
        "]"
    )

if (
    [string]::IsNullOrWhiteSpace(
        $demoRecipient
    )
) {
    $demoRecipient = $senderEmail
}

Write-Host ""
Write-Host "Sending a test email..."

try {
    $mail =
        New-Object System.Net.Mail.MailMessage

    $mail.From = $senderEmail
    [void]$mail.To.Add($senderEmail)
    $mail.Subject =
        "EduLink GH email verification test"
    $mail.Body =
        "EduLink GH can now send security codes by email."

    $smtp =
        New-Object System.Net.Mail.SmtpClient(
            $hostName,
            [int]$portText
        )

    $smtp.EnableSsl = $true
    $smtp.Credentials =
        New-Object System.Net.NetworkCredential(
            $smtpUsername,
            $smtpPassword
        )

    $smtp.Send($mail)
    $mail.Dispose()
    $smtp.Dispose()
}
catch {
    Fail (
        "The test email could not be sent. " +
        "Check the SMTP username, password, host and port."
    )
}

Write-Host "Test email sent successfully." -ForegroundColor Green
Write-Host ""
Write-Host "Updating the protected EduLink configuration..."

Stop-EduLink

Set-SecretLine `
    -Name "SPRING_MAIL_HOST" `
    -Value $hostName

Set-SecretLine `
    -Name "SPRING_MAIL_PORT" `
    -Value $portText

Set-SecretLine `
    -Name "SPRING_MAIL_USERNAME" `
    -Value $smtpUsername

Set-SecretLine `
    -Name "SPRING_MAIL_PASSWORD" `
    -Value $smtpPassword

Set-SecretLine `
    -Name "SPRING_MAIL_SMTP_AUTH" `
    -Value "true"

Set-SecretLine `
    -Name "SPRING_MAIL_SMTP_STARTTLS_ENABLE" `
    -Value "true"

Set-SecretLine `
    -Name "SPRING_MAIL_SMTP_STARTTLS_REQUIRED" `
    -Value "true"

Set-SecretLine `
    -Name "OTP_EMAIL_ENABLED" `
    -Value "true"

Set-SecretLine `
    -Name "OTP_EMAIL_FROM" `
    -Value $senderEmail

Set-SecretLine `
    -Name "OTP_DEMO_RECIPIENT" `
    -Value $demoRecipient

# Remove obsolete code-log settings if an older version added them.
$content =
    Get-Content -LiteralPath $SecretsPath

$content = $content |
    Where-Object {
        $_ -notmatch
            '^\$env:(OTP_LOG_PATH|EXPOSE_RESET_CODE)\s*='
    }

Set-Content `
    -LiteralPath $SecretsPath `
    -Value $content `
    -Encoding UTF8

$smtpPassword = $null
$securePassword = $null

Remove-Item `
    $StopFlag `
    -Force `
    -ErrorAction SilentlyContinue

Start-ScheduledTask `
    -TaskName $TaskName

Write-Host "Restarting EduLink GH..."

if (-not (Wait-ForHealth)) {
    Fail (
        "EduLink could not finish restarting. " +
        "Run CHECK_EDULINK_SERVER.cmd and inspect the technical logs."
    )
}

Write-Host ""
Write-Host "==============================================" -ForegroundColor Green
Write-Host " Security emails are configured." -ForegroundColor Green
Write-Host "==============================================" -ForegroundColor Green
Write-Host ""
Write-Host "Registration, password-reset and new-computer codes will now be emailed directly."
Write-Host "No security code is displayed inside the app or server command window."
Write-Host ""
Read-Host "Press Enter to close"
