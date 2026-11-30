@echo off
rem NUBLAR_DIR = repo or worktree folder. Runs the Fabric client GameTests there with JDK 25, no Gradle daemon.
set "JAVA_HOME=C:\Users\kgumm\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2"
cd /d "%NUBLAR_DIR%"
if errorlevel 1 exit /b 91
call "%NUBLAR_DIR%\gradlew.bat" :fabric:runClientGameTest --offline --no-daemon --console=plain
exit /b %ERRORLEVEL%
