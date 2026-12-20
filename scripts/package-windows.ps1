param(
    [string]$JarPath
)

$ErrorActionPreference = 'Stop'
if ([Environment]::OSVersion.Platform -ne 'Win32NT') { throw 'Jalankan skrip ini di Windows.' }

$project = Split-Path -Parent $PSScriptRoot
if ($JarPath) {
    $jar = (Resolve-Path -LiteralPath $JarPath).Path
    $buildRoot = Join-Path $PSScriptRoot 'windows-build'
} elseif (Test-Path -LiteralPath (Join-Path $PSScriptRoot 'Bengkel-Client.jar')) {
    $jar = Join-Path $PSScriptRoot 'Bengkel-Client.jar'
    $buildRoot = Join-Path $PSScriptRoot 'windows-build'
} else {
    Push-Location $project
    try {
        & mvn clean verify
        if ($LASTEXITCODE -ne 0) { throw 'Build client gagal.' }
    } finally {
        Pop-Location
    }
    $buildRoot = Join-Path $project 'target'
    $jar = Join-Path $buildRoot 'Bengkel-Client.jar'
}

$packageInput = Join-Path $buildRoot 'jpackage-input'
$destination = Join-Path $buildRoot 'windows'
New-Item -ItemType Directory -Path $packageInput, $destination -Force | Out-Null
Copy-Item -LiteralPath $jar -Destination (Join-Path $packageInput 'Bengkel-Client.jar') -Force

& jpackage --type app-image --input $packageInput --dest $destination --name Bengkel-Client --app-version 1.0.0 --main-jar Bengkel-Client.jar --main-class com.bengkel.inventory.desktop.BengkelDesktopApp --add-modules 'java.se,jdk.crypto.ec' --java-options '--enable-native-access=ALL-UNNAMED'
if ($LASTEXITCODE -ne 0) { throw 'Pembuatan aplikasi Windows gagal.' }

$appDir = Join-Path $destination 'Bengkel-Client'
if (!(Test-Path -LiteralPath (Join-Path $appDir 'Bengkel-Client.exe'))) {
    throw 'Bengkel-Client.exe tidak ditemukan.'
}
Compress-Archive -Path $appDir -DestinationPath (Join-Path $destination 'Bengkel-Client-Windows.zip') -Force
Write-Output (Join-Path $appDir 'Bengkel-Client.exe')
