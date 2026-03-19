@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%
C:\apache-maven-3.9.12\bin\mvn.cmd clean install -DskipTests
