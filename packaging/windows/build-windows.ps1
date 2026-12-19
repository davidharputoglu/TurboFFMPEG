# Construit tous les paquets Windows :
#   - jar unique (application + installateur, Java 21 requis)
#   - version portable autonome (runtime Java inclus) en .zip
#   - installateur .exe (si WiX Toolset est installe)
#   - archive des sources et sommes SHA256
# Prerequis : JDK 21 (jpackage dans le PATH), Maven, WiX Toolset v3 pour le .exe.
$ErrorActionPreference = "Stop"

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Set-Location $Root
$Version = (Get-Content "VERSION" -Raw).Trim()
$Arch = "x64"
$Dist = Join-Path $Root "dist"
New-Item -ItemType Directory -Force -Path $Dist | Out-Null

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw "Maven (mvn) introuvable. Installez Maven 3.9+."
}
if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) {
    throw "jpackage introuvable. Utilisez un JDK 21 et mettez JAVA_HOME\bin dans le PATH."
}

Write-Host "[1/6] Construction de l'application"
mvn -q clean package
if ($LASTEXITCODE -ne 0) { throw "Echec de mvn package." }

Write-Host "[2/6] Construction du jar unique (application + installateur)"
mvn -q -f installer\pom.xml clean package
if ($LASTEXITCODE -ne 0) { throw "Echec de la construction du jar unique." }

Copy-Item "installer\target\turboffmpeg-installer-$Version.jar" (Join-Path $Dist "turboffmpeg-$Version-windows-$Arch.jar") -Force

Write-Host "[3/6] Image applicative jpackage (runtime Java inclus)"
$Stage = Join-Path $Root ".packaging-staging"
if (Test-Path $Stage) { Remove-Item -Recurse -Force $Stage }
New-Item -ItemType Directory -Force -Path (Join-Path $Stage "jpackage") | Out-Null
$JpInput = Join-Path $Stage "jpackage-input"
New-Item -ItemType Directory -Force -Path $JpInput | Out-Null
Copy-Item "target\turboffmpeg-$Version-app.jar" $JpInput -Force
Copy-Item "README.md", "NOTICE", "LICENSE" $JpInput -Force
jpackage --type app-image `
    --name TurboFFMPEG `
    --app-version $Version `
    --input $JpInput `
    --main-jar "turboffmpeg-$Version-app.jar" `
    --main-class fr.turboffmpeg.Launcher `
    --add-modules java.desktop,java.logging,java.xml,java.net.http,jdk.crypto.ec,jdk.charsets,jdk.unsupported,jdk.localedata `
    --java-options "-Dfile.encoding=UTF-8" `
    --icon (Join-Path $Root "packaging\icons\turboffmpeg.ico") `
    --dest (Join-Path $Stage "jpackage")
if ($LASTEXITCODE -ne 0) { throw "Echec de jpackage app-image." }

$App = Join-Path $Stage "jpackage\TurboFFMPEG"
$Portable = Join-Path $Stage "TurboFFMPEG-$Version-windows-$Arch-portable"
if (Test-Path $Portable) { Remove-Item -Recurse -Force $Portable }
Copy-Item -Recurse $App $Portable
# Marqueur de mode portable : reglages, themes et chemin FFmpeg dans le dossier.
Set-Content -Path (Join-Path $Portable "app\portable.txt") -Value "TurboFFMPEG portable mode" -Encoding ASCII
Copy-Item "README.md", "NOTICE", "LICENSE" $Portable -Force
$Zip = Join-Path $Dist "TurboFFMPEG-$Version-windows-$Arch-portable.zip"
if (Test-Path $Zip) { Remove-Item -Force $Zip }
Compress-Archive -Path $Portable -DestinationPath $Zip -Force
Write-Host "    Version portable : $Zip"


Write-Host "[4/6] Installateur .exe (WiX Toolset)"
$hasWix = (Get-Command candle.exe -ErrorAction SilentlyContinue) -or (Get-Command wix.exe -ErrorAction SilentlyContinue)
if ($hasWix) {
    $LicenseTxt = Join-Path $Stage "LICENSE-license.txt"
    Copy-Item "LICENSE" $LicenseTxt -Force
    jpackage --type exe `
        --name TurboFFMPEG `
        --app-version $Version `
        --input $JpInput `
        --main-jar "turboffmpeg-$Version-app.jar" `
        --main-class fr.turboffmpeg.Launcher `
        --add-modules java.desktop,java.logging,java.xml,java.net.http,jdk.crypto.ec,jdk.charsets,jdk.unsupported,jdk.localedata `
        --java-options "-Dfile.encoding=UTF-8" `
        --icon (Join-Path $Root "packaging\icons\turboffmpeg.ico") `
        --win-dir-chooser `
        --win-shortcut `
        --win-menu `
        --win-menu-group TurboFFMPEG `
        --win-upgrade-uuid "b7c8f5b4-2f1e-4a6e-9d3e-6d0f7a1c2b3d" `
        --license-file $LicenseTxt `
        --dest $Dist
    if ($LASTEXITCODE -ne 0) { throw "Echec de jpackage exe." }
    $exe = Get-ChildItem $Dist -Filter "TurboFFMPEG*$Version*.exe" | Select-Object -First 1
    if ($exe -and $exe.Name -ne "TurboFFMPEG-$Version-windows-$Arch-setup.exe") {
        Rename-Item $exe.FullName "TurboFFMPEG-$Version-windows-$Arch-setup.exe" -Force
    }
    Write-Host "    Installateur .exe OK."
} else {
    Write-Warning "WiX Toolset introuvable (candle.exe / light.exe ou wix.exe). L'installateur .exe n'est pas construit."
    Write-Warning "Installez WiX Toolset v3 : https://github.com/wixtoolset/wix3/releases (ou winget install WiXToolset.WiXToolset)."
}

Write-Host "[5/6] Archive des sources"
if ($env:TURBOFFMPEG_SKIP_SOURCE -ne "1") {
    $SrcTmpRoot = Join-Path $Root "target\source-tmp"
    if (Test-Path $SrcTmpRoot) { Remove-Item -Recurse -Force $SrcTmpRoot }
    $SrcTmp = Join-Path $SrcTmpRoot "turboffmpeg-$Version-source"
    New-Item -ItemType Directory -Force -Path $SrcTmp | Out-Null
    Get-ChildItem -Path $Root -Force | Where-Object { $_.Name -notin @(".git", "target", "dist", ".packaging-staging", ".idea", ".vscode") } | ForEach-Object {
        Copy-Item -Recurse -Force $_.FullName $SrcTmp
    }
    $InstallerTarget = Join-Path $SrcTmp "installer\target"
    if (Test-Path $InstallerTarget) { Remove-Item -Recurse -Force $InstallerTarget }
    $SrcZip = Join-Path $Dist "turboffmpeg-$Version-source.zip"
    if (Test-Path $SrcZip) { Remove-Item -Force $SrcZip }
    Compress-Archive -Path $SrcTmp -DestinationPath $SrcZip -Force
}

Write-Host "[6/6] Sommes SHA256"
$lines = @()
Get-ChildItem $Dist -File | Where-Object { $_.Name -ne "SHA256SUMS" } | Sort-Object Name | ForEach-Object {
    $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower()
    $lines += "$hash  $($_.Name)"
}
Set-Content -Path (Join-Path $Dist "SHA256SUMS") -Value $lines -Encoding ASCII

Write-Host ""
Write-Host "Termine. Fichiers dans dist\ :"
Get-ChildItem $Dist | Format-Table Name, Length
