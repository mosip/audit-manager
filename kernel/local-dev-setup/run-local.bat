@echo off
setlocal EnableExtensions EnableDelayedExpansion
REM Host JVM for kernel-auditmanager-service. Run from kernel\local-dev-setup.
REM Docker Kafka: run-local-stack.bat up
REM
REM   run-local.bat init | start | smoke | stop | test | all | docker | up | down | wipe | kafka-smoke
REM Optional: SPRING_CLOUD_CONFIG_URI SPRING_CLOUD_CONFIG_LABEL PORT JDK_JAVA_OPTIONS
REM          loader_path_env SPRING_PROFILES_ACTIVE IMAGE MOSIP_AUDIT_KAFKA_ENABLED

set "SETUP_DIR=%~dp0"
if "%SETUP_DIR:~-1%"=="\" set "SETUP_DIR=%SETUP_DIR:~0,-1%"
for %%I in ("%SETUP_DIR%\..") do set "REACTOR_DIR=%%~fI"
for %%I in ("%SETUP_DIR%\..\kernel-auditmanager-service") do set "MODULE_DIR=%%~fI"

set "LOCAL_DIR=%SETUP_DIR%\.local"
set "LOG_DIR=%LOCAL_DIR%\logs"
set "PID_DIR=%LOCAL_DIR%\pids"
set "PID_FILE=%PID_DIR%\auditmanager-service.pid"
set "LOG_FILE=%LOG_DIR%\auditmanager-service.log"
set "ERR_FILE=%LOG_DIR%\auditmanager-service.err.log"
set "MODULE=kernel-auditmanager-service"
set "SAMPLE=%SETUP_DIR%\sample-audit.json"
set "COMPOSE_DIR=%SETUP_DIR%\deps"

if not defined PORT set "PORT=8081"
if not defined SPRING_PROFILES_ACTIVE set "SPRING_PROFILES_ACTIVE=local"
if not defined IMAGE set "IMAGE=kernel-auditmanager-service"
if not defined loader_path_env set "loader_path_env=."
if not defined KAFKA_BOOTSTRAP set "KAFKA_BOOTSTRAP=localhost:9092"
if not defined MOSIP_AUDIT_KAFKA_ENABLED set "MOSIP_AUDIT_KAFKA_ENABLED=false"
set "CONTEXT=/v1/auditmanager"
set "BASE=http://127.0.0.1:%PORT%%CONTEXT%"

set "CMD=%~1"
if "%CMD%"=="" goto :usage
if /I "%CMD%"=="-h" goto :usage
if /I "%CMD%"=="--help" goto :usage
if /I "%CMD%"=="help" goto :usage
if /I "%CMD%"=="init" goto :init
if /I "%CMD%"=="test" goto :test
if /I "%CMD%"=="start" goto :start
if /I "%CMD%"=="stop" goto :stop
if /I "%CMD%"=="smoke" goto :smoke
if /I "%CMD%"=="all" goto :all
if /I "%CMD%"=="docker" goto :docker
if /I "%CMD%"=="kafka-up" goto :kafka_up
if /I "%CMD%"=="up" goto :kafka_up
if /I "%CMD%"=="kafka-down" goto :kafka_down
if /I "%CMD%"=="down" goto :kafka_down
if /I "%CMD%"=="wipe" goto :kafka_wipe
if /I "%CMD%"=="kafka-wipe" goto :kafka_wipe
if /I "%CMD%"=="kafka-smoke" goto :kafka_smoke

echo error: unknown command '%CMD%'
goto :usage

:usage
echo Local audit-manager ^(%SPRING_PROFILES_ACTIVE% profile, :%PORT% %CONTEXT%^)
echo From kernel\local-dev-setup
echo.
echo   run-local.bat init          install reactor ^(api + service^)
echo   run-local.bat start         run host JVM until ready
echo   run-local.bat smoke         GET %CONTEXT%/actuator/health
echo   run-local.bat stop
echo   run-local.bat test          Maven tests
echo   run-local.bat all           init + test + start + smoke
echo   run-local.bat docker        package, docker build, run
echo   run-local.bat up            Kafka :9092 + UI :8092
echo   run-local.bat down          stop Kafka
echo   run-local.bat wipe          Kafka down -v then up
echo   run-local.bat kafka-smoke   POST /audits then GET /audits/search
echo.
echo Port: %PORT% ^(override with set PORT=...^)
echo Kafka: set MOSIP_AUDIT_KAFKA_ENABLED=true then start  ^(after up^)
echo Optional: SPRING_CLOUD_CONFIG_URI SPRING_CLOUD_CONFIG_LABEL JDK_JAVA_OPTIONS IMAGE loader_path_env KAFKA_BOOTSTRAP
echo.
call :print_endpoints
exit /b 1

:port_in_use
netstat -ano | findstr /R /C:":%PORT% .*LISTENING" >nul 2>&1
exit /b %ERRORLEVEL%

:pid_on_port
set "PORT_PID="
for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":%PORT% .*LISTENING"') do set "PORT_PID=%%P"
exit /b 0

:ensure_dirs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
if not exist "%PID_DIR%" mkdir "%PID_DIR%"
exit /b 0

:check_prereqs
where java >nul 2>&1
if errorlevel 1 (
  echo error: java is required on PATH
  exit /b 1
)
where mvn >nul 2>&1
if errorlevel 1 (
  echo error: mvn is required on PATH
  exit /b 1
)
exit /b 0

:print_endpoints
echo.
echo auditmanager  profile=%SPRING_PROFILES_ACTIVE%  port=%PORT%  context=%CONTEXT%
echo   health      %BASE%/actuator/health
echo   swagger     %BASE%/swagger-ui/index.html
echo   swagger-ui  %BASE%/swagger-ui.html
echo   openapi     %BASE%/v3/api-docs
echo   audits      POST %BASE%/audits
echo   search      GET  %BASE%/audits/search
echo   kafka       MOSIP_AUDIT_KAFKA_ENABLED=%MOSIP_AUDIT_KAFKA_ENABLED%  %KAFKA_BOOTSTRAP%
echo   kafka-ui    http://127.0.0.1:8092
echo.
exit /b 0

:find_jar
set "BOOT_JAR="
for %%F in ("%MODULE_DIR%\target\%MODULE%-*.jar") do (
  set "CAND=%%~nxF"
  echo !CAND! | findstr /I /C:".original" /C:"-lib" /C:"sources" /C:"javadoc" >nul
  if errorlevel 1 (
    set "BOOT_JAR=%%~fF"
    goto :find_jar_done
  )
)
:find_jar_done
if not defined BOOT_JAR (
  echo error: no boot jar in target. Run: %~nx0 init
  exit /b 1
)
for %%S in ("!BOOT_JAR!") do if %%~zS LSS 1048576 (
  echo error: !BOOT_JAR! is not the Boot ZIP ^(no Main-Class^). Run: %~nx0 init
  exit /b 1
)
exit /b 0

:is_running
if not exist "%PID_FILE%" exit /b 1
set /p CHECK_PID=<"%PID_FILE%"
if not defined CHECK_PID exit /b 1
tasklist /FI "PID eq !CHECK_PID!" 2>nul | findstr /I "!CHECK_PID!" >nul
if errorlevel 1 exit /b 1
exit /b 0

:init
call :check_prereqs
if errorlevel 1 exit /b 1
echo ==^> installing reactor from %REACTOR_DIR% ^(api + service, skip tests^)
set "SAVED_PROFILE=%SPRING_PROFILES_ACTIVE%"
set "SPRING_PROFILES_ACTIVE="
pushd "%REACTOR_DIR%"
call mvn clean install -DskipTests "-Dgpg.skip=true" "-Dmaven.javadoc.skip=true"
set "RC=%ERRORLEVEL%"
popd
set "SPRING_PROFILES_ACTIVE=%SAVED_PROFILE%"
if not "%RC%"=="0" exit /b %RC%
echo init complete
exit /b 0

:test
call :check_prereqs
if errorlevel 1 exit /b 1
echo ==^> maven tests ^(api + service^)
set "SAVED_PROFILE=%SPRING_PROFILES_ACTIVE%"
set "SPRING_PROFILES_ACTIVE="
pushd "%REACTOR_DIR%"
call mvn test "-Dgpg.skip=true" "-Dmaven.javadoc.skip=true"
set "RC=%ERRORLEVEL%"
popd
set "SPRING_PROFILES_ACTIVE=%SAVED_PROFILE%"
exit /b %RC%

:start
echo.
echo ==^> run-local start
call :ensure_dirs
call :check_prereqs
if errorlevel 1 exit /b 1
call :is_running
if not errorlevel 1 (
  set /p OLD_PID=<"%PID_FILE%"
  echo auditmanager-service already running ^(pid !OLD_PID!^) on port %PORT%
  call :print_endpoints
  exit /b 0
)
call :port_in_use
if not errorlevel 1 (
  call :pid_on_port
  echo auditmanager-service already listening on port %PORT% ^(pid !PORT_PID!^)
  if defined PORT_PID > "%PID_FILE%" echo !PORT_PID!
  call :print_endpoints
  exit /b 0
)
if exist "%PID_FILE%" del /q "%PID_FILE%" >nul 2>&1
if exist "%LOG_FILE%" del /q "%LOG_FILE%" >nul 2>&1
if exist "%ERR_FILE%" del /q "%ERR_FILE%" >nul 2>&1

call :find_jar
if errorlevel 1 exit /b 1

echo ==^> starting auditmanager-service from %BOOT_JAR%
echo     profile=%SPRING_PROFILES_ACTIVE%
echo     port=%PORT%
echo     context=%CONTEXT%
echo     loader.path=%loader_path_env%
echo     kafka.enabled=%MOSIP_AUDIT_KAFKA_ENABLED%

if defined SPRING_CLOUD_CONFIG_URI echo     config.uri=%SPRING_CLOUD_CONFIG_URI%
if defined SPRING_CLOUD_CONFIG_LABEL echo     config.label=%SPRING_CLOUD_CONFIG_LABEL%
call :print_endpoints

set "LAUNCH_PS1=%LOCAL_DIR%\launch-auditmanager-service.ps1"
> "%LAUNCH_PS1%" echo $ErrorActionPreference = 'Stop'
>> "%LAUNCH_PS1%" echo $argList = New-Object System.Collections.Generic.List[string]
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:-UseG1GC'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:-UseParallelGC'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:-UseShenandoahGC'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+ExplicitGCInvokesConcurrent'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+UseZGC'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+ZGenerational'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+UnlockExperimentalVMOptions'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+UseStringDeduplication'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+HeapDumpOnOutOfMemoryError'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:+UseCompressedOops'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-XX:MaxGCPauseMillis=200'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-Dfile.encoding=UTF-8'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-Dloader.path=%loader_path_env%'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-Dspring.profiles.active=%SPRING_PROFILES_ACTIVE%'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-Dserver.port=%PORT%'^)
if defined SPRING_CLOUD_CONFIG_URI >> "%LAUNCH_PS1%" echo $argList.Add^('-Dspring.cloud.config.uri=%SPRING_CLOUD_CONFIG_URI%'^)
if defined SPRING_CLOUD_CONFIG_LABEL >> "%LAUNCH_PS1%" echo $argList.Add^('-Dspring.cloud.config.label=%SPRING_CLOUD_CONFIG_LABEL%'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-Dmosip.audit.kafka.enabled=%MOSIP_AUDIT_KAFKA_ENABLED%'^)
if /I "%MOSIP_AUDIT_KAFKA_ENABLED%"=="true" (
  >> "%LAUNCH_PS1%" echo $argList.Add^('-Dspring.kafka.bootstrap-servers=%KAFKA_BOOTSTRAP%'^)
)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-modules=ALL-SYSTEM'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.xml/jdk.xml.internal=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.lang.reflect=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.lang.stream=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.time=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.time.LocalDate=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.time.LocalDateTime=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/java.time.LocalDateTime.date=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--add-opens'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('java.base/jdk.internal.reflect.DirectMethodHandleAccessor=ALL-UNNAMED'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('--enable-preview'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('-jar'^)
>> "%LAUNCH_PS1%" echo $argList.Add^('%BOOT_JAR%'^)
>> "%LAUNCH_PS1%" echo $p = Start-Process -FilePath 'java' -ArgumentList $argList.ToArray^(^) -WorkingDirectory '%MODULE_DIR%' -RedirectStandardOutput '%LOG_FILE%' -RedirectStandardError '%ERR_FILE%' -WindowStyle Hidden -PassThru
>> "%LAUNCH_PS1%" echo Set-Content -LiteralPath '%PID_FILE%' -Value $p.Id -Encoding ascii
powershell -NoProfile -ExecutionPolicy Bypass -File "%LAUNCH_PS1%"
if errorlevel 1 (
  echo error: failed to start java process
  exit /b 1
)

echo ==^> waiting for Spring Boot startup on port %PORT% ^(up to 90s^) ...
call :wait_ready 90
if errorlevel 1 exit /b 1

if exist "%PID_FILE%" (
  set /p STARTED_PID=<"%PID_FILE%"
  echo pid !STARTED_PID!  log %LOG_FILE%
) else (
  call :pid_on_port
  if defined PORT_PID (
    > "%PID_FILE%" echo !PORT_PID!
    echo pid !PORT_PID!  log %LOG_FILE%
  ) else (
    echo warn: ready but PID for port %PORT% not resolved
  )
)
echo.
echo auditmanager-service ready
echo   port    %PORT%
call :print_endpoints
exit /b 0

:wait_ready
set /a WAIT_MAX=%~1
if "!WAIT_MAX!"=="" set /a WAIT_MAX=90
set /a WAIT_ELAPSED=0
:wait_ready_loop
if !WAIT_ELAPSED! GEQ !WAIT_MAX! goto :wait_ready_fail

call :port_in_use
if not errorlevel 1 (
  if exist "%LOG_FILE%" (
    findstr /C:"Started AuditManagerBootApplication" "%LOG_FILE%" >nul 2>&1
    if not errorlevel 1 exit /b 0
  )
)

if exist "%LOG_FILE%" (
  findstr /C:"APPLICATION FAILED TO START" /C:"Port %PORT% was already in use" "%LOG_FILE%" >nul 2>&1
  if not errorlevel 1 (
    echo error: startup failed. See %LOG_FILE%
    type "%LOG_FILE%"
    exit /b 1
  )
)

echo     ... still starting ^(!WAIT_ELAPSED!s / !WAIT_MAX!s^)
ping -n 3 127.0.0.1 >nul
set /a WAIT_ELAPSED+=2
goto :wait_ready_loop

:wait_ready_fail
echo error: Spring Boot did not become ready within !WAIT_MAX!s on port %PORT%
if exist "%LOG_FILE%" type "%LOG_FILE%"
if exist "%ERR_FILE%" type "%ERR_FILE%"
exit /b 1

:stop
call :ensure_dirs
set "STOP_PID="
if exist "%PID_FILE%" set /p STOP_PID=<"%PID_FILE%"
if not defined STOP_PID (
  call :pid_on_port
  set "STOP_PID=!PORT_PID!"
)
if not defined STOP_PID (
  echo auditmanager-service is not running
  exit /b 0
)
echo ==^> stopping auditmanager-service ^(%STOP_PID%^) on port %PORT%
taskkill /PID %STOP_PID% /T /F >nul 2>&1
del /q "%PID_FILE%" >nul 2>&1
echo stopped.
exit /b 0

:http_ok
set "HTTP_CODE=000"
set "HTTP_URL=%~1"
set "HTTP_CODE_FILE=%LOCAL_DIR%\http-code.txt"
curl.exe -sS -o NUL -w "%%{http_code}" --connect-timeout 2 --max-time 3 "%HTTP_URL%" > "%HTTP_CODE_FILE%" 2>nul
if exist "%HTTP_CODE_FILE%" (
  for /f "usebackq delims=" %%C in ("%HTTP_CODE_FILE%") do set "HTTP_CODE=%%C"
  del /q "%HTTP_CODE_FILE%" >nul 2>&1
)
if not defined HTTP_CODE set "HTTP_CODE=000"
if "!HTTP_CODE!"=="" set "HTTP_CODE=000"
exit /b 0

:smoke
call :ensure_dirs
echo ==^> waiting for auditmanager-service ^(up to 60s^)
set /a ELAPSED=0
:smoke_loop
if %ELAPSED% GEQ 60 goto :smoke_fail
if exist "%PID_FILE%" (
  call :is_running
  if errorlevel 1 (
    echo error: process exited. See %LOG_FILE%
    if exist "%LOG_FILE%" type "%LOG_FILE%"
    if exist "%ERR_FILE%" type "%ERR_FILE%"
    exit /b 1
  )
)
call :http_ok "%BASE%/actuator/health"
if "%HTTP_CODE%"=="200" goto :smoke_ok
ping -n 3 127.0.0.1 >nul
set /a ELAPSED+=2
goto :smoke_loop

:smoke_ok
echo healthy  %BASE%/actuator/health
call :http_ok "%BASE%/swagger-ui/index.html"
echo swagger  %BASE%/swagger-ui/index.html  HTTP %HTTP_CODE%
if not "%HTTP_CODE%"=="200" (
  echo error: swagger not healthy
  exit /b 1
)
echo smoke ok
call :print_endpoints
exit /b 0

:smoke_fail
echo error: not healthy. See %LOG_FILE%
if exist "%LOG_FILE%" type "%LOG_FILE%"
if exist "%ERR_FILE%" type "%ERR_FILE%"
exit /b 1

:all
echo ==^> all: init + test + start + smoke
call :init
if errorlevel 1 exit /b 1
call :test
if errorlevel 1 exit /b 1
call :start
if errorlevel 1 exit /b 1
call :smoke
exit /b %ERRORLEVEL%

:docker
call :init
if errorlevel 1 exit /b 1
where docker >nul 2>&1
if errorlevel 1 (
  echo error: docker is required on PATH
  exit /b 1
)
docker rm -f kernel-auditmanager-service >nul 2>&1
echo ==^> docker build %IMAGE%
docker build -t %IMAGE% "%MODULE_DIR%"
if errorlevel 1 exit /b 1
call :print_endpoints
docker run --rm -p %PORT%:8081 --name kernel-auditmanager-service -e active_profile_env=%SPRING_PROFILES_ACTIVE% -e spring_config_url_env=%SPRING_CLOUD_CONFIG_URI% -e spring_config_label_env=%SPRING_CLOUD_CONFIG_LABEL% -e JDK_JAVA_OPTIONS=%JDK_JAVA_OPTIONS% %IMAGE%
exit /b %ERRORLEVEL%

:kafka_up
where docker >nul 2>&1
if errorlevel 1 (
  echo error: docker is required on PATH
  exit /b 1
)
echo ==^> kafka up  advertised %KAFKA_BOOTSTRAP%
pushd "%COMPOSE_DIR%"
docker compose up -d --remove-orphans
set "RC=%ERRORLEVEL%"
if %RC%==0 docker compose ps
popd
if not %RC%==0 exit /b %RC%
echo broker ready on %KAFKA_BOOTSTRAP%
echo Kafka UI  http://127.0.0.1:8092
echo next:  set MOSIP_AUDIT_KAFKA_ENABLED=true
echo        %~nx0 start
echo        %~nx0 kafka-smoke
exit /b 0

:kafka_down
where docker >nul 2>&1
if errorlevel 1 (
  echo error: docker is required on PATH
  exit /b 1
)
echo ==^> kafka down
pushd "%COMPOSE_DIR%"
docker compose down
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%

:kafka_wipe
where docker >nul 2>&1
if errorlevel 1 (
  echo error: docker is required on PATH
  exit /b 1
)
echo ==^> kafka wipe ^(volumes^)
pushd "%COMPOSE_DIR%"
docker compose down -v
set "RC=%ERRORLEVEL%"
popd
if not %RC%==0 exit /b %RC%
goto :kafka_up

:kafka_smoke
call :ensure_dirs
where curl.exe >nul 2>&1
if errorlevel 1 (
  echo error: curl.exe is required on PATH
  exit /b 1
)
if not exist "%SAMPLE%" (
  echo error: missing %SAMPLE%
  exit /b 1
)
echo ==^> kafka-smoke  POST /audits then GET /audits/search
REM search from/to are server-local log_dtimes (no Z). POST actionTimeStamp is UTC .SSS'Z'.
for /f "usebackq delims=" %%I in (`powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd"`) do set "TODAY=%%I"
for /f "usebackq delims=" %%I in (`powershell -NoProfile -Command "(Get-Date).AddDays(1).ToString('yyyy-MM-dd')"`) do set "TOMORROW=%%I"
for /f "usebackq delims=" %%I in (`powershell -NoProfile -Command "[datetime]::UtcNow.ToString('s') + '.000Z'"`) do set "TS=%%I"
set "FROM=%TODAY%T00:00:00"
set "TO=%TOMORROW%T00:00:00"
set "BODY_FILE=%LOCAL_DIR%\kafka-smoke-body.json"
set "SEARCH_FILE=%LOCAL_DIR%\kafka-smoke-search.json"
powershell -NoProfile -Command "$c = Get-Content -Raw -LiteralPath '%SAMPLE%'; $c = $c -replace '2026-12-14T10:00:00.000Z','%TS%'; [IO.File]::WriteAllText('%BODY_FILE%', $c)"
if errorlevel 1 exit /b 1
echo ==^> POST %BASE%/audits
curl.exe -sS -o "%LOCAL_DIR%\kafka-smoke-post.json" -X POST "%BASE%/audits" -H "Content-Type: application/json" --data-binary "@%BODY_FILE%"
type "%LOCAL_DIR%\kafka-smoke-post.json"
echo.
findstr /I /C:"\"status\":true" "%LOCAL_DIR%\kafka-smoke-post.json" >nul
if errorlevel 1 (
  echo error: POST /audits did not return status true
  exit /b 1
)
echo POST status=true
echo ==^> GET %BASE%/audits/search?from=%FROM%^&to=%TO%
for /L %%N in (1,1,10) do (
  ping -n 3 127.0.0.1 >nul
  curl.exe -sS -o "%SEARCH_FILE%" "%BASE%/audits/search?from=%FROM%&to=%TO%&page=0&size=5"
  set "TOTAL=0"
  for /f "usebackq delims=" %%T in (`powershell -NoProfile -Command "(Get-Content -Raw -LiteralPath '%SEARCH_FILE%' | ConvertFrom-Json).response.total"`) do set "TOTAL=%%T"
  echo GET total=!TOTAL!
  if not "!TOTAL!"=="" if not "!TOTAL!"=="0" (
    echo kafka-smoke ok
    exit /b 0
  )
)
echo error: search empty after POST. Kafka writer may still be draining, or MOSIP_AUDIT_KAFKA_ENABLED is false.
exit /b 1
