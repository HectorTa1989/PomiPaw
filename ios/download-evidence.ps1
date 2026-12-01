param(
    [Parameter(Mandatory = $true)]
    [string]$RunId,
    [ValidateSet('simulator', 'physical')]
    [string]$Source = 'simulator'
)

$ErrorActionPreference = 'Stop'
$artifact = if ($Source -eq 'physical') { 'ios-physical-iphone-evidence' } else { 'ios-simulator-evidence' }
$root = Split-Path -Parent $PSScriptRoot
$destination = if ($Source -eq 'physical') { Join-Path $PSScriptRoot 'screenshots\physical-iphone' } else { Join-Path $PSScriptRoot 'screenshots\simulator' }
$demo = Join-Path $PSScriptRoot 'demo\simulator'

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw 'GitHub CLI is required. Install it, run gh auth login, then rerun this command.'
}

New-Item -ItemType Directory -Force -Path $destination, $demo | Out-Null
gh run download $RunId --repo HectorTa1989/PomiPaw --name $artifact --dir $destination

if ($Source -eq 'simulator') {
    Get-ChildItem -Path $destination -Recurse -Filter '*.mp4' | ForEach-Object {
        Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $demo $_.Name) -Force
    }
}

Write-Host "Downloaded $artifact to $destination"
if ($Source -eq 'simulator') { Write-Host "Demo MP4 files copied to $demo" }
