@echo off
rem Construit l'application puis le jar unique (application + installateur).
setlocal
cd /d "%~dp0"
call mvn clean package
if errorlevel 1 exit /b 1
call mvn -f installer\pom.xml clean package
if errorlevel 1 exit /b 1
echo.
echo Jar unique : installer\target\turboffmpeg-installer-0.1.10.jar
