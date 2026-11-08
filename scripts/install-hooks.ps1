# Ativa os hooks versionados em .githooks/ (CI local por commit/push + politicas GitFlow).
# Execute uma vez apos clonar o repositorio.
git config core.hooksPath .githooks
# Garante bit executavel no indice (necessario em Linux/macOS)
git update-index --chmod=+x .githooks/pre-commit .githooks/commit-msg .githooks/pre-push scripts/ci-local.sh scripts/policy/branch-policy.sh scripts/policy/check-version.sh 2>$null
# Remove hook antigo solto de .git/hooks (NUNCA de .githooks), se existir
$common = git rev-parse --git-common-dir
$old = Join-Path $common "hooks/pre-push"
if (Test-Path $old) { Remove-Item $old -Force }
Write-Host "Hooks ativos: $(git config core.hooksPath)"
