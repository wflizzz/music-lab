@echo off
chcp 65001 > nul
cd /d "%~dp0"
call mvn package dependency:copy-dependencies -DincludeScope=runtime
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 -cp "target\music-lab-1.0-SNAPSHOT.jar;target\dependency\*" musicservice.Application
