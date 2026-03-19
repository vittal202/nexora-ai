@echo off
TITLE Nexora AI Backend Server
echo ===================================================
echo   NEXORA AI - BACKEND LAUNCHER
echo ===================================================
echo.

:: 1. Try to add common Maven paths to environment
set "PATH=%PATH%;C:\Program Files\Apache\maven\bin;C:\ProgramData\chocolatey\bin;C:\apache-maven-3.9.12\bin"

:: 2. Navigate to the correct directory (handling spaces)
cd /d "%~dp0nexora-ai-backend"

:: 3. Check if Maven is found
where mvn >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] Maven (mvn^) is still not found!
    echo Please make sure Maven is installed.
    echo.
    echo Installation Guide:
    echo 1. Download Maven from https://maven.apache.org/download.cgi
    echo 2. Extract to C:\Program Files\Apache\maven
    echo.
    pause
    exit /b
)

:: 4. Run the Backend
echo [INFO] checking mvn version...
call mvn -version
echo [INFO] Starting Spring Boot Backend...
echo [INFO] This makes the API available at http://localhost:8080
echo.
call mvn spring-boot:run

pause
