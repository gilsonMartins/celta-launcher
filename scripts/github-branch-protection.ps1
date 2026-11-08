# Aplica proteção na branch main. Requer GitHub CLI autenticado com permissão de admin: gh auth login
# Uso: .\scripts\github-branch-protection.ps1
$repo = "gilsonMartins/celta-launcher"
$body = @{
  required_status_checks = @{ strict = $true; contexts = @("Build, Lint & Test", "Revisão automática (higiene do PR)") }
  enforce_admins = $false
  required_pull_request_reviews = @{
    required_approving_review_count = 1
    dismiss_stale_reviews = $true
    require_code_owner_reviews = $true
  }
  restrictions = $null
  required_linear_history = $true
  allow_force_pushes = $false
  allow_deletions = $false
  required_conversation_resolution = $true
} | ConvertTo-Json -Depth 5
$body | gh api -X PUT "repos/$repo/branches/main/protection" --input -
gh api -X PATCH "repos/$repo" -f delete_branch_on_merge=true -f allow_squash_merge=true -f allow_merge_commit=false -f allow_rebase_merge=false
