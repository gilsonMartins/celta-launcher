# Ativa os hooks versionados em .githooks/ (CI local por commit/push + políticas GitFlow).
# Execute uma vez após clonar o repositório.
git config core.hooksPath .githooks
# Garante bit executável no índice (necessário em Linux/macOS)
git update-index --chmod=+x .githooks/pre-commit .githooks/commit-msg .githooks/pre-push scripts/ci-local.sh scripts/policy/branch-policy.sh scripts/policy/check-version.sh 2>$null
# Remove hook antigo solto em .git/hooks, se existir
$old = Join-Path (git rev-parse --git-path hooks) "pre-push"
if (Test-Path $old) { Remove-Item $old -Force }
Write-Host "Hooks ativos: $(git config core.hooksPath)"
