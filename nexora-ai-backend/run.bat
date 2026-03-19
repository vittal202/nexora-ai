@echo off
echo Stopping any existing process on port 8080...
powershell -Command "Get-Process -Id (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess -ErrorAction SilentlyContinue | Stop-Process -Force"
timeout /t 1 /nobreak >nul
echo Starting Nexora AI Backend...
mvn clean spring-boot:run
pause
