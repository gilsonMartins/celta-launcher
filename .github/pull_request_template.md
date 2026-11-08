## O que mudou
<!-- Título no formato Conventional Commits: feat|fix|chore|hotfix|release(...): descrição -->

## Fluxo (docs/GITFLOW.md)
- [ ] Origem/destino corretos: `feat|fix|chore|hotfix/*` → `develop` · `develop|hotfix/*` → `release/X.Y.Z` · `release/X.Y.Z` → `main`
- [ ] Release: `version.txt` aumentado (SemVer) e igual ao nome da branch
- [ ] Hotfix: também aberto/portado para `develop`

## Checklist do revisor
- [ ] CI verde (lint, testes, build) e CI local executado
- [ ] Sem APK/keystore/segredos/modelos pesados no diff
- [ ] Imagens em `docs/screenshots/vN/`
- [ ] README/docs atualizados quando necessário
- [ ] Testado em dispositivo/emulador (se alterar UI ou serial)
