# Occupi Deployment Script (Windows PowerShell)
# This script builds the application and deploys it to the server

param(
    [string]$ServerIP = "<server-ip>",
    [string]$ServerUser = "ubuntu",
    [string]$SshKeyPath = "",
    [switch]$BuildOnly
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

Write-Host "=== Occupi Deployment ===" -ForegroundColor Cyan

# Step 1: Build Frontend
Write-Host "`n[1/4] Building React Frontend..." -ForegroundColor Yellow
Set-Location "$ProjectRoot\frontend"

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing npm dependencies..."
    npm install
}

Write-Host "Building frontend assets..."
npm run build:spring

# Step 2: Build Backend (Spring Boot JAR)
Write-Host "`n[2/4] Building Spring Boot Application..." -ForegroundColor Yellow
Set-Location $ProjectRoot

.\gradlew.bat :backend:core-service:bootJar

$JarFile = Get-ChildItem -Path "$ProjectRoot\backend\core-service\build\libs\*.jar" | Where-Object { $_.Name -notmatch "plain" } | Select-Object -First 1

if (-not $JarFile) {
    Write-Error "JAR file not found in backend/core-service/build/libs/"
    exit 1
}

Write-Host "Built: $($JarFile.Name)" -ForegroundColor Green

if ($BuildOnly) {
    Write-Host "`nBuild complete! JAR location: $($JarFile.FullName)" -ForegroundColor Green
    exit 0
}

# Step 3: Prepare deployment package
Write-Host "`n[3/4] Preparing deployment package..." -ForegroundColor Yellow
$DeployDir = "$ProjectRoot\deploy\package"
New-Item -ItemType Directory -Force -Path $DeployDir | Out-Null

# Copy files to deploy package
Copy-Item $JarFile.FullName "$DeployDir\occupi.jar" -Force
Copy-Item "$ProjectRoot\deploy\occupi.service" "$DeployDir\" -Force
Copy-Item "$ProjectRoot\deploy\setup-server.sh" "$DeployDir\" -Force

# Copy data files
New-Item -ItemType Directory -Force -Path "$DeployDir\data" | Out-Null
Copy-Item "$ProjectRoot\backend\core-service\src\main\resources\jsonData\buildingData\BuildingData.json" "$DeployDir\data\" -Force
Copy-Item "$ProjectRoot\backend\core-service\src\main\resources\jsonData\reservationData\ReservationData.json" "$DeployDir\data\" -Force
Copy-Item "$ProjectRoot\backend\core-service\src\main\resources\jsonData\sensorData\SensorData.json" "$DeployDir\data\" -Force
Copy-Item "$ProjectRoot\backend\core-service\src\main\resources\jsonData\historyData\HistoryData.json" "$DeployDir\data\" -Force

Write-Host "Deployment package created at: $DeployDir" -ForegroundColor Green

# Step 4: Upload to server
Write-Host "`n[4/4] Uploading to server $ServerIP..." -ForegroundColor Yellow
Write-Host "Uploading package to /tmp/occupi (non-root safe path)..." -ForegroundColor Gray

if ([string]::IsNullOrWhiteSpace($SshKeyPath)) {
    $ScpCommand = "scp -r `"$DeployDir\*`" `"${ServerUser}@${ServerIP}:/tmp/occupi/`""
    $SshCommand = "ssh ${ServerUser}@${ServerIP}"
}
else {
    $ScpCommand = "scp -i `"$SshKeyPath`" -r `"$DeployDir\*`" `"${ServerUser}@${ServerIP}:/tmp/occupi/`""
    $SshCommand = "ssh -i `"$SshKeyPath`" ${ServerUser}@${ServerIP}"
}

# Use SCP to upload files
Invoke-Expression $ScpCommand

Write-Host "`n=== Deployment Complete ===" -ForegroundColor Green
Write-Host @"

Files uploaded to server. Now SSH into your server and run:

    $SshCommand
    sudo mkdir -p /opt/occupi /tmp/occupi
    sudo mv /tmp/occupi/* /opt/occupi/
    cd /opt/occupi
    sudo chmod +x setup-server.sh
    sudo ./setup-server.sh
    sudo systemctl start occupi
    sudo systemctl status occupi

Your app will be available at: http://${ServerIP}

"@ -ForegroundColor Cyan
