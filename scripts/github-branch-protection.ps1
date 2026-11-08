# Protecoes disponiveis no plano GRATUITO com repositorio PRIVADO.
# (Branch protection/rulesets exigem GitHub Pro ou repo publico.)
# Requer: gh auth login (com permissao de admin no repo).
$gh = if (Get-Command gh -ErrorAction SilentlyContinue) { "gh" } else { "C:\Program Files\GitHub CLI\gh.exe" }
$repo = "gilsonMartins/celta-launcher"

# Merge: somente squash (historico linear), apaga branch apos o merge
& $gh api -X PATCH "repos/$repo" -F delete_branch_on_merge=true -F allow_squash_merge=true -F allow_merge_commit=false -F allow_rebase_merge=false -F allow_auto_merge=true | Out-Null

# Actions: token somente leitura por padrao; permite release-please abrir PRs
'{"default_workflow_permissions":"read","can_approve_pull_request_reviews":true}' | & $gh api -X PUT "repos/$repo/actions/permissions/workflow" --input -

# Alertas de vulnerabilidade e correcoes automaticas de dependencias
& $gh api -X PUT "repos/$repo/vulnerability-alerts"
& $gh api -X PUT "repos/$repo/automated-security-fixes"

# Branch protection (so funciona com Pro/publico; ignora erro no plano gratuito)
$body = @{
  required_status_checks = @{ strict = $true; contexts = @("Build, Lint & Test", "Revisão automática (higiene do PR)") }
  enforce_admins = $false
  required_pull_request_reviews = @{ required_approving_review_count = 0; dismiss_stale_reviews = $true }
  restrictions = $null
  required_linear_history = $true
  allow_force_pushes = $false
  allow_deletions = $false
} | ConvertTo-Json -Depth 5
$body | & $gh api -X PUT "repos/$repo/branches/main/protection" --input - 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) { Write-Warning "Branch protection indisponivel neste plano; use o hook local (scripts/install-hooks.ps1)." }
