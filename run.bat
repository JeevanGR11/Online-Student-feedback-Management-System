@echo off
setlocal EnableExtensions

REM ============================================================================
REM Online Student Feedback Management System - Windows Unified Launcher
REM Run from Windows PowerShell or CMD: .\run.bat
REM ============================================================================

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"
set "BACKEND_DIR=%ROOT_DIR%\StudentFeedbackSystem\backend"
set "FRONTEND_DIR=%ROOT_DIR%\StudentFeedbackSystem\frontend"
set "LOCAL_PROPS=%BACKEND_DIR%\src\main\resources\application-local.properties"

echo.
echo ============================================================================
echo   Online Student Feedback Management System - Local Launcher
echo ============================================================================
echo.

REM 1. Validate project directories exist
if not exist "%BACKEND_DIR%\pom.xml" (
    echo [ERROR] Backend pom.xml not found at "%BACKEND_DIR%\pom.xml".
    goto :fail
)
if not exist "%FRONTEND_DIR%\index.html" (
    echo [ERROR] Frontend index.html not found at "%FRONTEND_DIR%\index.html".
    goto :fail
)

REM 2. Load optional root .env overrides (ignored by Git) if variables are unset
if exist "%ROOT_DIR%\.env" (
    for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%ROOT_DIR%\.env") do (
        if not defined %%A set "%%A=%%B"
    )
)

if not defined SERVER_PORT set "SERVER_PORT=8080"
if not defined FRONTEND_PORT set "FRONTEND_PORT=8000"
if not defined DB_HOST set "DB_HOST=localhost"
if not defined DB_PORT set "DB_PORT=3306"
if not defined DB_NAME set "DB_NAME=student_feedback_db"
if not defined DB_USERNAME set "DB_USERNAME=root"

REM 3. Locate Java 17 (required by Spring Boot 3 / pom.xml)
set "FOUND_JAVA17="
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-17*") do set "FOUND_JAVA17=%%D"
if not defined FOUND_JAVA17 for /d %%D in ("C:\Program Files\Java\jdk-17*") do set "FOUND_JAVA17=%%D"
if not defined FOUND_JAVA17 for /d %%D in ("C:\Program Files\Microsoft\jdk-17*") do set "FOUND_JAVA17=%%D"

if defined FOUND_JAVA17 (
    set "JAVA_HOME=%FOUND_JAVA17%"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
) else if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\Java\jdk-*") do set "JAVA_HOME=%%D"
    if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
)

where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java 17+ was not found on PATH or standard JDK directories.
    echo         Please install Eclipse Temurin / Oracle JDK 17 and retry.
    goto :fail
)
echo [OK] Using JAVA_HOME: %JAVA_HOME%

REM 4. Locate Maven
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
if not defined MVN_CMD (
    echo [ERROR] Apache Maven was not found. Install Maven 3.9+ or add mvn.cmd to PATH.
    goto :fail
)
echo [OK] Using Maven    : %MVN_CMD%

REM 5. Locate Python for serving static HTML/CSS/JS frontend
set "PYTHON_CMD="
where python >nul 2>&1
if not errorlevel 1 set "PYTHON_CMD=python"
if not defined PYTHON_CMD if exist "C:\Program Files\Python314\python.exe" set "PYTHON_CMD=C:\Program Files\Python314\python.exe"
if not defined PYTHON_CMD (
    echo [ERROR] Python was not found. Install Python 3 to serve the static frontend on port %FRONTEND_PORT%.
    goto :fail
)
echo [OK] Using Python   : %PYTHON_CMD%

REM 6. Check MySQL availability on %DB_HOST%:%DB_PORT%
echo.
echo [INFO] Checking MySQL availability at %DB_HOST%:%DB_PORT%...
powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('%DB_HOST%', %DB_PORT%, $null, $null); if (-not $ar.AsyncWaitHandle.WaitOne(2000, $false)) { exit 1 }; $c.EndConnect($ar); $c.Close(); exit 0 } catch { exit 1 }"
if errorlevel 1 (
    echo.
    echo [ERROR] MySQL Server is NOT reachable on %DB_HOST%:%DB_PORT%.
    echo         Please start your MySQL 8.0 service before running this application:
    echo           - Windows Services : Start "MySQL80"
    echo           - Admin PowerShell : Start-Service MySQL80
    echo.
    goto :fail
)
echo [OK] MySQL port %DB_PORT% is listening on %DB_HOST%.

REM Prompt securely if DB_PASSWORD is unset and application-local.properties does not exist
if not exist "%LOCAL_PROPS%" if not defined DB_PASSWORD (
    for /f "usebackq delims=" %%P in (`powershell -NoProfile -Command "if ([Console]::IsInputRedirected) { '' } else { $s = Read-Host -AsSecureString 'Enter MySQL password for user %DB_USERNAME% (leave blank if none)'; [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)) }"`) do (
        set "DB_PASSWORD=%%P"
    )
)

REM Verify MySQL authentication and ensure database exists if mysql.exe is available
set "MYSQL_CLI="
where mysql.exe >nul 2>&1
if not errorlevel 1 set "MYSQL_CLI=mysql.exe"
if not defined MYSQL_CLI if exist "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" set "MYSQL_CLI=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

if defined MYSQL_CLI if not exist "%LOCAL_PROPS%" (
    call :verify_mysql_auth
    if errorlevel 1 goto :fail
)

REM 7. Ensure backend and frontend ports are free before opening windows
powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', %SERVER_PORT%, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(500, $false)) { $c.EndConnect($ar); $c.Close(); exit 0 }; exit 1 } catch { exit 1 }"
if not errorlevel 1 (
    echo [ERROR] Port %SERVER_PORT% is already in use. Stop the existing backend process and retry.
    goto :fail
)
powershell -NoProfile -Command "try { $c = New-Object System.Net.Sockets.TcpClient; $ar = $c.BeginConnect('127.0.0.1', %FRONTEND_PORT%, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(500, $false)) { $c.EndConnect($ar); $c.Close(); exit 0 }; exit 1 } catch { exit 1 }"
if not errorlevel 1 (
    echo [ERROR] Port %FRONTEND_PORT% is already in use. Stop the existing frontend process and retry.
    goto :fail
)

REM 8. Start Spring Boot Backend & Static Frontend in separate terminal windows
echo.
echo [INFO] Launching Spring Boot Backend window on http://localhost:%SERVER_PORT% ...
start "SFMS Backend (Spring Boot :%SERVER_PORT%)" /D "%BACKEND_DIR%" cmd /k ""%MVN_CMD%" spring-boot:run"

echo [INFO] Launching Static Frontend window on http://localhost:%FRONTEND_PORT% ...
start "SFMS Frontend (HTTP :%FRONTEND_PORT%)" /D "%FRONTEND_DIR%" cmd /k ""%PYTHON_CMD%" -m http.server %FRONTEND_PORT%"

REM 9. Wait until both backend (/api/health) and frontend (/index.html) respond HTTP 200
echo.
echo [INFO] Waiting for Backend (:%SERVER_PORT%) and Frontend (:%FRONTEND_PORT%) to become ready...
powershell -NoProfile -Command "$bOk=$false; $fOk=$false; for ($i=1; $i -le 60; $i++) { if (-not $bOk) { try { $r = Invoke-WebRequest -Uri 'http://127.0.0.1:%SERVER_PORT%/api/health' -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { $bOk=$true; Write-Host '[OK] Backend API is UP.' } } catch {} }; if (-not $fOk) { try { $r2 = Invoke-WebRequest -Uri 'http://127.0.0.1:%FRONTEND_PORT%/index.html' -UseBasicParsing -TimeoutSec 2; if ($r2.StatusCode -eq 200) { $fOk=$true; Write-Host '[OK] Frontend HTTP server is UP.' } } catch {} }; if ($bOk -and $fOk) { exit 0 }; Start-Sleep -Seconds 2 }; if (-not $bOk) { Write-Host '[ERROR] Backend did not become ready within 120 seconds. Check the SFMS Backend window.' }; if (-not $fOk) { Write-Host '[ERROR] Frontend did not become ready within 120 seconds. Check the SFMS Frontend window.' }; exit 1"
if errorlevel 1 (
    echo [ERROR] Startup check failed. Inspect the opened Backend/Frontend terminal windows for errors.
    goto :fail
)

REM 10. Open application automatically in Chrome (or default browser fallback)
set "APP_URL=http://localhost:%FRONTEND_PORT%/index.html"
set "CHROME_EXE="
if exist "C:\Program Files\Google\Chrome\Application\chrome.exe" set "CHROME_EXE=C:\Program Files\Google\Chrome\Application\chrome.exe"
if not defined CHROME_EXE if exist "C:\Program Files (x86)\Google\Chrome\Application\chrome.exe" set "CHROME_EXE=C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"
if not defined CHROME_EXE if exist "%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe" set "CHROME_EXE=%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"

echo.
echo [INFO] Opening %APP_URL% in Chrome...
if defined CHROME_EXE (
    start "" "%CHROME_EXE%" "%APP_URL%"
) else (
    start "" "%APP_URL%"
)

echo.
echo ============================================================================
echo   Application Started Successfully!
echo   Frontend URL : http://localhost:%FRONTEND_PORT%/index.html
echo   Backend API  : http://localhost:%SERVER_PORT%/api/health
echo   Close the two opened terminal windows when finished to stop the servers.
echo ============================================================================
echo.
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
echo [OK] MySQL connection verified and database '%DB_NAME%' is ready.
exit /b 0

:fail
endlocal
exit /b 1
