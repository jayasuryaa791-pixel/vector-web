@echo off
rem Starts the Vector API on http://127.0.0.1:8080. Optional: set VECTOR_CURATOR_TOKEN first.
cd /d "%~dp0"
if not exist vector-api.jar call build.bat || exit /b 1
java -jar vector-api.jar
