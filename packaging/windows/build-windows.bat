@echo off
rem Construit tous les paquets Windows (jar, installateur Java, portable zip, .exe si WiX).
setlocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build-windows.ps1"
if errorlevel 1 exit /b 1
