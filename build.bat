@echo off
rem Construit l'application puis l'installateur Java.
setlocal
cd /d "%~dp0"
call mvn clean package
if errorlevel 1 exit /b 1
call mvn -f installer\pom.xml clean package
if errorlevel 1 exit /b 1
echo.
echo Application  : target\turboffmpeg-0.1-app.jar
echo Installateur : installer\target\turboffmpeg-installer-0.1.jar
