#requires -Version 5.1
#requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$PackageRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendSource = Join-Path $PackageRoot "backend"

$ServerRoot = "C:\ProgramData\EduLinkGH\Server"
$ToolsRoot = "C:\ProgramData\EduLinkGH\tools"
$InstalledBackend = Join-Path $ServerRoot "source\backend"
$RuntimeRoot = Join-Path $ServerRoot "runtime"
$ConfigRoot = Join-Path $ServerRoot "config"
$LogRoot = Join-Path $ServerRoot "logs"

$JarPath = Join-Path $RuntimeRoot "edulinkgh-backend.jar"
$SecretsPath = Join-Path $ConfigRoot "server-secrets.ps1"
$StopFlag = Join-Path $RuntimeRoot "stop.requested"
$TaskName = "EduLink GH Central Server"

function Fail {
    param([string]$Message)

    Write-Host ""
    Write-Host ("ERROR: " + $Message) -ForegroundColor Red
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 1
}

function Find-Java {
    $portable =
        Join-Path $ToolsRoot "jdk-21\bin\java.exe"

    if (Test-Path $portable) {
        return $portable
    }

    $command =
        Get-Command java.exe -ErrorAction SilentlyContinue

    if ($command) {
        return $command.Source
    }

    return $null
}

function Find-Maven {
    $candidates = @(
        (Join-Path $ToolsRoot "apache-maven-3.9.16\bin\mvn.cmd"),
        (Join-Path $ToolsRoot "apache-maven-3.9.9\bin\mvn.cmd")
    )

    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }

    $command =
        Get-Command mvn.cmd -ErrorAction SilentlyContinue

    if ($command) {
        return $command.Source
    }

    return $null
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
        '$env:' + $Name +
        " = '" +
        $Value.Replace("'", "''") +
        "'"

    $found = $false

    $updated = foreach ($line in $content) {
        if ($line -match $pattern) {
            $found = $true
            $replacement
        } else {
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
            $_.Name -match "^java(w)?\.exe$" -and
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
    for ($attempt = 0; $attempt -lt 180; $attempt++) {
        try {
            $response = Invoke-RestMethod `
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
Write-Host " EduLink GH Central Server Update 1.0.0" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "This keeps the current MySQL database and server credentials."
Write-Host "No MySQL password is required." -ForegroundColor Yellow
Write-Host ""

if (-not (Test-Path $SecretsPath)) {
    Fail "The existing EduLink central server configuration was not found."
}

if (-not (Test-Path (Join-Path $BackendSource "pom.xml"))) {
    Fail "The updated backend source is missing from this package."
}

$javaExe = Find-Java
$mavenCmd = Find-Maven

if (-not $javaExe) {
    Fail "Java 21 was not found."
}

if (-not $mavenCmd) {
    Fail "Maven was not found."
}

$javaHome =
    Split-Path -Parent (
        Split-Path -Parent $javaExe
    )

$env:JAVA_HOME = $javaHome
$env:Path =
    "$javaHome\bin;$env:Path"

Write-Host "Stopping the current EduLink service..."
Stop-EduLink

New-Item `
    -ItemType Directory `
    -Force `
    -Path $LogRoot |
    Out-Null

New-Item `
    -ItemType Directory `
    -Force `
    -Path (Join-Path $ServerRoot "updates") |
    Out-Null

$backupJar =
    Join-Path $RuntimeRoot (
        "edulinkgh-backend-" +
        (Get-Date -Format "yyyyMMdd-HHmmss") +
        ".jar.backup"
    )

if (Test-Path $JarPath) {
    Copy-Item `
        -LiteralPath $JarPath `
        -Destination $backupJar `
        -Force
}

if (Test-Path $InstalledBackend) {
    Remove-Item `
        -LiteralPath $InstalledBackend `
        -Recurse `
        -Force
}

Copy-Item `
    -Path $BackendSource `
    -Destination $InstalledBackend `
    -Recurse `
    -Force

$buildLog =
    Join-Path $LogRoot "update-build.log"

Write-Host "Building the updated EduLink service..."

& $mavenCmd `
    "-f" (Join-Path $InstalledBackend "pom.xml") `
    "-DskipTests" `
    "clean" `
    "package" `
    *> $buildLog

if ($LASTEXITCODE -ne 0) {
    Start-Process notepad.exe $buildLog
    Fail "The update could not be built. The technical log has been opened."
}

$builtJar = Get-ChildItem `
    -Path (Join-Path $InstalledBackend "target") `
    -Filter "*.jar" `
    -File |
    Where-Object {
        $_.Name -notmatch "\.original$"
    } |
    Select-Object -First 1

if (-not $builtJar) {
    Fail "The updated backend file was not produced."
}

Copy-Item `
    -LiteralPath $builtJar.FullName `
    -Destination $JarPath `
    -Force

$secretContent =
    Get-Content -LiteralPath $SecretsPath

$secretContent = $secretContent |
    Where-Object {
        $_ -notmatch
            '^\$env:(OTP_LOG_PATH|EXPOSE_RESET_CODE)\s*='
    }

Set-Content `
    -LiteralPath $SecretsPath `
    -Value $secretContent `
    -Encoding UTF8

Remove-Item `
    $StopFlag `
    -Force `
    -ErrorAction SilentlyContinue

Start-ScheduledTask `
    -TaskName $TaskName

Write-Host "Starting the updated EduLink service..."

if (-not (Wait-ForHealth)) {
    $combinedLog =
        Join-Path $LogRoot "server-combined.log"

    if (Test-Path $combinedLog) {
        Start-Process notepad.exe $combinedLog
    }

    Fail "EduLink could not finish starting. The technical log has been opened."
}

Write-Host ""
Write-Host "==============================================" -ForegroundColor Green
Write-Host " EduLink GH 1.0.0 is ready." -ForegroundColor Green
Write-Host "==============================================" -ForegroundColor Green
Write-Host ""
Write-Host "Security codes are delivered by email."
Write-Host "Run CONFIGURE_OTP_EMAIL.cmd after this update if email is not configured yet."
Write-Host ""
Read-Host "Press Enter to close"
