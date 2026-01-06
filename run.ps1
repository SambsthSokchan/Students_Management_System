# run.ps1 - Auto-Install & Run Script (v2.1 Fix)
$ErrorActionPreference = "Continue" # Don't stop on stderr (java -version writes to stderr)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   Student Management Auto-Launcher     " -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. Check Java
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "[ERROR] Java is not installed. Please install Java 17+." -ForegroundColor Red
    exit 1
}
Write-Host "[OK] Java found." -ForegroundColor Green
java -version

# 2. Check Maven (System or Local)
$mvnCmd = "mvn"
$localMavenDir = "$env:USERPROFILE\.gemini\tools"
$localMavenBin = "$localMavenDir\apache-maven-3.9.6\bin\mvn.cmd"

if (Test-Path $localMavenBin) {
    Write-Host "[OK] Found Auto-Installed Maven at: $localMavenBin" -ForegroundColor Green
    $mvnCmd = $localMavenBin
}
elseif (Get-Command mvn -ErrorAction SilentlyContinue) {
    Write-Host "[OK] Found System Maven." -ForegroundColor Green
}
else {
    Write-Host "[INFO] Maven not found. Starting Auto-Installation..." -ForegroundColor Yellow
    
    # Create Tools Dir
    if (-not (Test-Path $localMavenDir)) { New-Item -ItemType Directory -Path $localMavenDir | Out-Null }
    
    # Download
    $url = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip"
    $zipPath = "$localMavenDir\maven.zip"
    
    Write-Host "   Downloading Maven from $url ..."
    try {
        Invoke-WebRequest -Uri $url -OutFile $zipPath
        Write-Host "   Download Complete." -ForegroundColor Green
    }
    catch {
        Write-Host "   [ERROR] Download Failed: $_" -ForegroundColor Red
        exit 1
    }
    
    # Extract
    Write-Host "   Extracting Maven..." -NoNewline
    Expand-Archive -Path $zipPath -DestinationPath $localMavenDir -Force
    Remove-Item $zipPath
    Write-Host " DONE." -ForegroundColor Green
    
    $mvnCmd = $localMavenBin
}

# 3. Clean and Run
Write-Host "----------------------------------------" -ForegroundColor Gray
Write-Host "Starting Application..." -ForegroundColor Cyan
Write-Host "Command: $mvnCmd spring-boot:run" -ForegroundColor Gray
Write-Host "----------------------------------------" -ForegroundColor Gray

# Execute Application
& $mvnCmd spring-boot:run
