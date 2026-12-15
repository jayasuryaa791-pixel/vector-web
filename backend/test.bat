@echo off
rem Builds the API, then runs the domain, JSON and HTTP API test suites.
cd /d "%~dp0"
call build.bat || exit /b 1
if exist out\test rmdir /s /q out\test
mkdir out\test
javac --release 17 -encoding UTF-8 -cp out\classes -d out\test test\*.java || exit /b 1
set status=0
for %%s in (DomainTests JsonTests ApiTests) do (
  echo.
  echo == %%s ==
  java -cp out\classes;out\test %%s test-data\opportunities-template.csv || set status=1
)
exit /b %status%
