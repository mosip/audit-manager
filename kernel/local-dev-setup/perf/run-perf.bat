@echo off
REM Performance load for audit-manager. From kernel\local-dev-setup\perf
REM
REM   run-perf.bat http  [count] [workers]     POST /audits  (default 10000 16)
REM   run-perf.bat kafka [count]               produce to topic (default 1000000)
REM   run-perf.bat k6    [count] [vus]         k6 HTTP (needs k6 on PATH)
REM   run-perf.bat search [duration]           k6 search+stats
REM   run-perf.bat drain                       wait writer lag=0
REM   run-perf.bat verify [expect]             GET search total
REM   run-perf.bat million                     kafka 1e6 + drain + verify
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "CMD=%~1"
if "%CMD%"=="" set "CMD=help"
if /I "%CMD%"=="-h" set "CMD=help"
if /I "%CMD%"=="--help" set "CMD=help"
if /I "%CMD%"=="/?" set "CMD=help"

set "PY="
where py >nul 2>&1 && set "PY=py -3"
if not defined PY where python >nul 2>&1 && set "PY=python"

if /I "%CMD%"=="help" goto :help
if /I "%CMD%"=="http" goto :http
if /I "%CMD%"=="kafka" goto :kafka
if /I "%CMD%"=="k6" goto :k6
if /I "%CMD%"=="search" goto :search
if /I "%CMD%"=="drain" goto :drain
if /I "%CMD%"=="verify" goto :verify
if /I "%CMD%"=="million" goto :million
echo error: unknown command "%CMD%"
goto :help

:need_py
if not defined PY (
  echo error: Python 3 is required ^(py -3 or python^)
  exit /b 1
)
exit /b 0

:help
echo Local audit-manager performance
echo.
echo   run-perf.bat http [count] [workers]   default 10000 16
echo   run-perf.bat kafka [count]            default 1000000  ^(needs Kafka up + MOSIP_AUDIT_KAFKA_ENABLED=true^)
echo   run-perf.bat k6 [count] [vus]         default 10000 20
echo   run-perf.bat search [duration]        default 60s
echo   run-perf.bat drain
echo   run-perf.bat verify [expect]
echo   run-perf.bat million                  kafka 1e6 + drain + verify
echo.
echo Search from/to are server local. H2 may OOM at 1e6 — use Kafka path and batch-size 500.
exit /b 0

:http
call :need_py
if errorlevel 1 exit /b 1
set "N=%~2"
if "%N%"=="" set "N=10000"
set "W=%~3"
if "%W%"=="" set "W=16"
%PY% load.py http --count %N% --workers %W%
exit /b %ERRORLEVEL%

:kafka
call :need_py
if errorlevel 1 exit /b 1
set "N=%~2"
if "%N%"=="" set "N=1000000"
%PY% load.py kafka --count %N%
exit /b %ERRORLEVEL%

:k6
where k6 >nul 2>&1
if errorlevel 1 (
  echo error: k6 is required on PATH  https://k6.io
  exit /b 1
)
set "N=%~2"
if "%N%"=="" set "N=10000"
set "V=%~3"
if "%V%"=="" set "V=20"
k6 run -e COUNT=%N% -e VUS=%V% k6-post-audits.js
exit /b %ERRORLEVEL%

:search
where k6 >nul 2>&1
if errorlevel 1 (
  echo error: k6 is required on PATH  https://k6.io
  exit /b 1
)
set "D=%~2"
if "%D%"=="" set "D=60s"
k6 run -e DURATION=%D% k6-search.js
exit /b %ERRORLEVEL%

:drain
call :need_py
if errorlevel 1 exit /b 1
%PY% load.py drain --timeout 900
exit /b %ERRORLEVEL%

:verify
call :need_py
if errorlevel 1 exit /b 1
set "N=%~2"
if "%N%"=="" set "N=1"
%PY% load.py verify --expect %N% --timeout 900
exit /b %ERRORLEVEL%

:million
call :need_py
if errorlevel 1 exit /b 1
echo ==^> million: kafka 1000000 then drain then verify
%PY% load.py kafka --count 1000000
if errorlevel 1 exit /b 1
%PY% load.py drain --timeout 900
if errorlevel 1 exit /b 1
%PY% load.py verify --expect 1000000 --timeout 900
exit /b %ERRORLEVEL%
