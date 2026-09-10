# Instalacao one-shot do servico Windows do IntegradorHub via WinSW.
#
# Executar UMA VEZ no servidor de producao, como administrador.
#
# Pre-requisitos:
#   - Java 17+ em C:\App\Java\x64\openjdk17\bin\java.exe
#   - JAR em C:\AppWeb\IntegradorHub\IntegradorHub.jar
#   - IntegradorHubService.exe (binario WinSW renomeado) em C:\AppWeb\IntegradorHub\winsw\
#     Baixar de https://github.com/winsw/winsw/releases (WinSW-x64.exe)
#     e renomear para IntegradorHubService.exe.
#
# Uso:
#   .\scripts\install-service.ps1
#
# O que faz:
#   1. Valida pre-requisitos (java.exe, IntegradorHub.jar, IntegradorHubService.exe).
#   2. Registra o servico via WinSW (install).
#   3. Inicia o servico (start).
#   4. Aguarda health check em /actuator/health.
#
# Para remover o servico:
#   .\scripts\install-service.ps1 -Uninstall

[CmdletBinding()]
param(
    [switch]$Uninstall
)

$ErrorActionPreference = "Stop"

$AppDir      = "C:\AppWeb\IntegradorHub"
$WinswDir    = Join-Path $AppDir "winsw"
$JarPath     = Join-Path $AppDir "IntegradorHub.jar"
$JavaPath    = "C:\App\Java\x64\openjdk17\bin\java.exe"
$WinswExe    = Join-Path $WinswDir "IntegradorHubService.exe"
$WinswXml    = Join-Path $WinswDir "IntegradorHubService.xml"
$ServiceName = "IntegradorHub"
$HealthUrl   = "http://127.0.0.1:8090/integradorhub/actuator/health"

# --- Desinstalacao ----------------------------------------------------------
if ($Uninstall) {
    Write-Host "Removendo servico $ServiceName..." -ForegroundColor Yellow
    if (Get-Service -Name $ServiceName -ErrorAction SilentlyContinue) {
        if ((Get-Service -Name $ServiceName).Status -eq 'Running') {
            & $WinswExe stop
        }
        & $WinswExe uninstall
        Write-Host "Servico $ServiceName removido." -ForegroundColor Green
    } else {
        Write-Host "Servico $ServiceName nao encontrado." -ForegroundColor Cyan
    }
    exit 0
}

# --- Validacoes -------------------------------------------------------------
Write-Host "Validando pre-requisitos..." -ForegroundColor Cyan

if (-not (Test-Path $JavaPath)) {
    Write-Error "Java nao encontrado em $JavaPath"
    exit 1
}
if (-not (Test-Path $JarPath)) {
    Write-Error "JAR nao encontrado em $JarPath"
    exit 1
}
if (-not (Test-Path $WinswExe)) {
    Write-Error "WinSW nao encontrado em $WinswExe. Baixe WinSW-x64.exe em https://github.com/winsw/winsw/releases e renomeie para IntegradorHubService.exe."
    exit 1
}
if (-not (Test-Path $WinswXml)) {
    Write-Error "Config WinSW nao encontrada em $WinswXml"
    exit 1
}

# Servico ja existe?
if (Get-Service -Name $ServiceName -ErrorAction SilentlyContinue) {
    Write-Error "Servico $ServiceName ja existe. Para reinstalar use -Uninstall primeiro."
    exit 1
}

# --- Registro do servico ----------------------------------------------------
Write-Host "Registrando servico $ServiceName..." -ForegroundColor Cyan
Push-Location $WinswDir
try {
    & $WinswExe install
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Falha ao registrar o servico (exit $LASTEXITCODE)."
        exit 1
    }
} finally {
    Pop-Location
}

# --- Start ------------------------------------------------------------------
Write-Host "Iniciando servico $ServiceName..." -ForegroundColor Cyan
Push-Location $WinswDir
try {
    & $WinswExe start
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Falha ao iniciar o servico (exit $LASTEXITCODE)."
        exit 1
    }
} finally {
    Pop-Location
}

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
    Write-Error "Aplicacao nao subiu dentro do tempo esperado. Verifique os logs em $AppDir\logs\."
    exit 1
}

Write-Host "============================================================" -ForegroundColor Green
Write-Host " Servico $ServiceName instalado e em execucao!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host " Actuator: $HealthUrl"
Write-Host " Logs:     $AppDir\logs\"
Write-Host ""
Write-Host " Proximo deploy: copie o novo JAR sobre $JarPath e execute .\scripts\deploy-producao.ps1"
