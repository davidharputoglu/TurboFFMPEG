@echo off
REM ============================================================================
REM TurboFFMPEG - build Windows .exe (PyInstaller) + installeur Inno Setup
REM Copyright (C) 2026 David HARPUTOGLU <kasparof57@gmail.com> - GPL-3.0
REM Prerequis : Python 3.10+, pip install pyinstaller PyQt6
REM           ffmpeg.exe place dans packaging\bin\ (Gyan distribution)
REM ============================================================================
cd /d "%~dp0..\.."

python -m PyInstaller --noconfirm --windowed --name TurboFFMPEG ^
  --add-data "app;app" --add-data "docs;docs" --add-data "LICENSE;." ^
  --icon packaging\TurboFFMPEG.ico main.py

if exist "packaging\bin\ffmpeg.exe" (
  xcopy /Y packaging\bin\ffmpeg.exe dist\TurboFFMPEG\_internal\ >nul
  xcopy /Y packaging\bin\ffprobe.exe dist\TurboFFMPEG\_internal\ >nul
)

echo.
echo Executable cree dans dist\TurboFFMPEG\TurboFFMPEG.exe
echo Pour l'installeur : telechargez Inno Setup puis compilez packaging\windows\installer.iss
pause
