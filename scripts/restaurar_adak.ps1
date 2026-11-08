# Script para Reverter / Reativar Aplicativos na ADAK K2401
param(
    [string]$TargetIP = "192.168.0.154:5555",
    [string]$AdbPath = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
)

Write-Host "Reativando servicos desativados..." -ForegroundColor Yellow
$nwdToEnable = @(
    "com.android.launcher",
    "com.nwd.highlauncherselector",
    "com.nwd.thememall2",
    "com.nwd.audioset",
    "com.nwd.radio",
    "com.nwd.radio.service",
    "com.nwd.tv",
    "com.nwd.carkittvservice",
    "com.nwd.usb2cvbs"
)

foreach ($pkg in $nwdToEnable) {
    & $AdbPath -s $TargetIP shell pm enable $pkg | Out-Null
    Write-Host "  -> Reativado: $pkg" -ForegroundColor Green
}

# Restaurar animacoes para o padrao 1.0x
& $AdbPath -s $TargetIP shell settings put global window_animation_scale 1.0
& $AdbPath -s $TargetIP shell settings put global transition_animation_scale 1.0
& $AdbPath -s $TargetIP shell settings put global animator_duration_scale 1.0
Write-Host "Restauracao concluida com sucesso!" -ForegroundColor Green
