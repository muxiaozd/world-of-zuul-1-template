@echo off
setlocal
cd /d "%~dp0"
set "JAR=target\world-of-zuul-1.0-SNAPSHOT.jar"
if not exist "%JAR%" (
    echo Build the game first with mvnw.cmd clean package
    pause
    exit /b 1
)
set "JAVA=java.exe"
if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if "%JAVA%"=="java.exe" (
    for /d %%J in ("%ProgramFiles%\Java\jdk-*") do if exist "%%J\bin\java.exe" set "JAVA=%%J\bin\java.exe"
)
"%JAVA%" -jar "%JAR%" --gui
if errorlevel 1 (
    echo Please install JDK 11 or later and set JAVA_HOME.
    pause
    exit /b 1
)
endlocal
