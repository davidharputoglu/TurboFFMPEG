# TurboFFMPEG - installation en une commande (Windows x64)
#
# Installation classique (assistant setup.exe) :
#   irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1 | iex
#
# Version portable (sans installation, dans %LOCALAPPDATA%\TurboFFMPEG) :
#   & ([scriptblock]::Create((irm https://raw.githubusercontent.com/davidharputoglu/TurboFFMPEG/main/install.ps1))) -Portable
#
# Auteur : David HARPUTOGLU - kasparof57@gmail.com
# Developpe avec l'aide d'une intelligence artificielle (IA). Licence AGPL-3.0.

param(
    [switch]$Portable,
    [string]$Version = ""
)

$ErrorActionPreference = "Stop"
$repo = "davidharputoglu/TurboFFMPEG"
$raw = "https://raw.githubusercontent.com/$repo/main"
$releases = "https://github.com/$repo/releases/download"

if (-not $Version) {
    $Version = (Invoke-WebRequest -UseBasicParsing "$raw/VERSION").Content.Trim()
}
if ($Version -notmatch '^\d+(\.\d+)*$') {
    throw "Version invalide : $Version"
}

Write-Host "TurboFFMPEG $Version - installation (Windows x64)"

$tmp = Join-Path ([System.IO.Path]::GetTempPath()) ("turboffmpeg-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $tmp | Out-Null

try {
    if ($Portable) {
        $asset = "TurboFFMPEG-$Version-windows-x64-portable.zip"
        $url = "$releases/v$Version/$asset"
        $zip = Join-Path $tmp $asset
        Write-Host "Telechargement de $asset..."
        Invoke-WebRequest -UseBasicParsing $url -OutFile $zip

        $target = Join-Path $env:LOCALAPPDATA "TurboFFMPEG"
        if (Test-Path $target) {
            Remove-Item -Recurse -Force $target
        }
        Write-Host "Extraction vers $target..."
        Expand-Archive -Path $zip -DestinationPath $tmp -Force
        $folder = Get-ChildItem -Path $tmp -Directory | Select-Object -First 1
        if ($folder) {
            Move-Item -Path $folder.FullName -Destination $target
        } else {
            New-Item -ItemType Directory -Path $target | Out-Null
            Move-Item -Path (Join-Path $tmp "*") -Destination $target
        }
        $launcher = Get-ChildItem -Path $target -Recurse -Filter "TurboFFMPEG.exe" | Select-Object -First 1
        if ($launcher) {
            Write-Host "TurboFFMPEG $Version est installe : $($launcher.FullName)"
            Write-Host "Lancez : $($launcher.FullName)"
        } else {
            Write-Host "TurboFFMPEG $Version est installe dans : $target"
        }
    } else {
        $asset = "TurboFFMPEG-$Version-windows-x64-setup.exe"
        $url = "$releases/v$Version/$asset"
        $setup = Join-Path $tmp $asset
        Write-Host "Telechargement de $asset..."
        Invoke-WebRequest -UseBasicParsing $url -OutFile $setup
        Write-Host "Lancement de l'assistant d'installation..."
        $process = Start-Process -FilePath $setup -Wait -PassThru
        if ($process.ExitCode -ne 0) {
            throw "L'assistant d'installation s'est arrete avec le code $($process.ExitCode)."
        }
        Write-Host "TurboFFMPEG $Version est installe."
    }
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}

Write-Host "Remarque : FFmpeg doit etre installe (commande ffmpeg dans le PATH) ou indique dans les reglages de l'application."
Write-Host "TurboFFMPEG est encore en developpement : certaines fonctions peuvent changer."
