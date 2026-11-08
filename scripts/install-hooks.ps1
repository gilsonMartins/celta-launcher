# Instala hook local que impede push direto na main (protecao client-side, compensa o plano gratuito).
$hook = @'
#!/bin/sh
while read local_ref local_sha remote_ref remote_sha; do
  if [ "$remote_ref" = "refs/heads/main" ]; then
    echo "Push direto na main bloqueado. Abra um PR (git push origin <branch>)."
    exit 1
  fi
done
exit 0
'@
$path = Join-Path (git rev-parse --git-path hooks) "pre-push"
[IO.File]::WriteAllText($path, ($hook -replace "`r`n","`n"), (New-Object Text.UTF8Encoding $false))
Write-Host "Hook instalado em $path"
