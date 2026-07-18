param(
    [Parameter(Mandatory = $true)]
    [string]$ProjectRoot
)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$ToolsRoot =
    Join-Path $env:LOCALAPPDATA "EduLinkGH\tools"

$RuntimeFile =
    Join-Path $ToolsRoot "runtime-env.cmd"

$LogFile =
    Join-Path $ToolsRoot "tool-setup.log"

$JavaHomeFile =
    Join-Path $ToolsRoot "java_home.txt"

$PortableJavaHome =
    Join-Path $ToolsRoot "jdk-21"

$MavenVersion = "3.9.16"

$PortableMavenHome =
    Join-Path $ToolsRoot (
        "apache-maven-" + $MavenVersion
    )

$JavaDownloadUrl =
    "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse"

$MavenDownloadUrl =
    "https://dlcdn.apache.org/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"

$MavenFallbackUrl =
    "https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"

New-Item `
    -ItemType Directory `
    -Force `
    -Path $ToolsRoot |
    Out-Null

Set-Content `
    -LiteralPath $LogFile `
    -Value (
        "EduLink GH shared tools setup" +
        [Environment]::NewLine +
        "Started: " +
        (Get-Date -Format "yyyy-MM-dd HH:mm:ss")
    ) `
    -Encoding UTF8

function Write-Log {
    param([string]$Message)

    Add-Content `
        -LiteralPath $LogFile `
        -Value (
            "[" +
            (Get-Date -Format "HH:mm:ss") +
            "] " +
            $Message
        )

    Write-Host $Message
}

function Invoke-NativeCapture {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Executable,

        [string[]]$Arguments = @()
    )

    $stdoutPath =
        Join-Path $env:TEMP (
            "edulink-native-out-" +
            [Guid]::NewGuid().ToString("N") +
            ".txt"
        )

    $stderrPath =
        Join-Path $env:TEMP (
            "edulink-native-err-" +
            [Guid]::NewGuid().ToString("N") +
            ".txt"
        )

    try {
        $process =
            Start-Process `
                -FilePath $Executable `
                -ArgumentList $Arguments `
                -NoNewWindow `
                -Wait `
                -PassThru `
                -RedirectStandardOutput $stdoutPath `
                -RedirectStandardError $stderrPath

        $stdout =
            if (Test-Path -LiteralPath $stdoutPath) {
                Get-Content `
                    -LiteralPath $stdoutPath `
                    -Raw `
                    -ErrorAction SilentlyContinue
            }
            else {
                ""
            }

        $stderr =
            if (Test-Path -LiteralPath $stderrPath) {
                Get-Content `
                    -LiteralPath $stderrPath `
                    -Raw `
                    -ErrorAction SilentlyContinue
            }
            else {
                ""
            }

        return [PSCustomObject]@{
            ExitCode = $process.ExitCode
            Output = (
                ($stdout + [Environment]::NewLine + $stderr).Trim()
            )
        }
    }
    finally {
        Remove-Item `
            -LiteralPath $stdoutPath `
            -Force `
            -ErrorAction SilentlyContinue

        Remove-Item `
            -LiteralPath $stderrPath `
            -Force `
            -ErrorAction SilentlyContinue
    }
}

function Resolve-JdkHome {
    param([string]$JavaExecutable)

    if (
        [string]::IsNullOrWhiteSpace(
            $JavaExecutable
        ) -or
        -not (Test-Path -LiteralPath $JavaExecutable)
    ) {
        return $null
    }

    try {
        $resolvedJavaPath =
            (Resolve-Path -LiteralPath $JavaExecutable).Path

        $jdkBinFolder =
            Split-Path -Parent $resolvedJavaPath

        $jdkHome =
            Split-Path -Parent $jdkBinFolder
    }
    catch {
        return $null
    }

    $javaPath =
        Join-Path $jdkHome "bin\java.exe"

    $javacPath =
        Join-Path $jdkHome "bin\javac.exe"

    if (
        -not (Test-Path -LiteralPath $javaPath) -or
        -not (Test-Path -LiteralPath $javacPath)
    ) {
        return $null
    }

    try {
        $javaResult =
            Invoke-NativeCapture `
                -Executable $javaPath `
                -Arguments @("-version")

        Add-Content `
            -LiteralPath $LogFile `
            -Value (
                "[Java verification] " +
                $javaPath +
                [Environment]::NewLine +
                $javaResult.Output
            )

        if ($javaResult.ExitCode -ne 0) {
            return $null
        }

        $versionMatch = [Regex]::Match(
            $javaResult.Output,
            'version\s+"([0-9]+)'
        )

        if (-not $versionMatch.Success) {
            $versionMatch = [Regex]::Match(
                $javaResult.Output,
                '(?m)^(?:openjdk|java)\s+([0-9]+)'
            )
        }

        if (
            -not $versionMatch.Success -or
            [int]$versionMatch.Groups[1].Value -lt 21
        ) {
            return $null
        }

        $javacResult =
            Invoke-NativeCapture `
                -Executable $javacPath `
                -Arguments @("-version")

        Add-Content `
            -LiteralPath $LogFile `
            -Value (
                "[Javac verification] " +
                $javacPath +
                [Environment]::NewLine +
                $javacResult.Output
            )

        if ($javacResult.ExitCode -ne 0) {
            return $null
        }

        return $jdkHome
    }
    catch {
        Add-Content `
            -LiteralPath $LogFile `
            -Value (
                "[Java verification error] " +
                $_.Exception.Message
            )

        return $null
    }
}

function Find-Jdk21 {
    $candidates =
        New-Object Collections.Generic.List[string]

    if (Test-Path $JavaHomeFile) {
        $savedHome =
            Get-Content `
                -LiteralPath $JavaHomeFile `
                -ErrorAction SilentlyContinue |
            Select-Object -First 1

        if ($savedHome) {
            $candidates.Add(
                (Join-Path $savedHome "bin\java.exe")
            )
        }
    }

    if ($env:JAVA_HOME) {
        $candidates.Add(
            (Join-Path $env:JAVA_HOME "bin\java.exe")
        )
    }

    Get-Command java.exe -All -ErrorAction SilentlyContinue |
        ForEach-Object {
            $candidates.Add($_.Source)
        }

    $commonPatterns = @(
        "$env:ProgramFiles\Eclipse Adoptium\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Java\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Microsoft\jdk-21*\bin\java.exe",
        "$env:ProgramFiles\Amazon Corretto\jdk21*\bin\java.exe",
        "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21*\bin\java.exe",
        "$env:USERPROFILE\.jdks\*\bin\java.exe",
        "$PortableJavaHome\bin\java.exe"
    )

    foreach ($pattern in $commonPatterns) {
        Get-ChildItem `
            -Path $pattern `
            -File `
            -ErrorAction SilentlyContinue |
            ForEach-Object {
                $candidates.Add($_.FullName)
            }
    }

    $registryRoots = @(
        "HKLM:\SOFTWARE\JavaSoft\JDK",
        "HKLM:\SOFTWARE\JavaSoft\Java Development Kit",
        "HKLM:\SOFTWARE\WOW6432Node\JavaSoft\JDK",
        "HKLM:\SOFTWARE\WOW6432Node\JavaSoft\Java Development Kit"
    )

    foreach ($root in $registryRoots) {
        Get-ChildItem `
            -Path $root `
            -ErrorAction SilentlyContinue |
            ForEach-Object {
                $registryJdkHome = (
                    Get-ItemProperty `
                        -LiteralPath $_.PSPath `
                        -ErrorAction SilentlyContinue
                ).JavaHome

                if ($registryJdkHome) {
                    $candidates.Add(
                        (Join-Path $registryJdkHome "bin\java.exe")
                    )
                }
            }
    }

    foreach (
        $candidate in
        $candidates |
            Select-Object -Unique
    ) {
        $resolved =
            Resolve-JdkHome $candidate

        if ($resolved) {
            return $resolved
        }
    }

    return $null
}

function Find-OldPortableJdk {
    $parent =
        Split-Path -Parent $ProjectRoot

    if (-not (Test-Path $parent)) {
        return $null
    }

    Write-Log (
        "Checking earlier EduLink folders for a reusable Java copy..."
    )

    $candidateFolders = @()

    try {
        $candidateFolders =
            Get-ChildItem `
                -LiteralPath $parent `
                -Directory `
                -ErrorAction SilentlyContinue |
            Where-Object {
                $_.FullName -ne $ProjectRoot
            } |
            Select-Object -First 80
    }
    catch {
        return $null
    }

    foreach ($folder in $candidateFolders) {
        $patterns = @(
            (Join-Path $folder.FullName ".tools\jdk-21\bin\java.exe"),
            (Join-Path $folder.FullName ".tools\jdk*\bin\java.exe"),
            (Join-Path $folder.FullName "tools\jdk-21\bin\java.exe"),
            (Join-Path $folder.FullName "tools\jdk*\bin\java.exe"),
            (Join-Path $folder.FullName "jdk-21\bin\java.exe"),
            (Join-Path $folder.FullName "jdk*\bin\java.exe")
        )

        foreach ($pattern in $patterns) {
            Get-ChildItem `
                -Path $pattern `
                -File `
                -ErrorAction SilentlyContinue |
            ForEach-Object {
                $resolved =
                    Resolve-JdkHome $_.FullName

                if ($resolved) {
                    return $resolved
                }
            }
        }
    }

    return $null
}


function Download-FileWithProgress {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Url,

        [Parameter(Mandatory = $true)]
        [string]$Destination,

        [Parameter(Mandatory = $true)]
        [string]$Description
    )

    Write-Host ""
    Write-Host $Description -ForegroundColor Cyan
    Write-Host "A progress indicator should appear below." -ForegroundColor DarkGray
    Write-Host "Large Java downloads may take several minutes on a slow connection." -ForegroundColor DarkGray
    Write-Host ""

    $curl =
        Get-Command curl.exe `
            -ErrorAction SilentlyContinue

    if ($curl) {
        Write-Log "Using Windows curl with retries and resume support."

        & $curl.Source `
            -L `
            --fail `
            --retry 5 `
            --retry-delay 5 `
            --connect-timeout 30 `
            --max-time 1800 `
            --continue-at - `
            --progress-bar `
            --output $Destination `
            $Url

        if ($LASTEXITCODE -eq 0 -and (Test-Path $Destination)) {
            return
        }

        Write-Log "curl could not finish the download. Trying Windows BITS."
    }

    try {
        Import-Module BitsTransfer -ErrorAction Stop

        Start-BitsTransfer `
            -Source $Url `
            -Destination $Destination `
            -DisplayName $Description `
            -Description "EduLink GH shared tools download" `
            -ErrorAction Stop

        if (Test-Path $Destination) {
            return
        }
    }
    catch {
        Write-Log (
            "BITS could not finish the download: " +
            $_.Exception.Message
        )
    }

    Write-Log "Trying the PowerShell web downloader."

    Invoke-WebRequest `
        -Uri $Url `
        -OutFile $Destination `
        -UseBasicParsing `
        -TimeoutSec 1800

    if (-not (Test-Path $Destination)) {
        throw "The download did not create the expected file."
    }
}

function Install-PortableJdk {
    Write-Log (
        "No valid Java 21 JDK was found."
    )

    $zipPath =
        Join-Path $ToolsRoot "temurin-jdk-21.zip"

    $extractPath =
        Join-Path $ToolsRoot "java-extract"

    if (
        (Test-Path -LiteralPath (
            Join-Path $PortableJavaHome "bin\java.exe"
        )) -and
        (Test-Path -LiteralPath (
            Join-Path $PortableJavaHome "bin\javac.exe"
        ))
    ) {
        Write-Log (
            "A previously downloaded Java copy was found. Verifying it again..."
        )

        Get-ChildItem `
            -LiteralPath $PortableJavaHome `
            -File `
            -Recurse `
            -ErrorAction SilentlyContinue |
        Unblock-File `
            -ErrorAction SilentlyContinue

        $recovered =
            Resolve-JdkHome (
                Join-Path $PortableJavaHome "bin\java.exe"
            )

        if ($recovered) {
            Write-Log (
                "The existing shared Java copy is valid."
            )

            return $recovered
        }

        Write-Log (
            "The existing shared Java copy is incomplete and will be replaced."
        )
    }

    Remove-Item `
        -LiteralPath $extractPath `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue

    Remove-Item `
        -LiteralPath $PortableJavaHome `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue

    Download-FileWithProgress `
        -Url $JavaDownloadUrl `
        -Destination $zipPath `
        -Description "Downloading the shared Java 21 JDK"

    $downloadedFile =
        Get-Item `
            -LiteralPath $zipPath `
            -ErrorAction Stop

    Write-Log (
        "Downloaded Java archive size: " +
        [Math]::Round(
            $downloadedFile.Length / 1MB,
            1
        ) +
        " MB"
    )

    if ($downloadedFile.Length -lt 50000000) {
        throw (
            "The Java download was incomplete. " +
            "Check the internet connection and run EduLink again."
        )
    }

    Write-Log "Java download completed. Extracting it now..."

    Expand-Archive `
        -LiteralPath $zipPath `
        -DestinationPath $extractPath `
        -Force

    $jdkFolder =
        Get-ChildItem `
            -Path $extractPath `
            -Directory `
            -Recurse `
            -ErrorAction SilentlyContinue |
        Where-Object {
            (Test-Path (
                Join-Path $_.FullName "bin\java.exe"
            )) -and
            (Test-Path (
                Join-Path $_.FullName "bin\javac.exe"
            ))
        } |
        Select-Object -First 1

    if (-not $jdkFolder) {
        throw (
            "The downloaded Java archive did not contain a complete JDK."
        )
    }

    New-Item `
        -ItemType Directory `
        -Force `
        -Path $PortableJavaHome |
        Out-Null

    Copy-Item `
        -Path (
            Join-Path $jdkFolder.FullName "*"
        ) `
        -Destination $PortableJavaHome `
        -Recurse `
        -Force

    Get-ChildItem `
        -LiteralPath $PortableJavaHome `
        -File `
        -Recurse `
        -ErrorAction SilentlyContinue |
    Unblock-File `
        -ErrorAction SilentlyContinue

    Remove-Item `
        -LiteralPath $extractPath `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue

    Remove-Item `
        -LiteralPath $zipPath `
        -Force `
        -ErrorAction SilentlyContinue

    if (
        -not (Test-Path -LiteralPath (
            Join-Path $PortableJavaHome "bin\java.exe"
        )) -or
        -not (Test-Path -LiteralPath (
            Join-Path $PortableJavaHome "bin\javac.exe"
        ))
    ) {
        throw (
            "Java files were extracted, but java.exe or javac.exe is missing."
        )
    }

    Write-Log (
        "Java files were installed. Running the final verification..."
    )

    $resolved =
        Resolve-JdkHome (
            Join-Path $PortableJavaHome "bin\java.exe"
        )

    if (-not $resolved) {
        $verificationLog =
            Join-Path $ToolsRoot "java-verification.txt"

        $javaDiagnostic =
            Invoke-NativeCapture `
                -Executable (
                    Join-Path $PortableJavaHome "bin\java.exe"
                ) `
                -Arguments @("-version")

        $javacDiagnostic =
            Invoke-NativeCapture `
                -Executable (
                    Join-Path $PortableJavaHome "bin\javac.exe"
                ) `
                -Arguments @("-version")

        @(
            "JAVA:"
            $javaDiagnostic.Output
            ("Exit code: " + $javaDiagnostic.ExitCode)
            ""
            "JAVAC:"
            $javacDiagnostic.Output
            ("Exit code: " + $javacDiagnostic.ExitCode)
        ) |
        Set-Content `
            -LiteralPath $verificationLog `
            -Encoding UTF8

        throw (
            "Java was installed but Windows could not start it. " +
            "The detailed result was saved to: " +
            $verificationLog
        )
    }

    Write-Log "Shared Java 21 was installed successfully."

    return $resolved
}

function Find-Maven {
    $command =
        Get-Command mvn.cmd `
            -ErrorAction SilentlyContinue

    if ($command) {
        return $command.Source
    }

    $sharedCandidates = @(
        (Join-Path $PortableMavenHome "bin\mvn.cmd"),
        (Join-Path $ToolsRoot "apache-maven-3.9.9\bin\mvn.cmd")
    )

    foreach ($candidate in $sharedCandidates) {
        if (Test-Path -LiteralPath $candidate) {
            return $candidate
        }
    }

    return $null
}

function Find-OldPortableMaven {
    $parent =
        Split-Path -Parent $ProjectRoot

    if (-not (Test-Path $parent)) {
        return $null
    }

    Write-Log (
        "Checking earlier EduLink folders for a reusable Maven copy..."
    )

    $candidateFolders = @()

    try {
        $candidateFolders =
            Get-ChildItem `
                -LiteralPath $parent `
                -Directory `
                -ErrorAction SilentlyContinue |
            Where-Object {
                $_.FullName -ne $ProjectRoot
            } |
            Select-Object -First 80
    }
    catch {
        return $null
    }

    foreach ($folder in $candidateFolders) {
        $patterns = @(
            (Join-Path $folder.FullName ".tools\apache-maven-*\bin\mvn.cmd"),
            (Join-Path $folder.FullName "tools\apache-maven-*\bin\mvn.cmd"),
            (Join-Path $folder.FullName "apache-maven-*\bin\mvn.cmd")
        )

        foreach ($pattern in $patterns) {
            $match =
                Get-ChildItem `
                    -Path $pattern `
                    -File `
                    -ErrorAction SilentlyContinue |
                Select-Object -First 1

            if ($match) {
                return $match.FullName
            }
        }
    }

    return $null
}


function Install-PortableMaven {
    Write-Log (
        "Maven was not found."
    )

    $zipPath =
        Join-Path $ToolsRoot (
            "apache-maven-" +
            $MavenVersion +
            "-bin.zip"
        )

    Remove-Item `
        -LiteralPath $PortableMavenHome `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue

    try {
        Download-FileWithProgress `
            -Url $MavenDownloadUrl `
            -Destination $zipPath `
            -Description "Downloading the shared Maven tools"
    }
    catch {
        Remove-Item `
            -LiteralPath $zipPath `
            -Force `
            -ErrorAction SilentlyContinue

        Download-FileWithProgress `
            -Url $MavenFallbackUrl `
            -Destination $zipPath `
            -Description "Downloading Maven from the fallback server"
    }

    Expand-Archive `
        -LiteralPath $zipPath `
        -DestinationPath $ToolsRoot `
        -Force

    Remove-Item `
        -LiteralPath $zipPath `
        -Force `
        -ErrorAction SilentlyContinue

    $maven =
        Join-Path $PortableMavenHome "bin\mvn.cmd"

    if (-not (Test-Path -LiteralPath $maven)) {
        throw (
            "The shared Maven installation could not be verified."
        )
    }

    return $maven
}

try {
    Write-Log "Preparing Java..."

    $javaHome = Find-Jdk21

    if (-not $javaHome) {
        $oldJava = Find-OldPortableJdk

        if ($oldJava) {
            Write-Log (
                "Reusing Java from an earlier EduLink folder."
            )

            $javaHome = $oldJava
        }
    }

    if (-not $javaHome) {
        $javaHome = Install-PortableJdk
    }

    Set-Content `
        -LiteralPath $JavaHomeFile `
        -Value $javaHome `
        -Encoding ASCII

    Write-Log (
        "Java ready: " + $javaHome
    )

    Write-Log "Preparing Maven..."

    $maven = Find-Maven

    if (-not $maven) {
        $maven = Find-OldPortableMaven
    }

    if (-not $maven) {
        $maven = Install-PortableMaven
    }

    if (-not (Test-Path -LiteralPath $maven)) {
        throw "Maven could not be verified."
    }

    Write-Log (
        "Maven ready: " + $maven
    )

    $runtimeLines = @(
        '@echo off',
        ('set "JAVA_HOME=' + $javaHome + '"'),
        ('set "MVN_CMD=' + $maven + '"'),
        'set "PATH=%JAVA_HOME%\bin;%PATH%"'
    )

    Set-Content `
        -LiteralPath $RuntimeFile `
        -Value $runtimeLines `
        -Encoding ASCII

    Write-Log "Shared tools are ready."
    exit 0
}
catch {
    Write-Log (
        "ERROR: " +
        $_.Exception.Message
    )

    exit 1
}
