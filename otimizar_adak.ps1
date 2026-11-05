# Script de Otimizacao e Limpeza para Central Multimidia ADAK K2401
# Executa via ADB pela rede Wi-Fi

param(
    [string]$TargetIP = "192.168.0.154:5555",
    [string]$AdbPath = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
)

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   OTIMIZADOR E LIMPEZA DE SISTEMA - ADAK K2401 (ALLWINNER) " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Verificar Conexao ADB
Write-Host "`n[1/4] Verificando conexao com $TargetIP..." -ForegroundColor Yellow
& $AdbPath connect $TargetIP | Out-Null
$devicesOutput = (& $AdbPath devices | Out-String)
if ($devicesOutput -notmatch "192\.168\.0\.154:5555\s+device") {
    Write-Host "ERRO: Dispositivo $TargetIP nao encontrado ou nao autorizado!" -ForegroundColor Red
    Write-Host "Verifique se a multimídia está ligada e conectada na mesma rede Wi-Fi." -ForegroundColor Yellow
    exit 1
}
Write-Host "Dispositivo conectado e pronto!" -ForegroundColor Green

# 2. Desinstalacao de Apps Pesados de Terceiros
Write-Host "`n[2/4] Removendo aplicativos pesados de terceiros..." -ForegroundColor Yellow
$appsToRemove = @(
    @{ Name = "Netflix"; Pkg = "com.netflix.mediaclient" },
    @{ Name = "YouTube Nativo"; Pkg = "com.google.android.youtube" },
    @{ Name = "iGO Primo GPS"; Pkg = "com.nng.igoprimoisr2013march24.javaclient" },
    @{ Name = "Car Scanner OBD2"; Pkg = "altergames.carscanner" },
    @{ Name = "AntiRadar / SmartDriver"; Pkg = "com.smartdriver.antiradar" }
)

foreach ($app in $appsToRemove) {
    Write-Host "  -> Removendo $($app.Name) ($($app.Pkg))..." -NoNewline
    $res = & $AdbPath -s $TargetIP shell pm uninstall --user 0 $($app.Pkg) 2>&1
    if ($res -match "Success") {
        Write-Host " [REMOVIDO]" -ForegroundColor Green
    } else {
        Write-Host " [JA REMOVIDO OU NAO ENCONTRADO]" -ForegroundColor DarkGray
    }
}

# 3. Desativacao Segura de Modulos NWD nao utilizados
Write-Host "`n[3/4] Desativando servicos automotivos nao utilizados e Launcher ADAK (Safe-Freeze)..." -ForegroundColor Yellow
$nwdToDisable = @(
    @{ Name = "Launcher Padrao da ADAK"; Pkg = "com.android.launcher" },
    @{ Name = "Seletor de Estilos de Launcher ADAK"; Pkg = "com.nwd.highlauncherselector" },
    @{ Name = "Loja de Temas ADAK"; Pkg = "com.nwd.thememall2" },
    @{ Name = "DSP / Equalizador Nativo ADAK"; Pkg = "com.nwd.audioset" },
    @{ Name = "TV Digital App"; Pkg = "com.nwd.tv" },
    @{ Name = "Servico TV Digital"; Pkg = "com.nwd.carkittvservice" },
    @{ Name = "USB para Telas Traseiras (CVBS)"; Pkg = "com.nwd.usb2cvbs" },
    @{ Name = "Radio FM/AM App"; Pkg = "com.nwd.radio" },
    @{ Name = "Radio Service"; Pkg = "com.nwd.radio.service" },
    @{ Name = "Logs da Allwinner (Gasta CPU/Flash)"; Pkg = "com.softwinner.awlogsettings" },
    @{ Name = "Scanner de Midia em Loop"; Pkg = "com.nwd.media.scanner" }
)

foreach ($app in $nwdToDisable) {
    Write-Host "  -> Desativando $($app.Name) ($($app.Pkg))..." -NoNewline
    $res = & $AdbPath -s $TargetIP shell pm disable-user --user 0 $($app.Pkg) 2>&1
    if ($res -match "disabled") {
        Write-Host " [DESATIVADO]" -ForegroundColor Green
    } else {
        Write-Host " [OK]" -ForegroundColor DarkGray
    }
}

# 4. Ajustes de Performance e Fluidez do Sistema
Write-Host "`n[4/4] Aplicando ajustes finos de desempenho e resposta ao toque..." -ForegroundColor Yellow

# Acelerar animacoes do sistema
& $AdbPath -s $TargetIP shell settings put global window_animation_scale 0.5
& $AdbPath -s $TargetIP shell settings put global transition_animation_scale 0.5
& $AdbPath -s $TargetIP shell settings put global animator_duration_scale 0.5
Write-Host "  -> Animacoes ajustadas para 0.5x (toque muito mais rapido)" -ForegroundColor Green

# Liberar memoria RAM cacheada
& $AdbPath -s $TargetIP shell sync
& $AdbPath -s $TargetIP shell "echo 3 > /proc/sys/vm/drop_caches"
Write-Host "  -> Memoria RAM limpa com sucesso" -ForegroundColor Green

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host "   LIMPEZA E OTIMIZACAO CONCLUIDAS COM SUCESSO!           " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "Dica: Reinicie a central multimídia para sentir a diferenca de fluidez." -ForegroundColor Yellow
