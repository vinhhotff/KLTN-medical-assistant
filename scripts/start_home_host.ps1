# ==============================================================================
# MediAssist-AI Home Self-Hosting Launcher (Windows + Cloudflare Tunnel)
# Public URL : https://trollyte.dpdns.org
# Storage URL: https://storage.trollyte.dpdns.org (MinIO S3 Presigned URLs)
# ==============================================================================
param(
    [switch]$SkipFrontendBuild
)
$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

Write-Host "1/4 Checking Docker Desktop & containers..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    docker desktop start
}

# Ensure infra/nginx/.htpasswd exists as a regular file before compose mounts it
$htpasswdPath = Join-Path $repoRoot "infra\nginx\.htpasswd"
if ((Test-Path $htpasswdPath) -and (Get-Item $htpasswdPath).PSIsContainer) {
    Remove-Item $htpasswdPath -Recurse -Force
}
if (-not (Test-Path $htpasswdPath)) {
    Write-Host "   Generating default infra/nginx/.htpasswd for Basic Auth..." -ForegroundColor DarkGray
    $pyScript = @'
import hashlib, os, base64, sys
ITOA64 = "./0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
def to64(v, n):
    out = []
    for _ in range(n):
        out.append(ITOA64[v & 0x3F])
        v >>= 6
    return "".join(out)
def apr1_md5(password, salt):
    pw = password.encode("utf-8")
    sl = salt.encode("utf-8")
    ctx = hashlib.md5(pw + b"$apr1$" + sl)
    fin = hashlib.md5(pw + sl + pw).digest()
    for pl in range(len(pw), 0, -16):
        ctx.update(fin[:min(16, pl)])
    i = len(pw)
    while i:
        ctx.update(b"\x00" if (i & 1) else pw[:1])
        i >>= 1
    fin = ctx.digest()
    for i in range(1000):
        c = hashlib.md5()
        c.update(pw if (i & 1) else fin)
        if i % 3: c.update(sl)
        if i % 7: c.update(pw)
        c.update(fin if (i & 1) else pw)
        fin = c.digest()
    b = fin
    res = (
        to64((b[0] << 16) | (b[6] << 8) | b[12], 4) +
        to64((b[1] << 16) | (b[7] << 8) | b[13], 4) +
        to64((b[2] << 16) | (b[8] << 8) | b[14], 4) +
        to64((b[3] << 16) | (b[9] << 8) | b[15], 4) +
        to64((b[4] << 16) | (b[10] << 8) | b[5], 4) +
        to64(b[11], 2)
    )
    return f"$apr1${salt}${res}"
salt = "".join(ITOA64[b % 64] for b in os.urandom(8))
out_path = sys.argv[1]
with open(out_path, "w", encoding="ascii", newline="\n") as f:
    f.write("admin:" + apr1_md5("Admin@SecurePass2026!", salt) + "\n")
'@
    python -c $pyScript $htpasswdPath
}

if (-not $SkipFrontendBuild) {
    Write-Host "2/4 Building frontend/dist production bundle..." -ForegroundColor Cyan
    Push-Location (Join-Path $repoRoot "frontend")
    $env:VITE_USE_MOCK = "false"
    npm run build
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Frontend build failed" }
    Pop-Location
} elseif (-not (Test-Path (Join-Path $repoRoot "frontend\dist\index.html"))) {
    Write-Host "2/4 Building missing frontend/dist production bundle..." -ForegroundColor Cyan
    Push-Location (Join-Path $repoRoot "frontend")
    $env:VITE_USE_MOCK = "false"
    npm run build
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Frontend build failed" }
    Pop-Location
} else {
    Write-Host "2/4 Using existing frontend/dist bundle (-SkipFrontendBuild)." -ForegroundColor DarkGray
}

docker compose -f docker-compose.yml -f infra/docker-compose.home.yml up -d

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
