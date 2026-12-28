param(
    [string]$Gradle = (Join-Path $PSScriptRoot 'gradlew.bat'),
    [string]$OfflineRepo,
    [switch]$Offline,
    [switch]$Check
)
$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    $tasks = @(':app:assemblePreview')
    if ($Check) { $tasks += @(':app:testPreviewUnitTest', ':app:lintPreview', ':app:processReleaseMainManifest') }
    if ($OfflineRepo) { $tasks += "-PofflineRepo=$((Resolve-Path -LiteralPath $OfflineRepo).Path)" }
    if ($Offline) { $tasks += '--offline' }
    & $Gradle @tasks
    if ($LASTEXITCODE -ne 0) { throw 'Gradle failed' }
    $apk = 'app/build/outputs/apk/preview/app-preview.apk'
    $out = Join-Path $PSScriptRoot 'build/preview'
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    $name = 'Qinghe-Ledger-Mobile-2.0-preview.apk'
    $path = Join-Path $out $name
    Copy-Item -LiteralPath $apk -Destination $path
    $hash = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
    [IO.File]::WriteAllText("$path.sha256", "$hash  $name`n", [Text.Encoding]::ASCII)
    Write-Output "$hash  $path"
} finally {
    Pop-Location
}
