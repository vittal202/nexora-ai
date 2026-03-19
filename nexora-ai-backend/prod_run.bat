@echo off
echo Starting Nexora AI Backend in Production Mode...
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%

:: JVM Options for Production
:: -Xms512m -Xmx1024m: Heap size (set to 512MB start, 1GB max)
:: -Dspring.profiles.active=prod: Activate production profile
set JVM_OPTS=-Xms512m -Xmx1024m -Dspring.profiles.active=prod

echo Using JVM Options: %JVM_OPTS%
java %JVM_OPTS% -jar target/nexora-ai-backend-1.0.0.jar
pause
