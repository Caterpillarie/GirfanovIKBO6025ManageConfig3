@echo off
chcp 65001 > nul
cd /d "%~dp0."
gradle -q run --args="%*"
pause
exit /b %errorlevel%