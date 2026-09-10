# Deploy do IntegradorHub em PRODUCAO (Spring Boot JAR executavel via WinSW).
#
# Executar NO SERVIDOR de producao, apos copiar o novo JAR sobre
# C:\AppWeb\IntegradorHub\IntegradorHub.jar.
#
# USO RESTRITO: executar SOMENTE mediante solicitacao explicita do usuario.
# Ver: scripts/AGENTS.md
#
# Uso: .\scripts\deploy-producao.ps1
#
# O que faz:
#   1. Confirmacao explicita (producao).
#   2. Restart-Service IntegradorHub (WinSW para o JAR antigo e sobe o novo).
#   3. Poll em /actuator/health ate 200 ou timeout.
#   4. Em caso de falha de health: alerta para restaurar manualmente o JAR
#      anterior (sem backup automatico neste fluxo).
#
# Pre-requisitos:
#   - Servico Windows "IntegradorHub" registrado via install-service.ps1.
#   - Novo JAR ja copiado para C:\AppWeb\IntegradorHub\IntegradorHub.jar.

$ErrorActionPreference = "Stop"

# Parametros
$ServiceName = "IntegradorHub"
$HttpPort    = "8090"
$ContextRoot = "/integradorhub"
$HealthUrl   = "http://127.0.0.1:$HttpPort$ContextRoot/actuator/health"
$JarPath     = "C:\AppWeb\IntegradorHub\IntegradorHub.jar"

# Guard de seguranca: confirmacao explicita do usuario.
Write-Host "============================================================" -ForegroundColor Yellow
Write-Host " ATENCAO: Deploy em PRODUCAO" -ForegroundColor Yellow
Write-Host " Servico:  $ServiceName" -ForegroundColor Yellow
Write-Host " JAR:      $JarPath" -ForegroundColor Yellow
Write-Host " URL:      http://127.0.0.1:$HttpPort$ContextRoot/" -ForegroundColor Yellow
Write-Host "============================================================" -ForegroundColor Yellow
$confirm = Read-Host "Digite SIM para continuar"
if ($confirm -ne "SIM") {
    Write-Host "Deploy cancelado." -ForegroundColor Red
    exit 0
}

# Validacoes
if (-not (Test-Path $JarPath)) {
    Write-Error "JAR nao encontrado em $JarPath. Copie o novo JAR antes de executar este script."
    exit 1
}
if (-not (Get-Service -Name $ServiceName -ErrorAction SilentlyContinue)) {
    Write-Error "Servico $ServiceName nao encontrado. Execute install-service.ps1 primeiro."
    exit 1
}

$start = Get-Date

# Restart do servico (WinSW para o JAR antigo e sobe o novo)
Write-Host "Reiniciando servico $ServiceName..." -ForegroundColor Cyan
Restart-Service -Name $ServiceName -Force

# Aguardar startup (verificar health endpoint)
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
        # Ainda nao subiu
    }
}

if (-not $started) {
    Write-Host "============================================================" -ForegroundColor Red
    Write-Host " FALHA: Aplicacao nao subiu dentro do tempo esperado." -ForegroundColor Red
    Write-Host "============================================================" -ForegroundColor Red
    Write-Host " Verifique os logs em C:\AppWeb\IntegradorHub\logs\" -ForegroundColor Red
    Write-Host ""
    Write-Host " ROLLBACK MANUAL:" -ForegroundColor Yellow
    Write-Host "   1. Recopie o JAR anterior sobre $JarPath" -ForegroundColor Yellow
    Write-Host "   2. Execute novamente: .\scripts\deploy-producao.ps1" -ForegroundColor Yellow
    exit 1
}

$elapsed = (New-TimeSpan -Start $start -End (Get-Date)).TotalSeconds
Write-Host "============================================================" -ForegroundColor Green
Write-Host " Deploy em PRODUCAO realizado!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host " Tempo total: $([math]::Round($elapsed, 2)) segundos"
Write-Host " Actuator: $HealthUrl"
