@echo off
rem Compiles ParcelHub and builds ParcelHub.jar (needs a JDK 11+, not only a JRE)
setlocal
cd /d "%~dp0"

rem Locate the JDK "jar" tool: PATH, then JAVA_HOME, then the standard install folders
set "JARTOOL="
where jar >nul 2>nul && set "JARTOOL=jar"
if not defined JARTOOL if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jar.exe" set "JARTOOL=%JAVA_HOME%\bin\jar.exe"
if not defined JARTOOL for /d %%D in ("%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Microsoft\jdk*") do if exist "%%~D\bin\jar.exe" set "JARTOOL=%%~D\bin\jar.exe"
if not defined JARTOOL (
  echo Could not find the JDK "jar" tool. Install a JDK 11+ or set JAVA_HOME.
  exit /b 1
)
for %%F in ("%JARTOOL%") do set "JDKBIN=%%~dpF"
set "JAVAC=javac"
if exist "%JDKBIN%javac.exe" set "JAVAC=%JDKBIN%javac.exe"

if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
"%JAVAC%" --release 11 -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
  del sources.txt
  exit /b 1
)
del sources.txt
echo Main-Class: com.parcelhub.app.Main> out\MANIFEST.MF
"%JARTOOL%" cfm ParcelHub.jar out\MANIFEST.MF -C out com || exit /b 1
rmdir /s /q out
echo Built ParcelHub.jar
