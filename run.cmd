@echo off
chcp 65001 > nul
cd /d "%~dp0"
set "ENV_NAME=%~1"
if "%ENV_NAME%"=="" set "ENV_NAME=dev"
if not "%ENV_NAME%"=="dev" if not "%ENV_NAME%"=="test" (
    echo Use: run.cmd dev^|test [--demo^|--check-config^|--demo-with-account]
    exit /b 2
)
call mvn package dependency:copy-dependencies -DincludeScope=runtime
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 "-Dapp.config=config/%ENV_NAME%.properties" -jar target/music-lab-1.0-SNAPSHOT.jar %2
exit /b %errorlevel%
