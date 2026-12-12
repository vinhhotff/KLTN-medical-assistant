# ==============================================================================
# MediAssist-AI Home Self-Hosting Launcher (Windows + Cloudflare Tunnel)
# Public URL : https://trollyte.dpdns.org
# Storage URL: https://storage.trollyte.dpdns.org (MinIO S3 Presigned URLs)
# ==============================================================================
$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

Write-Host "1/4 Checking Docker Desktop & containers..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    docker desktop start
}

docker compose -f docker-compose.yml -f infra/docker-compose.home.yml up -d

if (-not (Test-Path (Join-Path $repoRoot "frontend\dist\index.html"))) {
    Write-Host "2/4 Building frontend/dist production bundle..." -ForegroundColor Cyan
    Push-Location (Join-Path $repoRoot "frontend")
    npm run build
    Pop-Location
} else {
    Write-Host "2/4 Using existing frontend/dist bundle (run 'npm run build' in frontend/ if UI changed)." -ForegroundColor DarkGray
}

Write-Host "3/4 Starting Spring Boot Backend on :5001..." -ForegroundColor Cyan
$backendStarted = $false
try {
    $resp = Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:5001/api/v1/health/ready
    if ($resp.StatusCode -eq 200) { $backendStarted = $true }
} catch {}

if (-not $backendStarted) {
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$repoRoot'; mvn -f backend/pom.xml spring-boot:run"
    Write-Host "   Waiting for Backend :5001 to become ready..." -ForegroundColor DarkGray
    for ($i = 0; $i -lt 45; $i++) {
        try {
            $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:5001/api/v1/payments/config
            if ($r.StatusCode -eq 200) { break }
        } catch {
            Start-Sleep -Seconds 2
        }
    }
}

Write-Host "4/4 Starting Cloudflare Tunnel 'mediassist-home'..." -ForegroundColor Green
Write-Host "   Live Web : https://trollyte.dpdns.org" -ForegroundColor Green
Write-Host "   Presigned: https://storage.trollyte.dpdns.org" -ForegroundColor Green

$cloudflared = "C:\Program Files (x86)\cloudflared\cloudflared.exe"
if (-not (Test-Path $cloudflared)) {
    $cloudflared = "C:\Program Files\cloudflared\cloudflared.exe"
}
if (-not (Test-Path $cloudflared)) {
    $cloudflared = "cloudflared"
}

& $cloudflared tunnel run mediassist-home
