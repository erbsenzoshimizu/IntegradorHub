# Deploy local do IntegradorHub (desenvolvimento).
#
# Build do JAR executavel (Spring Boot, Tomcat embarcado) + stop do processo
# local anterior + start do novo processo.
#
# Uso: .\scripts\deploy-local.ps1
#
# O que faz:
#   1. mvnw clean package (build do JAR)
#   2. Encerra processo Java anterior (se houver)
#   3. Inicia java -jar em background
#   4. Poll em /actuator/health ate UP ou timeout
#
# URL: http://localhost:8090/integradorhub/actuator/health

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$BackendDir  = Join-Path $ProjectRoot "backend"
$JarPattern = "IntegradorHub-*.jar"
$HttpPort   = "8090"
$ContextRoot = "/integradorhub"
$HealthUrl  = "http://127.0.0.1:$HttpPort$ContextRoot/actuator/health"

# --- Build ------------------------------------------------------------------
Write-Host "Build do JAR..." -ForegroundColor Cyan
Push-Location $BackendDir
try {
    .\mvnw.cmd clean package -DskipTests -q
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Falha no build (exit $LASTEXITCODE)."
        exit 1
    }
} finally {
    Pop-Location
}

$JarPath = (Get-ChildItem -Path (Join-Path $BackendDir "target") -Filter $JarPattern -ErrorAction Stop | Select-Object -First 1).FullName
Write-Host "JAR buildado: $JarPath" -ForegroundColor Green

# --- Stop processo anterior -------------------------------------------------
Write-Host "Encerrando processo anterior..." -ForegroundColor Cyan
$existing = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
    Where-Object { $_.CommandLine -like "*IntegradorHub*" }
if ($existing) {
    $existing | ForEach-Object {
        Write-Host "Encerrando PID $($_.ProcessId)..." -ForegroundColor Yellow
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 2
} else {
    Write-Host "Nenhum processo anterior encontrado." -ForegroundColor DarkGray
}

# --- Start ------------------------------------------------------------------
Write-Host "Iniciando aplicacao..." -ForegroundColor Cyan
$proc = Start-Process -FilePath "java" -ArgumentList "-jar", "`"$JarPath`"" -NoNewWindow -PassThru
Write-Host "PID: $($proc.Id)" -ForegroundColor Green

# --- Health check -----------------------------------------------------------
Write-Host "Aguardando startup..." -ForegroundColor Cyan
$started = $false
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 2
    try {
        $response = Invoke-RestMethod -Uri $HealthUrl -Method GET -TimeoutSec 5 -ErrorAction Stop
        if ($response.status -eq "UP" -or $response.status -eq 200) {
            $started = $true
            break
        }
    } catch {
        # ainda subindo
    }
}

if (-not $started) {
    Write-Error "Aplicacao nao subiu dentro do tempo esperado."
    exit 1
}

Write-Host "============================================================" -ForegroundColor Green
Write-Host " IntegradorHub em execucao!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host " PID:     $($proc.Id)"
Write-Host " Actuator: $HealthUrl"
