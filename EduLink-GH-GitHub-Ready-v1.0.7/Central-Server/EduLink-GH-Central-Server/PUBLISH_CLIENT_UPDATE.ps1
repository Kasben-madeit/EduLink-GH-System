#requires -Version 5.1
#requires -RunAsAdministrator

$ErrorActionPreference = "Stop"

$ServerRoot = "C:\ProgramData\EduLinkGH\Server"
$UpdateRoot = Join-Path $ServerRoot "updates"
$MetadataPath = Join-Path $UpdateRoot "client-update.json"

function Fail {
    param([string]$Message)

    Write-Host ""
    Write-Host ("ERROR: " + $Message) -ForegroundColor Red
    Write-Host ""
    Read-Host "Press Enter to close"
    exit 1
}

Clear-Host
Write-Host ""
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host "    EduLink GH Client Update Publisher" -ForegroundColor Cyan
Write-Host "==============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "This publishes a client ZIP to all EduLink GH welcome screens."
Write-Host "It does not modify the database, email configuration or accounts."
Write-Host ""

$ZipPath = Read-Host "Paste the full path of the new client ZIP"
$ZipPath = $ZipPath.Trim().Trim('"')

if (-not (Test-Path -LiteralPath $ZipPath -PathType Leaf)) {
    Fail "The selected ZIP file was not found."
}

if ([IO.Path]::GetExtension($ZipPath) -ne ".zip") {
    Fail "The selected file must be a ZIP package."
}

$Version = Read-Host "Enter the client build version (example: 1.0.6)"
$Version = $Version.Trim()

if ($Version -notmatch '^\d+(\.\d+){1,3}$') {
    Fail "Use a numeric version such as 1.0.6."
}

$Title = Read-Host "Update title [EduLink GH Update]"
if ([string]::IsNullOrWhiteSpace($Title)) {
    $Title = "EduLink GH Update"
}

$Notes = Read-Host "Short update note"
if ([string]::IsNullOrWhiteSpace($Notes)) {
    $Notes = "A newer EduLink GH client is available."
}

New-Item `
    -ItemType Directory `
    -Force `
    -Path $UpdateRoot |
    Out-Null

$DestinationName =
    "EduLink-GH-Client-v" +
    $Version +
    ".zip"

$Destination =
    Join-Path $UpdateRoot $DestinationName

Copy-Item `
    -LiteralPath $ZipPath `
    -Destination $Destination `
    -Force

$Hash =
    (Get-FileHash `
        -LiteralPath $Destination `
        -Algorithm SHA256
    ).Hash.ToLowerInvariant()

$Metadata = [ordered]@{
    version = $Version
    title = $Title.Trim()
    notes = $Notes.Trim()
    fileName = $DestinationName
    sha256 = $Hash
    publishedAt = (
        Get-Date
    ).ToUniversalTime().ToString("o")
}

$Metadata |
    ConvertTo-Json -Depth 4 |
    Set-Content `
        -LiteralPath $MetadataPath `
        -Encoding UTF8

Write-Host ""
Write-Host "==============================================" -ForegroundColor Green
Write-Host " Client update published successfully." -ForegroundColor Green
Write-Host "==============================================" -ForegroundColor Green
Write-Host ""
Write-Host ("Version: " + $Version)
Write-Host ("Package: " + $Destination)
Write-Host ("SHA-256: " + $Hash)
Write-Host ""
Write-Host "Clients with the update-check feature will see it on the welcome page."
Write-Host ""
Read-Host "Press Enter to close"
