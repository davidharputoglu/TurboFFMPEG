; ============================================================================
; TurboFFMPEG — installeur Windows (Inno Setup 6)
; Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> — GPL-3.0
; Compiler avec ISCC.exe installer.iss après avoir couru build_exe.bat
; ============================================================================
#define MyAppName "TurboFFMPEG"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "David HARPUTOGLU"
#define MyAppURL "https://github.com/kasparof57/turboffmpeg"
#define MyAppExeName "TurboFFMPEG.exe"

[Setup]
AppId={{8F2E4B1A-7C3D-4E5F-9A0B-A1B2C3D4E5F6}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportEmail=kasparof57@gmail.com
DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppName}
LicenseFile=..\..\LICENSE
OutputDir=..\..\dist
OutputBaseFilename=TurboFFMPEG-Setup-{#MyAppVersion}
Compression=lzma2
SolidCompression=yes
ArchitecturesInstallIn64BitMode=x64compatible
UninstallDisplayIcon={app}\{#MyAppExeName}
WizardStyle=modern

[Languages]
Name: "french"; MessagesFile: "compiler:Languages\French.isl"

[Tasks]
Name: "desktopicon"; Description: "Créer une icône sur le bureau"

[Files]
Source: "..\..\dist\TurboFFMPEG\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs
; Décommentez pour embarquer FFmpeg (vérifiez la compatibilité de licence) :
; Source: "..\bin\ffmpeg.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"
Name: "{group}\Licence GPL-3.0"; Filename: "{app}\_internal\LICENSE"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "Lancer {#MyAppName}"; Flags: nowait postinstall skipifsilent
