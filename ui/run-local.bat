@echo off
setlocal
cd /d "%~dp0"
if /I "%1"=="" goto :start
if /I "%1"=="init" goto :init
if /I "%1"=="start" goto :start
if /I "%1"=="stop" goto :stop
echo usage: run-local.bat init^|start^|stop
exit /b 1

:init
call npm install
exit /b %ERRORLEVEL%

:start
if not exist node_modules call npm install
start "audit-manager-ui" cmd /c npm start
echo Open http://127.0.0.1:4200  (proxy /v1/auditmanager -^> :8081, /v1/authmanager -^> :8082 WireMock)
exit /b 0

:stop
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":4200"') do taskkill /F /PID %%p >nul 2>&1
exit /b 0
