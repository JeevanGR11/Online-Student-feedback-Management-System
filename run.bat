@echo off
setlocal EnableExtensions

REM ============================================================================
REM Online Student Feedback Management System - Windows Unified Launcher
REM Run from DEVOPS root folder in Windows PowerShell or CMD: .\run.bat
REM ============================================================================

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"
set "SFMS_ROOT=%ROOT_DIR%"
set "BACKEND_DIR=%ROOT_DIR%\StudentFeedbackSystem\backend"
set "FRONTEND_DIR=%ROOT_DIR%\StudentFeedbackSystem\frontend"
set "LOCAL_PROPS=%BACKEND_DIR%\src\main\resources\application-local.properties"

REM 1. Validate project directories exist
if not exist "%BACKEND_DIR%\pom.xml" (
    echo [ERROR] Backend pom.xml not found at "%BACKEND_DIR%\pom.xml".
    goto :fail
)
if not exist "%FRONTEND_DIR%\index.html" (
    echo [ERROR] Frontend index.html not found at "%FRONTEND_DIR%\index.html".
    goto :fail
)

REM 2. Load optional root .env DB/backend overrides (ignored by Git) if unset
if exist "%ROOT_DIR%\.env" (
    for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%ROOT_DIR%\.env") do (
        if /i not "%%A"=="FRONTEND_PORT" if not defined %%A set "%%A=%%B"
    )
)

REM 3. Auto-detect backend and frontend ports from existing project files
set "PORTS_TMP=%TEMP%\sfms_ports_%RANDOM%.txt"
powershell -NoProfile -Command "$root=$env:SFMS_ROOT; $appProps=Join-Path $root 'StudentFeedbackSystem\backend\src\main\resources\application.properties'; $feCfg=Join-Path $root 'StudentFeedbackSystem\frontend\js\config.js'; $readme=Join-Path $root 'README.md'; $be=$env:SERVER_PORT; if (-not $be) { $be='8080'; if (Test-Path $appProps) { $m=Select-String -Path $appProps -Pattern 'server\.port=\$\{SERVER_PORT:(\d+)\}' | Select-Object -First 1; if ($m) { $be=$m.Matches[0].Groups[1].Value } } }; $fe=$env:FRONTEND_PORT; if (-not $fe) { $cors=@(); if (Test-Path $appProps) { $cl=Select-String -Path $appProps -Pattern 'app\.cors\.allowed-origins=' | Select-Object -First 1; if ($cl) { $cors=[regex]::Matches($cl.Line,'localhost:(\d+)') | ForEach-Object { $_.Groups[1].Value } | Where-Object { $_ -ne $be } } }; $doc=$null; if (Test-Path $readme) { $rm=Select-String -Path $readme -Pattern 'http\.server\s+(\d+)' | Select-Object -First 1; if ($rm) { $doc=$rm.Matches[0].Groups[1].Value } }; $dev=@(); if (Test-Path $feCfg) { $dm=Select-String -Path $feCfg -Pattern 'devStaticPorts\s*=\s*\[([^\]]+)\]' | Select-Object -First 1; if ($dm) { $dev=[regex]::Matches($dm.Matches[0].Groups[1].Value,'\d+') | ForEach-Object { $_.Value } } }; if ($doc -and ($cors -contains $doc) -and ($dev -contains $doc)) { $fe=$doc } elseif ($cors.Count -gt 0) { $fe=($cors | Where-Object { $dev -contains $_ } | Select-Object -First 1); if (-not $fe) { $fe=$cors[0] } } elseif ($dev.Count -gt 0) { $fe=$dev[0] } else { $fe=$be } }; Write-Output ($be + ',' + $fe)" > "%PORTS_TMP%"
for /f "usebackq tokens=1,2 delims=," %%A in ("%PORTS_TMP%") do (
    set "SERVER_PORT=%%A"
    set "FRONTEND_PORT=%%B"
)
del /q "%PORTS_TMP%" >nul 2>&1

if not defined SERVER_PORT set "SERVER_PORT=8080"
if not defined FRONTEND_PORT set "FRONTEND_PORT=8000"
if not defined DB_HOST set "DB_HOST=localhost"
if not defined DB_PORT set "DB_PORT=3306"
if not defined DB_NAME set "DB_NAME=student_feedback_db"
if not defined DB_USERNAME set "DB_USERNAME=root"

echo.
echo ========================================
echo  ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM
echo ========================================
echo [INFO] Detected Backend Port  : %SERVER_PORT%
echo [INFO] Detected Frontend Port : %FRONTEND_PORT%

REM 4. Locate Java 17 (required by Spring Boot 3 / pom.xml)
set "FOUND_JAVA17="
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-17*") do set "FOUND_JAVA17=%%D"
if not defined FOUND_JAVA17 for /d %%D in ("C:\Program Files\Java\jdk-17*") do set "FOUND_JAVA17=%%D"
if not defined FOUND_JAVA17 for /d %%D in ("C:\Program Files\Microsoft\jdk-17*") do set "FOUND_JAVA17=%%D"

if defined FOUND_JAVA17 (
    set "JAVA_HOME=%FOUND_JAVA17%"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
    goto :check_java
)
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\Java\jdk-*") do set "JAVA_HOME=%%D"
    if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
)

:check_java
where java >nul 2>&1
if errorlevel 1 goto :no_java
echo [OK] Java 17 Ready (%JAVA_HOME%)

REM 5. Locate Maven
set "MVN_CMD="
where mvn.cmd >nul 2>&1
if not errorlevel 1 set "MVN_CMD=mvn.cmd"
if not defined MVN_CMD if exist "%BACKEND_DIR%\mvnw.cmd" set "MVN_CMD=%BACKEND_DIR%\mvnw.cmd"
if not defined MVN_CMD (
    for /d %%D in ("%USERPROFILE%\.m2\wrapper\dists\apache-maven-*") do (
        for /d %%H in ("%%D\*") do (
            if exist "%%H\bin\mvn.cmd" set "MVN_CMD=%%H\bin\mvn.cmd"
        )
    )
)
if not defined MVN_CMD goto :no_maven
echo [OK] Maven Ready (%MVN_CMD%)

REM 6. Locate Python for serving static HTML/CSS/JS frontend
set "PYTHON_CMD="
where python >nul 2>&1
if not errorlevel 1 set "PYTHON_CMD=python"
if not defined PYTHON_CMD if exist "C:\Program Files\Python314\python.exe" set "PYTHON_CMD=C:\Program Files\Python314\python.exe"
if not defined PYTHON_CMD goto :no_python
echo [OK] Frontend Server Ready (%PYTHON_CMD% -m http.server %FRONTEND_PORT%)

REM 7. Check MySQL availability on %DB_HOST%:%DB_PORT%
powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect($env:DB_HOST, [int]$env:DB_PORT, $null, $null); if (-not $ar.AsyncWaitHandle.WaitOne(2000, $false)) { exit 1 }; $c.EndConnect($ar); $c.Close(); exit 0 } catch { exit 1 }"
if errorlevel 1 goto :mysql_unreachable

REM Preserve existing MySQL password prompt when DB_PASSWORD and application-local.properties are absent
if exist "%LOCAL_PROPS%" goto :skip_pw_prompt
if defined DB_PASSWORD goto :skip_pw_prompt

set "PW_TMP=%TEMP%\sfms_pw_%RANDOM%.txt"
powershell -NoProfile -Command "if (-not [Console]::IsInputRedirected) { $s = Read-Host -AsSecureString ('Enter MySQL password for user ' + $env:DB_USERNAME + ' (leave blank if none)'); [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)) }" > "%PW_TMP%"
set /p DB_PASSWORD=<"%PW_TMP%"
del /q "%PW_TMP%" >nul 2>&1

:skip_pw_prompt
set "MYSQL_CLI="
where mysql.exe >nul 2>&1
if not errorlevel 1 set "MYSQL_CLI=mysql.exe"
if not defined MYSQL_CLI if exist "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" set "MYSQL_CLI=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

if exist "%LOCAL_PROPS%" goto :mysql_ready
if not defined MYSQL_CLI goto :mysql_ready
call :verify_mysql_auth
if errorlevel 1 goto :fail

:mysql_ready
echo [OK] MySQL Connected (%DB_HOST%:%DB_PORT%/%DB_NAME%)

REM 8. Ensure backend and frontend ports are free before launching separate windows
powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', [int]$env:SERVER_PORT, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(500, $false)) { $c.EndConnect($ar); $c.Close(); exit 0 }; exit 1 } catch { exit 1 }"
if not errorlevel 1 goto :port_busy_backend

powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', [int]$env:FRONTEND_PORT, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(500, $false)) { $c.EndConnect($ar); $c.Close(); exit 0 }; exit 1 } catch { exit 1 }"
if not errorlevel 1 goto :port_busy_frontend

REM 9. Start Spring Boot Backend & Static Frontend in separate terminal windows
echo.
echo [INFO] Launching SFMS Backend in a separate terminal window...
start "SFMS Backend (Spring Boot :%SERVER_PORT%)" /D "%BACKEND_DIR%" cmd /k ""%MVN_CMD%" spring-boot:run"

echo [INFO] Launching SFMS Frontend in a separate terminal window...
start "SFMS Frontend (HTTP :%FRONTEND_PORT%)" /D "%FRONTEND_DIR%" cmd /k ""%PYTHON_CMD%" -m http.server %FRONTEND_PORT%"

REM 10. Wait until BOTH backend (/api/health) and frontend (/index.html) actually respond HTTP 200
echo [INFO] Waiting for SFMS Backend and SFMS Frontend to finish starting...
powershell -NoProfile -Command "$bOk=$false; $fOk=$false; for ($i=1; $i -le 60; $i++) { if (-not $bOk) { try { $r = Invoke-WebRequest -Uri ('http://127.0.0.1:' + $env:SERVER_PORT + '/api/health') -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { $bOk=$true } } catch {} }; if (-not $fOk) { try { $r2 = Invoke-WebRequest -Uri ('http://127.0.0.1:' + $env:FRONTEND_PORT + '/index.html') -UseBasicParsing -TimeoutSec 2; if ($r2.StatusCode -eq 200) { $fOk=$true } } catch {} }; if ($bOk -and $fOk) { exit 0 }; Start-Sleep -Seconds 2 }; if (-not $bOk) { Write-Host ('[ERROR] SFMS Backend failed to start or did not respond on http://localhost:' + $env:SERVER_PORT + '/api/health.') }; if (-not $fOk) { Write-Host ('[ERROR] SFMS Frontend failed to start or did not respond on http://localhost:' + $env:FRONTEND_PORT + '/index.html.') }; exit 1"
if errorlevel 1 goto :startup_failed

REM 11. Display startup summary ONLY after both services are confirmed UP
set "BACKEND_URL=http://localhost:%SERVER_PORT%"
set "FRONTEND_URL=http://localhost:%FRONTEND_PORT%"

echo.
echo ========================================
echo  ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM
echo ========================================
echo [OK] MySQL Connected
echo [OK] SFMS Backend Started
echo [OK] SFMS Frontend Started
echo.
echo BACKEND:  %BACKEND_URL%
echo FRONTEND: %FRONTEND_URL%
echo.
echo OPEN PROJECT:
echo %FRONTEND_URL%
echo.

REM 12. Automatically open the frontend URL in the user's default browser
start "" "%FRONTEND_URL%"
exit /b 0

:verify_mysql_auth
set "MYSQL_PWD=%DB_PASSWORD%"
"%MYSQL_CLI%" -h "%DB_HOST%" -P "%DB_PORT%" -u "%DB_USERNAME%" -e "CREATE DATABASE IF NOT EXISTS %DB_NAME% CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" >nul 2>&1
set "MYSQL_AUTH_RC=%errorlevel%"
set "MYSQL_PWD="
if not "%MYSQL_AUTH_RC%"=="0" (
    echo.
    echo [ERROR] Cannot authenticate to MySQL on %DB_HOST%:%DB_PORT% as user '%DB_USERNAME%'.
    echo         Verify your password by running in PowerShell before .\run.bat:
    echo           $env:DB_PASSWORD = "your_mysql_password"
    echo           .\run.bat
    echo.
    exit /b 1
)
exit /b 0

:no_java
echo [ERROR] Java 17 was not found on PATH or standard JDK directories.
echo         Please install Eclipse Temurin / Oracle JDK 17 and retry.
goto :fail

:no_maven
echo [ERROR] Apache Maven was not found. Install Maven 3.9+ or add mvn.cmd to PATH.
goto :fail

:no_python
echo [ERROR] Python 3 was not found. Install Python 3 to serve the static frontend on port %FRONTEND_PORT%.
goto :fail

:mysql_unreachable
echo.
echo [ERROR] MySQL Server is NOT reachable on %DB_HOST%:%DB_PORT%.
echo         Start your MySQL 8.0 service before running this application:
echo           - Windows Services : Start "MySQL80"
echo           - Admin PowerShell : Start-Service MySQL80
echo.
goto :fail

:port_busy_backend
echo [ERROR] Backend port %SERVER_PORT% is already in use. Stop the existing backend process and retry.
goto :fail

:port_busy_frontend
echo [ERROR] Frontend port %FRONTEND_PORT% is already in use. Stop the existing frontend process and retry.
goto :fail

:startup_failed
echo [ERROR] Startup failed. Inspect the opened Backend/Frontend terminal windows for error details.
goto :fail

:fail
endlocal
exit /b 1
