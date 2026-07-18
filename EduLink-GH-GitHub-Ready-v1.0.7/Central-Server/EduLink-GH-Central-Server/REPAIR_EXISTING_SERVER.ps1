#requires -Version 5.1
#requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$ServerRoot = "C:\ProgramData\EduLinkGH\Server"
$ToolsRoot = "C:\ProgramData\EduLinkGH\tools"
$ConfigRoot = Join-Path $ServerRoot "config"
$RuntimeRoot = Join-Path $ServerRoot "runtime"
$LogRoot = Join-Path $ServerRoot "logs"
$RunnerPath = Join-Path $ServerRoot "RUN_EDULINK_SERVER.ps1"
$SecretsPath = Join-Path $ConfigRoot "server-secrets.ps1"
$JarPath = Join-Path $RuntimeRoot "edulinkgh-backend.jar"
$StopFlag = Join-Path $RuntimeRoot "stop.requested"
$TaskName = "EduLink GH Central Server"
$ApiPort = 8088

function Fail {
    param([string]$Message)

    Write-Host ""
    Write-Host ("ERROR: " + $Message) -ForegroundColor Red
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 1
}

function Stop-EduLinkProcesses {
    New-Item -ItemType File -Force -Path $StopFlag | Out-Null

    Stop-ScheduledTask `
        -TaskName $TaskName `
        -ErrorAction SilentlyContinue

    Get-CimInstance Win32_Process |
        Where-Object {
            $_.Name -match "^java(w)?\.exe$" -and
            $_.CommandLine -like "*edulinkgh-backend.jar*"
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
    param([int]$Seconds = 150)

    for ($i = 0; $i -lt $Seconds; $i++) {
        try {
            $result = Invoke-RestMethod `
                -Uri "http://127.0.0.1:8088/api/health" `
                -TimeoutSec 3

            if ($result.status -eq "UP") {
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
Write-Host " EduLink GH - Central Server Repair 1.0.0" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "This repairs the server startup task and keeps the existing MySQL setup."
Write-Host "No MySQL password is required." -ForegroundColor Yellow
Write-Host ""

if (-not (Test-Path $SecretsPath)) {
    Fail "The protected server configuration was not found. Run the full setup package instead."
}

if (-not (Test-Path $JarPath)) {
    Fail "The built backend was not found. Run the full setup package instead."
}

$javaExe = Join-Path $ToolsRoot "jdk-21\bin\java.exe"

if (-not (Test-Path $javaExe)) {
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue

    if (-not $javaCommand) {
        Fail "Java 21 was not found."
    }
}

Write-Host "Stopping the incomplete server task..."
Stop-EduLinkProcesses

New-Item -ItemType Directory -Force -Path $LogRoot | Out-Null

$backupFolder = Join-Path $LogRoot ("previous-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
New-Item -ItemType Directory -Force -Path $backupFolder | Out-Null

foreach ($name in @(
    "server.log",
    "server-output.log",
    "server-error.log",
    "server-combined.log",
    "runner-error.log"
)) {
    $oldFile = Join-Path $LogRoot $name

    if (Test-Path $oldFile) {
        Move-Item `
            -LiteralPath $oldFile `
            -Destination (Join-Path $backupFolder $name) `
            -Force
    }
}

$runner = @'
$ErrorActionPreference = 'Stop'

$ServerRoot = 'C:\ProgramData\EduLinkGH\Server'
$SecretsPath = Join-Path $ServerRoot 'config\server-secrets.ps1'
$JarPath = Join-Path $ServerRoot 'runtime\edulinkgh-backend.jar'
$StopFlag = Join-Path $ServerRoot 'runtime\stop.requested'
$LogRoot = Join-Path $ServerRoot 'logs'
$CombinedLog = Join-Path $LogRoot 'server-combined.log'
$RunnerErrorLog = Join-Path $LogRoot 'runner-error.log'

New-Item -ItemType Directory -Force -Path $LogRoot | Out-Null
Remove-Item $StopFlag -Force -ErrorAction SilentlyContinue
Set-Location $ServerRoot

while (-not (Test-Path $StopFlag)) {
    try {
        if (-not (Test-Path $SecretsPath)) {
            throw "The protected server configuration is missing."
        }

        if (-not (Test-Path $JarPath)) {
            throw "The EduLink backend JAR is missing."
        }

        . $SecretsPath

        $JavaExe = 'C:\ProgramData\EduLinkGH\tools\jdk-21\bin\java.exe'

        if (-not (Test-Path $JavaExe)) {
            $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue

            if ($javaCommand) {
                $JavaExe = $javaCommand.Source
            }
        }

        if (-not (Test-Path $JavaExe)) {
            throw "Java 21 could not be found by the server task."
        }

        $timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        Add-Content -LiteralPath $CombinedLog -Value ""
        Add-Content -LiteralPath $CombinedLog -Value "[$timestamp] Starting EduLink GH central backend."
        Add-Content -LiteralPath $CombinedLog -Value "Java: $JavaExe"
        Add-Content -LiteralPath $CombinedLog -Value "JAR: $JarPath"

        & $JavaExe -jar $JarPath 2>&1 |
            ForEach-Object {
                $line = $_.ToString()
                Add-Content -LiteralPath $CombinedLog -Value $line
            }

        $exitCode = $LASTEXITCODE
        $timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        Add-Content -LiteralPath $CombinedLog -Value "[$timestamp] Backend exited with code $exitCode."
    }
    catch {
        $timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        $details = ($_ | Out-String).Trim()

        Add-Content -LiteralPath $RunnerErrorLog -Value ""
        Add-Content -LiteralPath $RunnerErrorLog -Value "[$timestamp] Runner failure:"
        Add-Content -LiteralPath $RunnerErrorLog -Value $details
    }

    if (-not (Test-Path $StopFlag)) {
        Start-Sleep -Seconds 8
    }
}
'@

Set-Content `
    -LiteralPath $RunnerPath `
    -Value $runner `
    -Encoding UTF8

Write-Host "Reinstalling the automatic startup task..."

Unregister-ScheduledTask `
    -TaskName $TaskName `
    -Confirm:$false `
    -ErrorAction SilentlyContinue

$action = New-ScheduledTaskAction `
    -Execute "powershell.exe" `
    -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$RunnerPath`""

$trigger = New-ScheduledTaskTrigger -AtStartup

$principal = New-ScheduledTaskPrincipal `
    -UserId "SYSTEM" `
    -LogonType ServiceAccount `
    -RunLevel Highest

$settings = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries `
    -ExecutionTimeLimit ([TimeSpan]::Zero) `
    -RestartCount 10 `
    -RestartInterval (New-TimeSpan -Minutes 1) `
    -StartWhenAvailable

Register-ScheduledTask `
    -TaskName $TaskName `
    -Action $action `
    -Trigger $trigger `
    -Principal $principal `
    -Settings $settings `
    -Description "Runs the EduLink GH central application service." `
    -Force |
    Out-Null

Get-NetFirewallRule `
    -DisplayName "EduLink GH API 8088" `
    -ErrorAction SilentlyContinue |
    Remove-NetFirewallRule

New-NetFirewallRule `
    -DisplayName "EduLink GH API 8088" `
    -Direction Inbound `
    -Action Allow `
    -Protocol TCP `
    -LocalPort $ApiPort `
    -Profile Any |
    Out-Null

Remove-Item $StopFlag -Force -ErrorAction SilentlyContinue
Start-ScheduledTask -TaskName $TaskName

Write-Host "Starting EduLink GH..."
Write-Host ""

if (Wait-ForHealth) {
    Write-Host "==============================================" -ForegroundColor Green
    Write-Host " EduLink GH is ready." -ForegroundColor Green
    Write-Host "==============================================" -ForegroundColor Green
    Write-Host ""
    Write-Host "You may now open the Central Client on another computer."
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 0
}

$runnerError = Join-Path $LogRoot "runner-error.log"
$combinedLog = Join-Path $LogRoot "server-combined.log"

Write-Host ""
Write-Host "EduLink still could not start." -ForegroundColor Red
Write-Host ""

if (Test-Path $runnerError) {
    Write-Host "Opening the runner error log..."
    Start-Process notepad.exe $runnerError
}
elseif (Test-Path $combinedLog) {
    Write-Host "Opening the backend log..."
    Start-Process notepad.exe $combinedLog
}
else {
    Write-Host "No startup log was produced."
}

Write-Host ""
Write-Host "Upload server-combined.log and runner-error.log if present."
Write-Host ""
Read-Host "Press Enter to close"
