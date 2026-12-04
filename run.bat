@echo off
REM AURA Chatbot Run Script for Windows

cd /d "%~dp0"

echo Building AURA Chatbot...
call mvn clean package -q

echo Starting AURA Chatbot...
echo ------------------------
java -jar target/aura-chatbot-1.0.0.jar

pause