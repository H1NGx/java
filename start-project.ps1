param(
    [switch]$NoBrowser
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendDir = Join-Path $ProjectRoot "backend"
$FrontendDir = Join-Path $ProjectRoot "frontend"
$BackendOutLog = Join-Path $ProjectRoot "backend-run.log"
$BackendErrLog = Join-Path $ProjectRoot "backend-run-error.log"
$FrontendOutLog = Join-Path $ProjectRoot "frontend-run.log"
$FrontendErrLog = Join-Path $ProjectRoot "frontend-run-error.log"

$DownloadMap = [ordered]@{
    "JDK 21" = "https://www.oracle.com/java/technologies/downloads/#java21"
    "Maven 3.9+" = "https://maven.apache.org/download.cgi"
    "Node.js 18+" = "https://nodejs.org/"
    "MySQL 8.0+" = "https://dev.mysql.com/downloads/mysql/"
    "Redis for Windows" = "https://github.com/tporadowski/redis/releases"
}

function Write-Step([string]$Message) {
    Write-Host ""
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Fail-WithUrls([string[]]$MissingItems) {
    Write-Host ""
    Write-Host "Missing required dependencies. Project startup aborted." -ForegroundColor Red
    foreach ($item in $MissingItems) {
        Write-Host " - $item" -ForegroundColor Yellow
        if ($DownloadMap.Contains($item)) {
            Write-Host "   Download: $($DownloadMap[$item])"
        }
    }
    exit 1
}

function Test-Command([string]$Name) {
    return $null -ne (Get-Command $Name -ErrorAction SilentlyContinue)
}

function Get-JavaMajorVersion {
    $text = (cmd /c "java -version 2>&1" | Out-String)
    if ($text -match 'version "(\d+)') {
        return [int]$Matches[1]
    }
    return 0
}

function Get-NodeMajorVersion {
    $output = & node -v 2>&1
    if ($LASTEXITCODE -ne 0) {
        return 0
    }
    $text = ($output | Out-String).Trim()
    if ($text -match '^v(\d+)') {
        return [int]$Matches[1]
    }
    return 0
}

function Test-TcpPort([int]$Port) {
    try {
        $result = Test-NetConnection -ComputerName 127.0.0.1 -Port $Port -WarningAction SilentlyContinue
        return [bool]$result.TcpTestSucceeded
    } catch {
        return $false
    }
}

function Wait-HttpReady([string]$Url, [int]$TimeoutSeconds = 90) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 3
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                return $true
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    } while ((Get-Date) -lt $deadline)
    return $false
}

function Find-ServiceByKeyword([string]$Keyword) {
    return Get-Service | Where-Object {
        $_.Name -match $Keyword -or $_.DisplayName -match $Keyword
    } | Select-Object -First 1
}

function Ensure-ServiceRunning([string]$Keyword, [string]$FriendlyName) {
    $service = Find-ServiceByKeyword $Keyword
    if (-not $service) {
        throw "$FriendlyName service is not installed."
    }
    if ($service.Status -ne "Running") {
        Write-Host "Starting service: $($service.Name)"
        Start-Service -Name $service.Name
        $service.WaitForStatus("Running", [TimeSpan]::FromSeconds(30))
    }
}

function Ensure-FrontendDependencies {
    $nodeModules = Join-Path $FrontendDir "node_modules"
    if (-not (Test-Path -LiteralPath $nodeModules)) {
        Write-Step "Running npm install"
        & npm.cmd install
        if ($LASTEXITCODE -ne 0) {
            throw "npm install failed."
        }
    }
}

function Ensure-DatabaseInitialized {
    $check = cmd /c "mysql -uroot -p123456 --protocol=TCP -h127.0.0.1 -P3306 -N -e ""SHOW DATABASES LIKE 'emr';"" 2>nul"
    if (($check | Out-String).Trim() -eq "emr") {
        Write-Host "Database emr already exists. Skipping initialization."
        return
    }

    Write-Step "Initializing database"
    $tempFinal = Join-Path $env:TEMP "ehealth-final-database.sql"
    Copy-Item -LiteralPath (Join-Path $BackendDir "src\main\resources\sql\final-database.sql") -Destination $tempFinal -Force

    cmd /c "mysql -uroot -p123456 --default-character-set=utf8mb4 -e ""source $($tempFinal -replace '\','/')"" 2>nul" | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "final-database.sql failed. Check whether MySQL root password is 123456."
    }
}

function Start-Backend {
    if (Test-TcpPort 8080) {
        Write-Host "Backend is already running on port 8080."
        return
    }

    Write-Step "Starting backend"
    if (Test-Path -LiteralPath $BackendOutLog) { Remove-Item -LiteralPath $BackendOutLog -Force }
    if (Test-Path -LiteralPath $BackendErrLog) { Remove-Item -LiteralPath $BackendErrLog -Force }

    $mavenCmd = $null
    $mavenArgs = @("spring-boot:run")
    if (Test-Command "mvn.cmd") {
        $mavenCmd = "mvn.cmd"
    } elseif (Test-Path -LiteralPath (Join-Path $BackendDir "mvnw.cmd")) {
        $mavenCmd = (Join-Path $BackendDir "mvnw.cmd")
    } else {
        throw "Neither Maven nor Maven Wrapper was found."
    }

    Start-Process -WindowStyle Hidden -FilePath $mavenCmd -ArgumentList $mavenArgs `
        -WorkingDirectory $BackendDir `
        -RedirectStandardOutput $BackendOutLog `
        -RedirectStandardError $BackendErrLog | Out-Null

    if (-not (Wait-HttpReady "http://localhost:8080/api/auth/departments" 120)) {
        throw "Backend startup timed out. Check backend-run.log and backend-run-error.log."
    }
}

function Start-Frontend {
    if (Test-TcpPort 3000) {
        Write-Host "Frontend is already running on port 3000."
        return
    }

    Write-Step "Starting frontend"
    if (Test-Path -LiteralPath $FrontendOutLog) { Remove-Item -LiteralPath $FrontendOutLog -Force }
    if (Test-Path -LiteralPath $FrontendErrLog) { Remove-Item -LiteralPath $FrontendErrLog -Force }

    Start-Process -WindowStyle Hidden -FilePath "npm.cmd" `
        -ArgumentList @("run", "dev", "--", "--host", "0.0.0.0", "--port", "3000") `
        -WorkingDirectory $FrontendDir `
        -RedirectStandardOutput $FrontendOutLog `
        -RedirectStandardError $FrontendErrLog | Out-Null

    if (-not (Wait-HttpReady "http://localhost:3000/" 120)) {
        throw "Frontend startup timed out. Check frontend-run.log and frontend-run-error.log."
    }
}

Write-Step "Checking dependencies"
$missing = New-Object System.Collections.Generic.List[string]

if (-not (Test-Command "java")) {
    $missing.Add("JDK 21")
} elseif ((Get-JavaMajorVersion) -lt 21) {
    $missing.Add("JDK 21")
}

if (-not (Test-Command "node")) {
    $missing.Add("Node.js 18+")
} elseif ((Get-NodeMajorVersion) -lt 18) {
    $missing.Add("Node.js 18+")
}

if (-not (Test-Command "npm.cmd")) {
    $missing.Add("Node.js 18+")
}

if (-not (Test-Command "mvn.cmd") -and -not (Test-Path -LiteralPath (Join-Path $BackendDir "mvnw.cmd"))) {
    $missing.Add("Maven 3.9+")
}

if (-not (Test-Command "mysql.exe")) {
    $missing.Add("MySQL 8.0+")
}

if (-not (Test-Command "redis-server.exe")) {
    $missing.Add("Redis for Windows")
}

if ($missing.Count -gt 0) {
    Fail-WithUrls ($missing | Select-Object -Unique)
}

Write-Step "Checking administrator mode"
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).
    IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $isAdmin) {
    Write-Host "Current session is not elevated. If a service cannot be started, rerun this script as Administrator." -ForegroundColor Yellow
}

Write-Step "Starting MySQL and Redis services"
Ensure-ServiceRunning "mysql" "MySQL"
Ensure-ServiceRunning "redis" "Redis"

if (-not (Test-TcpPort 3306)) {
    throw "MySQL port 3306 is not ready."
}
if (-not (Test-TcpPort 6379)) {
    throw "Redis port 6379 is not ready."
}

Ensure-DatabaseInitialized

Push-Location $FrontendDir
try {
    Ensure-FrontendDependencies
} finally {
    Pop-Location
}

Start-Backend
Start-Frontend

Write-Step "Project is ready"
Write-Host "Frontend: http://localhost:3000"
Write-Host "Backend : http://localhost:8080"
Write-Host "Backend log : $BackendOutLog"
Write-Host "Frontend log: $FrontendOutLog"

if (-not $NoBrowser) {
    Start-Process "http://localhost:3000/"
}
