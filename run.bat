@echo off
cd /d "%~dp0"
if not exist ParcelHub.jar call build.bat
java -jar ParcelHub.jar
