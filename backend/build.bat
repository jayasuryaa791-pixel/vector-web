@echo off
rem Compiles the Vector API from source and packages vector-api.jar. Needs JDK 17+.
cd /d "%~dp0"
if exist out\classes rmdir /s /q out\classes
mkdir out\classes
dir /s /b src\main\java\*.java > sources.txt
javac --release 17 -encoding UTF-8 -d out\classes @sources.txt
if errorlevel 1 ( del sources.txt & echo Build failed. & exit /b 1 )
del sources.txt
xcopy /s /y /q src\main\resources\* out\classes\ >nul
jar cfe vector-api.jar com.vector.api.ApiServer -C out\classes .
echo Built vector-api.jar
