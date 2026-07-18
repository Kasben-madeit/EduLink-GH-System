#requires -Version 5.1
#requires -RunAsAdministrator
<#
EduLink GH Central Server Setup
- Creates a restricted MySQL application account
- Keeps MySQL local to this server
- Builds the Spring Boot backend
- Opens only the EduLink API port
- Runs the backend continuously through Windows Task Scheduler
#>

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$PackageRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendSource = Join-Path $PackageRoot "backend"

$InstallRoot = "C:\ProgramData\EduLinkGH"
$ServerRoot = Join-Path $InstallRoot "Server"
$ToolsRoot = Join-Path $InstallRoot "tools"
$SourceRoot = Join-Path $ServerRoot "source"
$InstalledBackend = Join-Path $SourceRoot "backend"
$ConfigRoot = Join-Path $ServerRoot "config"
$LogRoot = Join-Path $ServerRoot "logs"
$UploadRoot = Join-Path $ServerRoot "uploads"
$RuntimeRoot = Join-Path $ServerRoot "runtime"

$JarPath = Join-Path $RuntimeRoot "edulinkgh-backend.jar"
$SecretsPath = Join-Path $ConfigRoot "server-secrets.ps1"
$RunnerPath = Join-Path $ServerRoot "RUN_EDULINK_SERVER.ps1"
$StopFlag = Join-Path $RuntimeRoot "stop.requested"
$PidPath = Join-Path $RuntimeRoot "server.pid"
$ResultPath = Join-Path $PackageRoot "EduLink-Central-Server-Result.txt"

$TaskName = "EduLink GH Central Server"
$ApiPort = 8088
$PublicIp = "YOUR_SERVER_IP"
$DatabaseName = "edulinkgh"
$DatabaseUser = "edulink_app"

$JavaDownloadUrl = "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse"
$MavenVersion = "3.9.16"
$MavenDownloadUrl = "https://dlcdn.apache.org/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"
$MavenFallbackUrl = "https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"

function Write-Step {
    param([string]$Text)
    Write-Host ""
    Write-Host ("==> " + $Text) -ForegroundColor Cyan
}

function Fail {
    param([string]$Message)
    Write-Host ""
    Write-Host ("ERROR: " + $Message) -ForegroundColor Red
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 1
}

function Convert-SecureToPlain {
    param([Security.SecureString]$SecureValue)

    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($SecureValue)

    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

function New-RandomSecret {
    param([int]$Length = 40)

    $characters = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789-_!@#%"
    $bytes = New-Object byte[] $Length

    $generator = [Security.Cryptography.RandomNumberGenerator]::Create()

    try {
        $generator.GetBytes($bytes)
    }
    finally {
        $generator.Dispose()
    }

    $builder = New-Object Text.StringBuilder

    foreach ($byte in $bytes) {
        [void]$builder.Append(
            $characters[$byte % $characters.Length]
        )
    }

    return $builder.ToString()
}

function Find-Java21 {
    $candidates = @()

    $command = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($command) {
        $candidates += $command.Source
    }

    $patterns = @(
        "$env:ProgramFiles\Eclipse Adoptium\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Java\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Microsoft\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Amazon Corretto\jdk21*\bin\java.exe",
        "$ToolsRoot\jdk-21\bin\java.exe"
    )

    foreach ($pattern in $patterns) {
        $candidates += Get-ChildItem -Path $pattern -File -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty FullName
    }

    foreach ($candidate in $candidates | Select-Object -Unique) {
        try {
            $versionText = & $candidate -version 2>&1 | Out-String

            if ($versionText -match 'version "21[.\-]') {
                return $candidate
            }
        }
        catch {
        }
    }

    return $null
}

function Install-PortableJava21 {
    Write-Step "Downloading one shared Java 21 copy"

    New-Item -ItemType Directory -Force -Path $ToolsRoot | Out-Null

    $zipPath = Join-Path $ToolsRoot "temurin-jdk-21.zip"
    $extractPath = Join-Path $ToolsRoot "java-extract"
    $finalPath = Join-Path $ToolsRoot "jdk-21"

    Remove-Item $zipPath -Force -ErrorAction SilentlyContinue
    Remove-Item $extractPath -Recurse -Force -ErrorAction SilentlyContinue
    Remove-Item $finalPath -Recurse -Force -ErrorAction SilentlyContinue

    Invoke-WebRequest -Uri $JavaDownloadUrl -OutFile $zipPath -UseBasicParsing
    Expand-Archive -LiteralPath $zipPath -DestinationPath $extractPath -Force

    $javaHome = Get-ChildItem -Path $extractPath -Directory |
        Where-Object { Test-Path (Join-Path $_.FullName "bin\java.exe") } |
        Select-Object -First 1

    if (-not $javaHome) {
        Fail "The Java archive did not contain a usable JDK."
    }

    Move-Item -LiteralPath $javaHome.FullName -Destination $finalPath
    Remove-Item $extractPath -Recurse -Force -ErrorAction SilentlyContinue
    Remove-Item $zipPath -Force -ErrorAction SilentlyContinue

    return (Join-Path $finalPath "bin\java.exe")
}

function Find-Maven {
    $command = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }

    $portable = Join-Path $ToolsRoot "apache-maven-$MavenVersion\bin\mvn.cmd"
    if (Test-Path $portable) {
        return $portable
    }

    return $null
}

function Install-PortableMaven {
    Write-Step "Downloading one shared Maven copy"

    New-Item -ItemType Directory -Force -Path $ToolsRoot | Out-Null

    $zipPath = Join-Path $ToolsRoot "apache-maven-$MavenVersion-bin.zip"
    $finalPath = Join-Path $ToolsRoot "apache-maven-$MavenVersion"

    Remove-Item $zipPath -Force -ErrorAction SilentlyContinue
    Remove-Item $finalPath -Recurse -Force -ErrorAction SilentlyContinue

    try {
        Invoke-WebRequest -Uri $MavenDownloadUrl -OutFile $zipPath -UseBasicParsing
    }
    catch {
        Invoke-WebRequest -Uri $MavenFallbackUrl -OutFile $zipPath -UseBasicParsing
    }

    Expand-Archive -LiteralPath $zipPath -DestinationPath $ToolsRoot -Force
    Remove-Item $zipPath -Force -ErrorAction SilentlyContinue

    $maven = Join-Path $finalPath "bin\mvn.cmd"

    if (-not (Test-Path $maven)) {
        Fail "Maven could not be prepared."
    }

    return $maven
}

function Find-MySqlClient {
    $command = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }

    $candidates = @(
        "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
        "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe",
        "C:\Program Files\MySQL\MySQL Server 9.0\bin\mysql.exe"
    )

    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }

    return $null
}

function Find-MySqlService {
    return Get-CimInstance Win32_Service |
        Where-Object {
            $_.Name -match "^MySQL|MariaDB" -or
            $_.DisplayName -match "^MySQL|MariaDB"
        } |
        Select-Object -First 1
}

function Get-MySqlConfigFile {
    param($Service)

    $pathName = [string]$Service.PathName

    if ($pathName -match '--defaults-file="([^"]+)"') {
        return $Matches[1]
    }

    $known = "C:\ProgramData\MySQL\MySQL Server 8.0\my.ini"

    if (Test-Path $known) {
        return $known
    }

    return $null
}

function Set-MySqlLocalOnly {
    param(
        [string]$ConfigPath,
        [string]$ServiceName
    )

    Write-Step "Restricting MySQL to this server"

    if (-not (Test-Path $ConfigPath)) {
        Fail "MySQL configuration file was not found."
    }

    $timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
    $backup = "$ConfigPath.edulink-backup-$timestamp"

    Copy-Item -LiteralPath $ConfigPath -Destination $backup -Force

    $lines = Get-Content -LiteralPath $ConfigPath
    $newLines = New-Object Collections.Generic.List[string]

    $insideMySqlD = $false
    $bindFound = $false
    $mysqlXBindFound = $false

    foreach ($line in $lines) {
        $trimmed = $line.Trim()

        if ($trimmed -match '^\[(.+)\]$') {
            $insideMySqlD = ($Matches[1] -ieq "mysqld")
        }

        if ($insideMySqlD -and $trimmed -match '^(bind-address|bind_address)\s*=') {
            $newLines.Add("bind-address=127.0.0.1")
            $bindFound = $true
            continue
        }

        if ($insideMySqlD -and $trimmed -match '^mysqlx-bind-address\s*=') {
            $newLines.Add("mysqlx-bind-address=127.0.0.1")
            $mysqlXBindFound = $true
            continue
        }

        $newLines.Add($line)
    }

    if (-not $bindFound -or -not $mysqlXBindFound) {
        $finalLines = New-Object Collections.Generic.List[string]
        $inserted = $false

        foreach ($line in $newLines) {
            $finalLines.Add($line)

            if (-not $inserted -and $line.Trim() -ieq "[mysqld]") {
                if (-not $bindFound) {
                    $finalLines.Add("bind-address=127.0.0.1")
                }

                if (-not $mysqlXBindFound) {
                    $finalLines.Add("mysqlx-bind-address=127.0.0.1")
                }

                $inserted = $true
            }
        }

        $newLines = $finalLines
    }

    try {
        Set-Content -LiteralPath $ConfigPath -Value $newLines -Encoding ASCII
        Restart-Service -Name $ServiceName -Force
        Start-Sleep -Seconds 5

        $service = Get-Service -Name $ServiceName
        if ($service.Status -ne "Running") {
            throw "MySQL did not return to the Running state."
        }
    }
    catch {
        Copy-Item -LiteralPath $backup -Destination $ConfigPath -Force
        Restart-Service -Name $ServiceName -Force -ErrorAction SilentlyContinue
        Fail ("MySQL security configuration failed and was restored. " + $_.Exception.Message)
    }
}

function Test-PortAvailable {
    param([int]$Port)

    $listener = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
    return ($null -eq $listener)
}

function Wait-ForHealth {
    param(
        [string]$Url,
        [int]$Seconds = 180
    )

    for ($i = 0; $i -lt $Seconds; $i++) {
        try {
            $response = Invoke-RestMethod -Uri $Url -TimeoutSec 3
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
Write-Host " EduLink GH - Central MySQL Server Setup 1.0.0" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "This will configure one shared EduLink database and backend."
Write-Host "MySQL will no longer be exposed directly to the internet." -ForegroundColor Yellow
Write-Host ""
$confirmation = Read-Host "Type SETUP to continue"

if ($confirmation -cne "SETUP") {
    Fail "Setup was cancelled."
}

if (-not (Test-Path (Join-Path $BackendSource "pom.xml"))) {
    Fail "The backend folder is missing from this setup package."
}

Write-Step "Checking MySQL"

$mysqlExe = Find-MySqlClient
$mysqlService = Find-MySqlService

if (-not $mysqlExe) {
    Fail "mysql.exe was not found."
}

if (-not $mysqlService) {
    Fail "The MySQL Windows service was not found."
}

if ($mysqlService.State -ne "Running") {
    Start-Service -Name $mysqlService.Name
    Start-Sleep -Seconds 3
}

$mysqlConfig = Get-MySqlConfigFile -Service $mysqlService

$secureRootPassword = Read-Host "Enter the MySQL root password" -AsSecureString
$rootPassword = Convert-SecureToPlain $secureRootPassword

if ([string]::IsNullOrWhiteSpace($rootPassword)) {
    Fail "The MySQL root password cannot be empty."
}

$env:MYSQL_PWD = $rootPassword

try {
    $testOutput = & $mysqlExe `
        "--user=root" `
        "--host=localhost" `
        "--batch" `
        "--skip-column-names" `
        "--execute=SELECT 1;" `
        2>&1 |
        Out-String

    if ($LASTEXITCODE -ne 0 -or $testOutput.Trim() -ne "1") {
        Fail "The MySQL root login was not accepted."
    }
}
finally {
    # The password is set again only for the account-creation step.
    $env:MYSQL_PWD = $null
}

Write-Step "Preparing the central database account"

$databasePassword = New-RandomSecret -Length 40
$jwtSecret = New-RandomSecret -Length 80

if ($DatabaseName -notmatch '^[A-Za-z0-9_]+$') {
    Fail "The database name is invalid."
}

if ($DatabaseUser -notmatch '^[A-Za-z0-9_]+$') {
    Fail "The database username is invalid."
}

$sql = @"
CREATE DATABASE IF NOT EXISTS ``$DatabaseName``
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS '$DatabaseUser'@'localhost'
  IDENTIFIED BY '$databasePassword';

ALTER USER '$DatabaseUser'@'localhost'
  IDENTIFIED BY '$databasePassword';

CREATE USER IF NOT EXISTS '$DatabaseUser'@'127.0.0.1'
  IDENTIFIED BY '$databasePassword';

ALTER USER '$DatabaseUser'@'127.0.0.1'
  IDENTIFIED BY '$databasePassword';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX,
      DROP, REFERENCES, CREATE TEMPORARY TABLES, LOCK TABLES
ON ``$DatabaseName``.*
TO '$DatabaseUser'@'localhost';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX,
      DROP, REFERENCES, CREATE TEMPORARY TABLES, LOCK TABLES
ON ``$DatabaseName``.*
TO '$DatabaseUser'@'127.0.0.1';

FLUSH PRIVILEGES;
"@

$env:MYSQL_PWD = $rootPassword

try {
    $createOutput = & $mysqlExe `
        "--user=root" `
        "--host=localhost" `
        "--execute=$sql" `
        2>&1 |
        Out-String

    if ($LASTEXITCODE -ne 0) {
        Fail ("The database account could not be created. " + $createOutput.Trim())
    }
}
finally {
    $env:MYSQL_PWD = $null
    $rootPassword = $null
    $secureRootPassword = $null
}

$env:MYSQL_PWD = $databasePassword

try {
    $appTest = & $mysqlExe `
        "--user=$DatabaseUser" `
        "--host=127.0.0.1" `
        "--database=$DatabaseName" `
        "--batch" `
        "--skip-column-names" `
        "--execute=SELECT 1;" `
        2>&1 |
        Out-String

    if ($LASTEXITCODE -ne 0 -or $appTest.Trim() -ne "1") {
        Fail "The new EduLink database account failed its login test."
    }
}
finally {
    $env:MYSQL_PWD = $null
}

Set-MySqlLocalOnly -ConfigPath $mysqlConfig -ServiceName $mysqlService.Name

Write-Step "Configuring Windows Firewall"

Get-NetFirewallRule -DisplayName "Port 3306" -ErrorAction SilentlyContinue |
    Disable-NetFirewallRule -ErrorAction SilentlyContinue

Get-NetFirewallRule -DisplayName "Port 33060" -ErrorAction SilentlyContinue |
    Disable-NetFirewallRule -ErrorAction SilentlyContinue

Get-NetFirewallRule -DisplayName "EduLink - Block Public MySQL 3306" -ErrorAction SilentlyContinue |
    Remove-NetFirewallRule

Get-NetFirewallRule -DisplayName "EduLink - Block Public MySQL 33060" -ErrorAction SilentlyContinue |
    Remove-NetFirewallRule

New-NetFirewallRule `
    -DisplayName "EduLink - Block Public MySQL 3306" `
    -Direction Inbound `
    -Action Block `
    -Protocol TCP `
    -LocalPort 3306 `
    -Profile Any |
    Out-Null

New-NetFirewallRule `
    -DisplayName "EduLink - Block Public MySQL 33060" `
    -Direction Inbound `
    -Action Block `
    -Protocol TCP `
    -LocalPort 33060 `
    -Profile Any |
    Out-Null

Get-NetFirewallRule -DisplayName "EduLink GH API 8088" -ErrorAction SilentlyContinue |
    Remove-NetFirewallRule

New-NetFirewallRule `
    -DisplayName "EduLink GH API 8088" `
    -Direction Inbound `
    -Action Allow `
    -Protocol TCP `
    -LocalPort $ApiPort `
    -Profile Any |
    Out-Null

Write-Step "Preparing shared Java and Maven tools"

New-Item -ItemType Directory -Force -Path @(
    $InstallRoot,
    $ServerRoot,
    $ToolsRoot,
    $SourceRoot,
    $ConfigRoot,
    $LogRoot,
    $UploadRoot,
    $RuntimeRoot
) | Out-Null

$javaExe = Find-Java21
if (-not $javaExe) {
    $javaExe = Install-PortableJava21
}

$mavenCmd = Find-Maven
if (-not $mavenCmd) {
    $mavenCmd = Install-PortableMaven
}

$javaHome = Split-Path -Parent (Split-Path -Parent $javaExe)
$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$env:Path"

Write-Step "Copying and building the EduLink backend"

if (Test-Path $InstalledBackend) {
    Remove-Item $InstalledBackend -Recurse -Force
}

Copy-Item -Path $BackendSource -Destination $InstalledBackend -Recurse -Force

$buildLog = Join-Path $LogRoot "build.log"

& $mavenCmd `
    "-f" (Join-Path $InstalledBackend "pom.xml") `
    "-DskipTests" `
    "clean" `
    "package" `
    *> $buildLog

if ($LASTEXITCODE -ne 0) {
    Start-Process notepad.exe $buildLog
    Fail "The backend build failed. The build log has been opened."
}

$builtJar = Get-ChildItem `
    -Path (Join-Path $InstalledBackend "target") `
    -Filter "*.jar" `
    -File |
    Where-Object { $_.Name -notmatch "\.original$" } |
    Select-Object -First 1

if (-not $builtJar) {
    Fail "The backend JAR was not produced."
}

Copy-Item -LiteralPath $builtJar.FullName -Destination $JarPath -Force

Write-Step "Saving protected server configuration"

$dbUrl = "jdbc:mysql://127.0.0.1:3306/$DatabaseName" +
    "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=utf8"

$escapedUploadRoot = $UploadRoot.Replace("'", "''")
$escapedJavaExe = $javaExe.Replace("'", "''")
$escapedJarPath = $JarPath.Replace("'", "''")
$escapedStopFlag = $StopFlag.Replace("'", "''")
$escapedPidPath = $PidPath.Replace("'", "''")
$escapedLogRoot = $LogRoot.Replace("'", "''")

$secretFileContent = @"
`$env:SERVER_PORT = '$ApiPort'
`$env:DB_URL = '$dbUrl'
`$env:DB_USERNAME = '$DatabaseUser'
`$env:DB_PASSWORD = '$databasePassword'
`$env:JWT_SECRET = '$jwtSecret'
`$env:JWT_EXPIRATION_MS = '86400000'
`$env:APP_SEED_ENABLED = 'true'
`$env:APP_ADMIN_PASSWORD = 'CHANGE_ME_ADMIN_PASSWORD'
`$env:APP_DEMO_PASSWORD = 'CHANGE_ME_DEMO_PASSWORD'
`$env:UPLOAD_ROOT = '$escapedUploadRoot'
"@

Set-Content -LiteralPath $SecretsPath -Value $secretFileContent -Encoding UTF8

& icacls.exe $ConfigRoot /inheritance:r | Out-Null
& icacls.exe $ConfigRoot /grant:r "*S-1-5-18:(OI)(CI)F" "*S-1-5-32-544:(OI)(CI)F" | Out-Null

$runnerContent = @"
`$ErrorActionPreference = 'Stop'

`$ServerRoot = 'C:\ProgramData\EduLinkGH\Server'
`$SecretsPath = Join-Path `$ServerRoot 'config\server-secrets.ps1'
`$JarPath = Join-Path `$ServerRoot 'runtime\edulinkgh-backend.jar'
`$StopFlag = Join-Path `$ServerRoot 'runtime\stop.requested'
`$LogRoot = Join-Path `$ServerRoot 'logs'
`$CombinedLog = Join-Path `$LogRoot 'server-combined.log'
`$RunnerErrorLog = Join-Path `$LogRoot 'runner-error.log'

New-Item -ItemType Directory -Force -Path `$LogRoot | Out-Null
Remove-Item `$StopFlag -Force -ErrorAction SilentlyContinue
Set-Location `$ServerRoot

while (-not (Test-Path `$StopFlag)) {
    try {
        if (-not (Test-Path `$SecretsPath)) {
            throw "The protected server configuration is missing."
        }

        if (-not (Test-Path `$JarPath)) {
            throw "The EduLink backend JAR is missing."
        }

        . `$SecretsPath

        `$JavaExe = 'C:\ProgramData\EduLinkGH\tools\jdk-21\bin\java.exe'

        if (-not (Test-Path `$JavaExe)) {
            `$javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue

            if (`$javaCommand) {
                `$JavaExe = `$javaCommand.Source
            }
        }

        if (-not (Test-Path `$JavaExe)) {
            throw "Java 21 could not be found by the server task."
        }

        `$timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        Add-Content -LiteralPath `$CombinedLog -Value ""
        Add-Content -LiteralPath `$CombinedLog -Value "[`$timestamp] Starting EduLink GH central backend."
        Add-Content -LiteralPath `$CombinedLog -Value "Java: `$JavaExe"
        Add-Content -LiteralPath `$CombinedLog -Value "JAR: `$JarPath"

        & `$JavaExe -jar `$JarPath 2>&1 |
            ForEach-Object {
                `$line = `$_.ToString()
                Add-Content -LiteralPath `$CombinedLog -Value `$line
            }

        `$exitCode = `$LASTEXITCODE
        `$timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        Add-Content -LiteralPath `$CombinedLog -Value "[`$timestamp] Backend exited with code `$exitCode."
    }
    catch {
        `$timestamp = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
        `$details = (`$_ | Out-String).Trim()

        Add-Content -LiteralPath `$RunnerErrorLog -Value ""
        Add-Content -LiteralPath `$RunnerErrorLog -Value "[`$timestamp] Runner failure:"
        Add-Content -LiteralPath `$RunnerErrorLog -Value `$details
    }

    if (-not (Test-Path `$StopFlag)) {
        Start-Sleep -Seconds 8
    }
}

"@


Set-Content -LiteralPath $RunnerPath -Value $runnerContent -Encoding UTF8

Write-Step "Installing the automatic Windows startup task"

Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue |
    Stop-ScheduledTask -ErrorAction SilentlyContinue

Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false -ErrorAction SilentlyContinue

if (-not (Test-PortAvailable -Port $ApiPort)) {
    $existing = Get-NetTCPConnection -State Listen -LocalPort $ApiPort -ErrorAction SilentlyContinue |
        Select-Object -First 1

    if ($existing) {
        $processName = "unknown process"

        try {
            $processName = (Get-Process -Id $existing.OwningProcess).ProcessName
        }
        catch {
        }

        Fail "Port $ApiPort is already being used by $processName. Stop that program and run setup again."
    }
}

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
    -Description "Runs the EduLink GH central Spring Boot API against the central MySQL database." `
    -Force |
    Out-Null

Remove-Item $StopFlag -Force -ErrorAction SilentlyContinue
Start-ScheduledTask -TaskName $TaskName

Write-Step "Waiting for the central API"

$healthUrl = "http://127.0.0.1:$ApiPort/api/health"

if (-not (Wait-ForHealth -Url $healthUrl -Seconds 240)) {
    $combinedLog = Join-Path $LogRoot "server-combined.log"
    $runnerError = Join-Path $LogRoot "runner-error.log"

    if (Test-Path $runnerError) {
        Start-Process notepad.exe $runnerError
    }
    elseif (Test-Path $combinedLog) {
        Start-Process notepad.exe $combinedLog
    }

    Fail "EduLink could not finish starting. The technical log has been opened."
}

$resultContent = @"
EduLink GH Central Server Setup Result
Generated: $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")

Status: RUNNING
Public API URL: http://$PublicIp`:$ApiPort/api
Local health URL: $healthUrl

Central database:
  Server: 127.0.0.1
  Port: 3306
  Database: $DatabaseName
  Application user: $DatabaseUser
  Password: stored securely on the server and not included here

Windows startup task:
  $TaskName

Server installation:
  $ServerRoot

Logs:
  $LogRoot

Security:
  MySQL is bound to 127.0.0.1 only.
  Public inbound ports 3306 and 33060 are blocked.
  Public inbound API port $ApiPort is allowed.

Use this client URL:
  http://$PublicIp`:$ApiPort/api
"@

Set-Content -LiteralPath $ResultPath -Value $resultContent -Encoding UTF8

Write-Host ""
Write-Host "================================================" -ForegroundColor Green
Write-Host " EduLink GH is ready." -ForegroundColor Green
Write-Host "================================================" -ForegroundColor Green
Write-Host ""
Write-Host "API URL:" -ForegroundColor Cyan
Write-Host "http://$PublicIp`:$ApiPort/api"
Write-Host ""
Write-Host "Result file:"
Write-Host $ResultPath
Write-Host ""
Write-Host "MySQL is now private to this server." -ForegroundColor Yellow
Write-Host "Use the Central Client package on every computer."
Write-Host ""
Read-Host "Press Enter to close"
