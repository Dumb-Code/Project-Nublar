@echo off
setlocal
rem NUBLAR_DIR = repo or worktree folder. Runs the Fabric client GameTests there with JDK 25, no Gradle daemon.
rem NUBLAR_TESTS = optional comma-separated list of client GameTest class names.
rem NUBLAR_REGULAR = optional; any value runs the vehicle scenes in a regular world at the highest graphics settings.
set "JAVA_HOME=C:\Users\kgumm\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2"
cd /d "%NUBLAR_DIR%"
if errorlevel 1 exit /b 91
set "TEST_SELECTION="
if defined NUBLAR_TESTS set TEST_SELECTION="-PclientGameTests=%NUBLAR_TESTS%"
if defined NUBLAR_REGULAR set TEST_SELECTION=%TEST_SELECTION% "-PclientGameTestRegular=true"
call "%NUBLAR_DIR%\gradlew.bat" :fabric:runClientGameTest --offline --no-daemon --console=plain %TEST_SELECTION%
exit /b %ERRORLEVEL%
