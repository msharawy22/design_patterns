@echo off
cd /d "%~dp0"
if not exist ParcelHub.jar call build.bat
java -cp ParcelHub.jar com.parcelhub.app.ScenarioRunner
pause
