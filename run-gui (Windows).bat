@echo off
setlocal EnableExtensions

:: Always run from the project root directory (handles spaces and different drives)
cd /d "%~dp0"

title RideFlow - Ride-Sharing Management System

:: Ensure Java is available (check PATH, then JAVA_HOME)
where java >nul 2>&1
if errorlevel 1 (
    if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
        set "PATH=%JAVA_HOME%\bin;%PATH%"
    )
)

where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java was not found on this system.
    echo Please install JDK 21 or newer and try again.
    echo.
    pause
    exit /b 1
)

echo Starting RideFlow GUI...
echo (First launch may take a moment to download Maven/JavaFX dependencies.)
echo.

if exist "%~dp0mvnw.cmd" (
    call "%~dp0mvnw.cmd" javafx:run
) else (
    where mvn >nul 2>&1
    if errorlevel 1 (
        echo [ERROR] Neither mvnw.cmd nor Maven ^(mvn^) was found.
        echo.
        pause
        exit /b 1
    )
    call mvn javafx:run
)

if errorlevel 1 (
    echo.
    echo [ERROR] Failed to launch RideFlow GUI.
    echo Make sure JDK 21 or newer is installed, and an internet connection is available on first run.
    echo.
    pause
    exit /b 1
)

endlocal
