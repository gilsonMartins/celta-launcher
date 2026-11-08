<#
.SYNOPSIS
    Realiza o merge seguro de um Pull Request no Celta Launcher.
    BLOQUEIA o merge até que todos os checks de CI/CD terminem.
    NEGA o merge se qualquer check falhar.

.PARAMETER PrNumber
    Número do Pull Request a ser verificado e mesclado.

.PARAMETER MergeMethod
    Método de merge: 'squash' (padrão para feat/fix/chore/codex/dependabot) ou 'merge' (obrigatório para release).
#>
param(
    [Parameter(Mandatory=$true, Position=0)]
    [int]$PrNumber,

    [Parameter(Mandatory=$false)]
    [ValidateSet("squash", "merge")]
    [string]$MergeMethod = "squash"
)

$gh = if (Get-Command gh -ErrorAction SilentlyContinue) { "gh" } else { "C:\Program Files\GitHub CLI\gh.exe" }

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "🔍 Verificando esteiras de CI/CD para o PR #$PrNumber..." -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

while ($true) {
    $checksRaw = & $gh pr checks $PrNumber 2>&1
    $lines = $checksRaw -split "`r?`n" | Where-Object { $_ -match '\S' }

    $pendingCount = 0
    $failCount = 0
    $passCount = 0

    foreach ($line in $lines) {
        if ($line -match 'pending|in_progress|\b0\b') {
            $pendingCount++
        } elseif ($line -match 'fail|failure|error') {
            $failCount++
        } elseif ($line -match 'pass|success') {
            $passCount++
        }
    }

    Write-Host "Status: $passCount passaram | $pendingCount pendentes | $failCount falhas"

    if ($pendingCount -gt 0) {
        Write-Host "⏳ Há esteiras em execução. Aguardando 15 segundos para reavaliar..." -ForegroundColor Yellow
        Start-Sleep -Seconds 15
        continue
    }

    if ($failCount -gt 0) {
        Write-Host ""
        Write-Host "❌ MERGE BLOQUEADO: Existem $failCount falhas nas esteiras de CI/CD!" -ForegroundColor Red
        Write-Host "Detalhes dos checks:" -ForegroundColor Red
        $checksRaw | Write-Host -ForegroundColor DarkRed
        Write-Host ""
        Write-Host "O PR #$PrNumber NÃO pode ser mesclado até que todas as falhas sejam corrigidas." -ForegroundColor Red
        exit 1
    }

    if ($passCount -gt 0 -and $pendingCount -eq 0 -and $failCount -eq 0) {
        Write-Host ""
        Write-Host "✅ TODOS OS CHECKS PASSARAM COM SUCESSO!" -ForegroundColor Green
        break
    }

    Write-Host "Aguardando inicialização das esteiras..." -ForegroundColor Gray
    Start-Sleep -Seconds 10
}

Write-Host ""
Write-Host "🚀 Executando merge seguro ($MergeMethod) no PR #$PrNumber..." -ForegroundColor Green
& $gh pr merge $PrNumber --$MergeMethod --delete-branch

if ($LASTEXITCODE -eq 0) {
    Write-Host "🎉 PR #$PrNumber mesclado com sucesso com 100% das garantias de CI/CD!" -ForegroundColor Green
} else {
    Write-Host "Erro ao executar o merge via GitHub CLI." -ForegroundColor Red
    exit 1
}
