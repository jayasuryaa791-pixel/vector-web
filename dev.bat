@echo off
rem Starts the Java API (http://127.0.0.1:8080) in a new window and the Vite dev server here.
rem Open http://localhost:5173 in a browser.
cd /d "%~dp0"
if not exist backend\vector-api.jar ( pushd backend & call build.bat & popd )
if not exist frontend\node_modules ( pushd frontend & call npm install & popd )
start "Vector API" cmd /k "cd backend && java -jar vector-api.jar"
cd frontend && npx vite
