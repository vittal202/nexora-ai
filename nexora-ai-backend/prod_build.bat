@echo off
echo Building Nexora AI Backend for Production...
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%
call C:\apache-maven-3.9.12\bin\mvn.cmd clean package -DskipTests
echo.
echo Build complete! The production JAR is in the 'target' directory.
pause
