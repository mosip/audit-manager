@echo off
REM Docker Kafka deps. Host JVM: run-local.bat in this folder.
REM
REM   run-local-stack.bat up|down|wipe|status|logs [svc]|smoke|help
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "COMPOSE_DIR=%~dp0deps"

set "CMD=%~1"
if "%CMD%"=="" set "CMD=up"
if /I "%CMD%"=="-h" set "CMD=help"
if /I "%CMD%"=="--help" set "CMD=help"
if /I "%CMD%"=="/?" set "CMD=help"

if /I "%CMD%"=="help" goto :help
if /I "%CMD%"=="up" goto :up
if /I "%CMD%"=="down" goto :down
if /I "%CMD%"=="wipe" goto :wipe
if /I "%CMD%"=="status" goto :status
if /I "%CMD%"=="logs" goto :logs
if /I "%CMD%"=="smoke" goto :smoke
echo error: unknown command "%CMD%"
goto :help

:help
echo Local Kafka stack ^(audit-manager^). Deps in Docker; service on the host.
echo.
echo   run-local-stack.bat up       mint IAM token, start Kafka :9092 + WireMock :8082 + UI :8092
echo   run-local-stack.bat down     stop containers
echo   run-local-stack.bat wipe     down -v then up
echo   run-local-stack.bat status
echo   run-local-stack.bat logs [kafka^|kafka-ui]
echo   run-local-stack.bat smoke    POST /audits then GET /audits/search
echo.
echo Host JVM:
echo   set MOSIP_AUDIT_KAFKA_ENABLED=true
echo   run-local.bat init
echo   run-local.bat start
exit /b 0

:need_docker
where docker >nul 2>&1
if errorlevel 1 (
  echo error: docker is required on PATH
  exit /b 1
)
exit /b 0

:up
call :need_docker
if errorlevel 1 exit /b 1
call :mint
if errorlevel 1 exit /b 1
echo ==^> kafka + wiremock + kafka-ui up
pushd "%COMPOSE_DIR%"
docker compose up -d --remove-orphans
set "RC=%ERRORLEVEL%"
if %RC%==0 docker compose ps
popd
if not %RC%==0 exit /b %RC%
echo Kafka     localhost:9092
echo Kafka UI  http://127.0.0.1:8092
echo WireMock  http://127.0.0.1:8082/v1/authmanager/authenticate/clientidsecretkey
echo next: set MOSIP_AUDIT_KAFKA_ENABLED=true
echo       run-local.bat start
exit /b 0

:mint
if defined AUDIT_LOCAL_KEYSTORE (
  set "KS=%AUDIT_LOCAL_KEYSTORE%"
) else (
  set "KS=%~dp0..\..\..\id-repository\id-repository\local-dev-setup\keys\mosip-idrepo-ks.p12"
)
if not exist "%KS%" (
  echo error: keystore not found: %KS%
  exit /b 1
)
set "SRC=%~dp0deps\wiremock\MintLocalToken.java"
set "OUT=%~dp0.local\mint"
set "MAP=%~dp0deps\wiremock\mappings"
if not exist "%OUT%" mkdir "%OUT%"
javac -d "%OUT%" "%SRC%"
if errorlevel 1 exit /b 1
java -cp "%OUT%" MintLocalToken "%KS%" "%MAP%"
exit /b %ERRORLEVEL%

:down
call :need_docker
if errorlevel 1 exit /b 1
echo ==^> kafka down
pushd "%COMPOSE_DIR%"
docker compose down
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%

:wipe
call :need_docker
if errorlevel 1 exit /b 1
echo ==^> kafka wipe ^(volumes^)
pushd "%COMPOSE_DIR%"
docker compose down -v
set "RC=%ERRORLEVEL%"
popd
if not %RC%==0 exit /b %RC%
goto :up

:status
call :need_docker
if errorlevel 1 exit /b 1
pushd "%COMPOSE_DIR%"
docker compose ps -a
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%

:logs
call :need_docker
if errorlevel 1 exit /b 1
set "SVC=%~2"
if "%SVC%"=="" set "SVC=kafka"
pushd "%COMPOSE_DIR%"
docker compose logs -f %SVC%
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%

:smoke
call "%~dp0run-local.bat" kafka-smoke
exit /b %ERRORLEVEL%
