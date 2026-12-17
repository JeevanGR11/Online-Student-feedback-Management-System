@echo off
setlocal
set "SFMS_ROOT=%~dp0"
if "%SFMS_ROOT:~-1%"=="\" set "SFMS_ROOT=%SFMS_ROOT:~0,-1%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$lines = Get-Content -LiteralPath '%~f0'; $idx = [Array]::IndexOf($lines, '#__SFMS_PS_START__'); if ($idx -lt 0) { Write-Host '[ERROR] Invalid launcher script.'; exit 1 }; $code = ($lines[($idx + 1)..($lines.Count - 1)] -join [Environment]::NewLine); & ([scriptblock]::Create($code)); exit $LASTEXITCODE"
exit /b %ERRORLEVEL%
#__SFMS_PS_START__

$ErrorActionPreference = "Stop"

$RootDir = $env:SFMS_ROOT
$BackendDir = Join-Path $RootDir "StudentFeedbackSystem\backend"
$FrontendDir = Join-Path $RootDir "StudentFeedbackSystem\frontend"
$AppProps = Join-Path $BackendDir "src\main\resources\application.properties"
$LocalProps = Join-Path $BackendDir "src\main\resources\application-local.properties"
$FrontendConfig = Join-Path $FrontendDir "js\config.js"
$RootReadme = Join-Path $RootDir "README.md"
$EnvFile = Join-Path $RootDir ".env"

function Write-Banner {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host " ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM" -ForegroundColor Cyan
    Write-Host "========================================" -ForegroundColor Cyan
}

function Load-DotEnvIfPresent {
    if (-not (Test-Path $EnvFile)) { return }
    foreach ($line in Get-Content -LiteralPath $EnvFile) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith("#")) { continue }
        $eqIdx = $trimmed.IndexOf("=")
        if ($eqIdx -le 0) { continue }
        $k = $trimmed.Substring(0, $eqIdx).Trim()
        $v = $trimmed.Substring($eqIdx + 1).Trim()
        if ($k -ieq "FRONTEND_PORT") { continue }
        if ([string]::IsNullOrEmpty([Environment]::GetEnvironmentVariable($k, "Process"))) {
            [Environment]::SetEnvironmentVariable($k, $v, "Process")
        }
    }
}

function Resolve-Port([string]$envName, [string]$fallback) {
    $val = [Environment]::GetEnvironmentVariable($envName, "Process")
    if (-not [string]::IsNullOrWhiteSpace($val)) { return $val.Trim() }
    return $fallback
}

function Detect-BackendPort {
    $p = Resolve-Port "SERVER_PORT" ""
    if ($p) { return $p }
    if (Test-Path $AppProps) {
        $m = Select-String -Path $AppProps -Pattern 'server\.port=\$\{SERVER_PORT:(\d+)\}' | Select-Object -First 1
        if ($m) { return $m.Matches[0].Groups[1].Value }
    }
    return "8080"
}

function Detect-FrontendPort([string]$bePort) {
    $p = Resolve-Port "FRONTEND_PORT" ""
    if ($p) { return $p }

    $corsPorts = @()
    if (Test-Path $AppProps) {
        $cLine = Select-String -Path $AppProps -Pattern 'app\.cors\.allowed-origins=' | Select-Object -First 1
        if ($cLine) {
            $corsPorts = [regex]::Matches($cLine.Line, 'localhost:(\d+)') |
                ForEach-Object { $_.Groups[1].Value } |
                Where-Object { $_ -ne $bePort }
        }
    }
    $docPort = $null
    if (Test-Path $RootReadme) {
        $rm = Select-String -Path $RootReadme -Pattern 'http\.server\s+(\d+)' | Select-Object -First 1
        if ($rm) { $docPort = $rm.Matches[0].Groups[1].Value }
    }
    $devPorts = @()
    if (Test-Path $FrontendConfig) {
        $dm = Select-String -Path $FrontendConfig -Pattern 'devStaticPorts\s*=\s*\[([^\]]+)\]' | Select-Object -First 1
        if ($dm) {
            $devPorts = [regex]::Matches($dm.Matches[0].Groups[1].Value, '\d+') | ForEach-Object { $_.Value }
        }
    }

    if ($docPort -and ($corsPorts -contains $docPort) -and ($devPorts -contains $docPort)) { return $docPort }
    if ($corsPorts.Count -gt 0) {
        $hit = $corsPorts | Where-Object { $devPorts -contains $_ } | Select-Object -First 1
        if ($hit) { return $hit }
        return $corsPorts[0]
    }
    if ($devPorts.Count -gt 0) { return $devPorts[0] }
    return "8000"
}

function Find-Java17Home {
    $candidates = @(
        "C:\Program Files\Eclipse Adoptium\jdk-17*",
        "C:\Program Files\Java\jdk-17*",
        "C:\Program Files\Microsoft\jdk-17*"
    )
    foreach ($pat in $candidates) {
        $match = Get-Item -Path $pat -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if ($match -and (Test-Path (Join-Path $match.FullName "bin\java.exe"))) {
            return $match.FullName
        }
    }
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
        return $env:JAVA_HOME
    }
    $cmd = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($cmd) {
        return (Split-Path (Split-Path $cmd.Source -Parent) -Parent)
    }
    return $null
}

function Find-MavenCmd {
    $cmd = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $mvnw = Join-Path $BackendDir "mvnw.cmd"
    if (Test-Path $mvnw) { return $mvnw }
    $wrapRoot = Join-Path $env:USERPROFILE ".m2\wrapper\dists"
    if (Test-Path $wrapRoot) {
        $found = Get-ChildItem -Path $wrapRoot -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) { return $found.FullName }
    }
    return $null
}

function Find-PythonCmd {
    foreach ($name in @("python.exe", "python3.exe")) {
        $cmd = Get-Command $name -ErrorAction SilentlyContinue
        if ($cmd -and ($cmd.Source -notmatch "WindowsApps\\python")) {
            return $cmd.Source
        }
    }
    $std = "C:\Program Files\Python314\python.exe"
    if (Test-Path $std) { return $std }
    return $null
}

function Find-MySqlCli {
    $cmd = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $std = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
    if (Test-Path $std) { return $std }
    return $null
}

function Test-TcpPort([string]$HostName, [int]$Port, [int]$TimeoutMs = 1500) {
    $client = $null
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $ar = $client.BeginConnect($HostName, $Port, $null, $null)
        if (-not $ar.AsyncWaitHandle.WaitOne($TimeoutMs, $false)) { return $false }
        $client.EndConnect($ar)
        return $true
    } catch {
        return $false
    } finally {
        if ($client) { try { $client.Close() } catch {} }
    }
}

function Check-And-HandlePort([int]$Port, [string]$ServiceLabel, [string]$SfmsPattern) {
    $listeners = @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
    if ($listeners.Count -eq 0) { return $true }

    $pids = $listeners | Select-Object -ExpandProperty OwningProcess -Unique | Where-Object { $_ -gt 4 }
    foreach ($procId in $pids) {
        $pInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $procId" -ErrorAction SilentlyContinue
        $pName = if ($pInfo) { $pInfo.Name } else { "Unknown" }
        $pCmd = if ($pInfo -and $pInfo.CommandLine) { $pInfo.CommandLine } else { "" }

        if ($pCmd -match $SfmsPattern) {
            Write-Host "[WARN] Port $Port is currently held by an existing SFMS $ServiceLabel process ($pName, PID $procId)." -ForegroundColor Yellow
            if ([Console]::IsInputRedirected) {
                Write-Host "[ERROR] Cannot prompt in non-interactive mode. Stop PID $procId and retry." -ForegroundColor Red
                return $false
            }
            $ans = Read-Host "Stop the existing SFMS $ServiceLabel process (PID $procId) and continue? (Y/N)"
            if ($ans -match '^(y|yes)$') {
                & taskkill /F /T /PID $procId >$null 2>&1
                Start-Sleep -Milliseconds 700
            } else {
                Write-Host "[ERROR] Port $Port is still in use. Startup cancelled." -ForegroundColor Red
                return $false
            }
        } else {
            Write-Host "[ERROR] Port $Port is already in use by an unrelated process: $pName (PID $procId)." -ForegroundColor Red
            Write-Host "        Free port $Port safely without terminating unrelated applications, then run .\run.bat again." -ForegroundColor Yellow
            return $false
        }
    }

    if (Test-TcpPort "127.0.0.1" $Port 500) {
        Write-Host "[ERROR] Port $Port is still occupied. Startup cancelled." -ForegroundColor Red
        return $false
    }
    return $true
}

function Stop-ProcessTree([System.Diagnostics.Process]$Proc) {
    if ($null -eq $Proc) { return }
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        if (-not $Proc.HasExited) {
            & taskkill /F /T /PID $($Proc.Id) >$null 2>&1
        }
    } catch {} finally {
        $ErrorActionPreference = $prevEap
    }
}

function Show-LogTail([string]$Label, [string]$OutPath, [string]$ErrPath) {
    foreach ($pair in @(@("stdout", $OutPath), @("stderr", $ErrPath))) {
        $kind = $pair[0]
        $path = $pair[1]
        if (Test-Path $path) {
            $lines = @(Get-Content -LiteralPath $path -Tail 25 -ErrorAction SilentlyContinue)
            if ($lines.Count -gt 0) {
                Write-Host "--- $Label ($kind last lines) ---" -ForegroundColor Yellow
                $lines | ForEach-Object { Write-Host $_ }
            }
        }
    }
}

# ---- Execution Starts Here ----
if (-not (Test-Path (Join-Path $BackendDir "pom.xml"))) {
    Write-Host "[ERROR] Backend pom.xml not found at $BackendDir" -ForegroundColor Red
    exit 1
}
if (-not (Test-Path (Join-Path $FrontendDir "index.html"))) {
    Write-Host "[ERROR] Frontend index.html not found at $FrontendDir" -ForegroundColor Red
    exit 1
}

Load-DotEnvIfPresent

$ServerPort = Detect-BackendPort
$FrontendPort = Detect-FrontendPort $ServerPort
$DbHost = Resolve-Port "DB_HOST" "localhost"
$DbPort = Resolve-Port "DB_PORT" "3306"
$DbName = Resolve-Port "DB_NAME" "student_feedback_db"
$DbUser = Resolve-Port "DB_USERNAME" "root"

[Environment]::SetEnvironmentVariable("SERVER_PORT", $ServerPort, "Process")
[Environment]::SetEnvironmentVariable("FRONTEND_PORT", $FrontendPort, "Process")
[Environment]::SetEnvironmentVariable("DB_HOST", $DbHost, "Process")
[Environment]::SetEnvironmentVariable("DB_PORT", $DbPort, "Process")
[Environment]::SetEnvironmentVariable("DB_NAME", $DbName, "Process")
[Environment]::SetEnvironmentVariable("DB_USERNAME", $DbUser, "Process")

Write-Banner
Write-Host "[INFO] Detected Backend Port  : $ServerPort"
Write-Host "[INFO] Detected Frontend Port : $FrontendPort"

$JavaHome = Find-Java17Home
if (-not $JavaHome) {
    Write-Host "[ERROR] Java 17 was not found. Install JDK 17 and try again." -ForegroundColor Red
    exit 1
}
$env:JAVA_HOME = $JavaHome
$env:PATH = (Join-Path $JavaHome "bin") + ";" + $env:PATH
Write-Host "[OK] Java 17 Ready ($JavaHome)" -ForegroundColor Green

$MvnCmd = Find-MavenCmd
if (-not $MvnCmd) {
    Write-Host "[ERROR] Maven (mvn.cmd) was not found." -ForegroundColor Red
    exit 1
}
Write-Host "[OK] Maven Ready ($MvnCmd)" -ForegroundColor Green

$PythonCmd = Find-PythonCmd
if (-not $PythonCmd) {
    Write-Host "[ERROR] Python 3 was not found. Install Python 3 to serve the static frontend." -ForegroundColor Red
    exit 1
}
Write-Host "[OK] Python Frontend Server Ready ($PythonCmd -m http.server $FrontendPort)" -ForegroundColor Green

# MySQL TCP & database verification
if (-not (Test-TcpPort $DbHost ([int]$DbPort) 2000)) {
    Write-Host ""
    Write-Host "[ERROR] MySQL Server is NOT reachable on ${DbHost}:${DbPort}." -ForegroundColor Red
    Write-Host "        Start MySQL 8.0 before launching (e.g. Start-Service MySQL80)." -ForegroundColor Yellow
    exit 1
}

$hasLocalProps = Test-Path $LocalProps
if (-not $hasLocalProps -and [string]::IsNullOrEmpty($env:DB_PASSWORD)) {
    if (-not [Console]::IsInputRedirected) {
        $sec = Read-Host -AsSecureString "Enter MySQL password for user '$DbUser' (press Enter if empty)"
        $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
        try {
            $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
        } finally {
            [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
        }
    }
}

$MySqlCli = Find-MySqlCli
if (-not $hasLocalProps -and $MySqlCli) {
    $sqlCheck = "CREATE DATABASE IF NOT EXISTS ``$DbName`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; USE ``$DbName``; SELECT 1;"
    $prevPwd = $env:MYSQL_PWD
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $env:MYSQL_PWD = $env:DB_PASSWORD
        $errOut = cmd /c """$MySqlCli"" -h $DbHost -P $DbPort -u $DbUser -e ""$sqlCheck"" 2>&1"
        if ($LASTEXITCODE -ne 0) {
            Write-Host ""
            Write-Host "[ERROR] Failed to connect to MySQL database '$DbName' on ${DbHost}:${DbPort} as '$DbUser'." -ForegroundColor Red
            $errText = ($errOut | Out-String).Trim()
            if ($errText) {
                $cleanErr = ($errText -split "`r?`n" | Where-Object { $_ -notmatch 'Using a password on the command line' }) -join " "
                if ($cleanErr) { Write-Host "        Details: $cleanErr" -ForegroundColor Yellow }
            }
            Write-Host "        Check your MySQL password or ensure user '$DbUser' has access." -ForegroundColor Yellow
            exit 1
        }
    } finally {
        $ErrorActionPreference = $prevEap
        $env:MYSQL_PWD = $prevPwd
    }
}
Write-Host "[OK] MySQL Connected ($DbHost`:$DbPort/$DbName)" -ForegroundColor Green

# Check existing processes safely without killing unrelated apps
if (-not (Check-And-HandlePort ([int]$ServerPort) "Backend" "StudentFeedbackSystem|student-feedback-system|spring-boot:run")) {
    exit 1
}
if (-not (Check-And-HandlePort ([int]$FrontendPort) "Frontend" "http\.server\s+$FrontendPort|StudentFeedbackSystem")) {
    exit 1
}

$beOut = Join-Path $env:TEMP "sfms-backend-out.log"
$beErr = Join-Path $env:TEMP "sfms-backend-err.log"
$feOut = Join-Path $env:TEMP "sfms-frontend-out.log"
$feErr = Join-Path $env:TEMP "sfms-frontend-err.log"
Remove-Item $beOut, $beErr, $feOut, $feErr -Force -ErrorAction SilentlyContinue

$backendProc = $null
$frontendProc = $null
$runningCleanly = $false
$prevTreatCtrlC = [Console]::TreatControlCAsInput

try {
    Write-Host "[INFO] Starting SFMS Spring Boot backend on http://localhost:$ServerPort ..."
    $backendProc = Start-Process -FilePath "cmd.exe" `
        -ArgumentList @("/c", """$MvnCmd"" spring-boot:run") `
        -WorkingDirectory $BackendDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $beOut `
        -RedirectStandardError $beErr `
        -PassThru

    Write-Host "[INFO] Starting SFMS Python frontend server on http://localhost:$FrontendPort ..."
    $frontendProc = Start-Process -FilePath $PythonCmd `
        -ArgumentList @("-m", "http.server", "$FrontendPort") `
        -WorkingDirectory $FrontendDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $feOut `
        -RedirectStandardError $feErr `
        -PassThru

    Write-Host "[INFO] Waiting for both servers to respond..."
    $backendUp = $false
    $frontendUp = $false
    $maxAttempts = 75

    for ($i = 1; $i -le $maxAttempts; $i++) {
        if ($backendProc.HasExited) {
            Write-Host "[ERROR] SFMS Backend exited unexpectedly (exit code $($backendProc.ExitCode))." -ForegroundColor Red
            Show-LogTail "SFMS Backend" $beOut $beErr
            exit 1
        }
        if ($frontendProc.HasExited) {
            Write-Host "[ERROR] SFMS Frontend exited unexpectedly (exit code $($frontendProc.ExitCode))." -ForegroundColor Red
            Show-LogTail "SFMS Frontend" $feOut $feErr
            exit 1
        }

        if (-not $backendUp) {
            try {
                $res = Invoke-WebRequest -Uri "http://127.0.0.1:$ServerPort/api/health" -UseBasicParsing -TimeoutSec 2
                if ($res.StatusCode -eq 200) { $backendUp = $true }
            } catch {}
        }
        if (-not $frontendUp) {
            try {
                $res2 = Invoke-WebRequest -Uri "http://127.0.0.1:$FrontendPort/index.html" -UseBasicParsing -TimeoutSec 2
                if ($res2.StatusCode -eq 200) { $frontendUp = $true }
            } catch {}
        }

        if ($backendUp -and $frontendUp) { break }
        Start-Sleep -Seconds 2
    }

    if (-not ($backendUp -and $frontendUp)) {
        if (-not $backendUp) {
            Write-Host "[ERROR] SFMS Backend failed to respond on http://localhost:$ServerPort/api/health." -ForegroundColor Red
            Show-LogTail "SFMS Backend" $beOut $beErr
        }
        if (-not $frontendUp) {
            Write-Host "[ERROR] SFMS Frontend failed to respond on http://localhost:$FrontendPort/index.html." -ForegroundColor Red
            Show-LogTail "SFMS Frontend" $feOut $feErr
        }
        exit 1
    }

    $BackendUrl = "http://localhost:$ServerPort"
    $FrontendUrl = "http://localhost:$FrontendPort"

    Write-Host ""
    Write-Host "========================================" -ForegroundColor Green
    Write-Host " ONLINE STUDENT FEEDBACK MANAGEMENT SYSTEM" -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Green
    Write-Host "[OK] MySQL Connected" -ForegroundColor Green
    Write-Host "[OK] SFMS Backend Started" -ForegroundColor Green
    Write-Host "[OK] SFMS Frontend Started" -ForegroundColor Green
    Write-Host ""
    Write-Host "BACKEND:  $BackendUrl"
    Write-Host "FRONTEND: $FrontendUrl"
    Write-Host ""
    Write-Host "OPEN PROJECT:"
    Write-Host "$FrontendUrl" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "[INFO] Opening $FrontendUrl in default browser..."
    Start-Process $FrontendUrl

    Write-Host "[INFO] Both servers are running in the background. Press Ctrl+C to stop both servers cleanly." -ForegroundColor DarkGray
    $runningCleanly = $true

    if (-not [Console]::IsInputRedirected) {
        [Console]::TreatControlCAsInput = $true
    }

    while ($true) {
        if ($backendProc.HasExited) {
            Write-Host ""
            Write-Host "[ERROR] SFMS Backend stopped unexpectedly (exit code $($backendProc.ExitCode))." -ForegroundColor Red
            Show-LogTail "SFMS Backend" $beOut $beErr
            exit 1
        }
        if ($frontendProc.HasExited) {
            Write-Host ""
            Write-Host "[ERROR] SFMS Frontend stopped unexpectedly (exit code $($frontendProc.ExitCode))." -ForegroundColor Red
            Show-LogTail "SFMS Frontend" $feOut $feErr
            exit 1
        }

        if (-not [Console]::IsInputRedirected -and [Console]::KeyAvailable) {
            $key = [Console]::ReadKey($true)
            if (($key.Modifiers -band [ConsoleModifiers]::Control) -and ($key.Key -eq [ConsoleKey]::C)) {
                Write-Host ""
                Write-Host "[INFO] Ctrl+C received. Stopping SFMS Backend and Frontend..." -ForegroundColor Yellow
                break
            }
        }
        Start-Sleep -Milliseconds 300
    }
} finally {
    try { [Console]::TreatControlCAsInput = $prevTreatCtrlC } catch {}
    Stop-ProcessTree $frontendProc
    Stop-ProcessTree $backendProc
    if ($runningCleanly) {
        Write-Host "[OK] SFMS Backend and Frontend stopped cleanly." -ForegroundColor Green
    } else {
        Write-Host "[INFO] Cleaned up background processes." -ForegroundColor DarkGray
    }
}
exit 0
