# 📜 Constituição GitFlow do Projeto Celta Launcher

> Este documento é **lei do repositório**. Toda pessoa ou agente (humano, Codex, Antigravity, Dependabot) que escreve neste projeto está sujeito a ele.
> Em caso de conflito entre este texto e qualquer outra convenção, **este texto prevalece**.
> Regras de código/arquitetura ficam em `celta-launcher/00-constituicao-revisao.md` e seguintes; **este** documento trata de *fluxo, versão e entrega*.

---

## Título I — Princípios

1. **Nada chega ao servidor sem passar pelo CI.** O mesmo script (`scripts/ci-local.sh`) roda no seu computador (a cada commit e push) e no GitHub Actions.
2. **Nenhuma branch protegida recebe push direto.** Mudança entra por Pull Request, sempre.
3. **A `main` é produção.** Só recebe `release/*`, e cada entrada **aumenta a versão**.
4. **Versão é consequência do que foi entregue**, regida por SemVer e Conventional Commits.
5. **Uma fonte de verdade por regra:** a política mora em `scripts/policy/`; hooks, CI e este documento apenas a aplicam.

---

## Título II — Branches

| Branch | Função | Vida | Quem escreve nela |
|---|---|---|---|
| `main` | Produção. Cada commit de merge = uma versão publicada (tag `vX.Y.Z`) | permanente | **ninguém diretamente**; só merge de `release/*` |
| `develop` | Integração do próximo release | permanente | **ninguém diretamente**; só merge de `feat/*`, `fix/*`, `chore/*`, `hotfix/*`, `dependabot/*`, `codex/*` (+ back-merge de `release/*`) |
| `release/X.Y.Z` | Estabilização e fechamento de versão | curta | commit de preparo (`version.txt`/`CHANGELOG.md`); recebe `develop` e `hotfix/*` por PR |
| `feat/<slug>` | Nova funcionalidade | curta | autor |
| `fix/<slug>` | Correção de bug **não urgente** (vai no próximo release) | curta | autor |
| `chore/<slug>` | Manutenção, docs, CI, refactor, dependências | curta | autor |
| `hotfix/<slug>` | Correção **urgente de produção**, nasce da `main` | curtíssima | autor |
| `dependabot/*` | Atualizações automatizadas de dependências | curta | GitHub (Dependabot) |

**Nomes:** `^(feat|fix|chore|hotfix)/[a-z0-9][a-z0-9._-]*$`, `release/X.Y.Z` ou `dependabot/*`. Ex.: `feat/dtc-leitura-falhas`, `hotfix/crash-serial`, `release/1.3.0`, `dependabot/gradle/com.android.tools.build-gradle-8.1.0`.

---

## Título III — Matriz de Pull Requests (origem → destino)

```mermaid
flowchart LR
    F[feat/*] --> D[develop]
    X[fix/*] --> D
    C[chore/*] --> D
    H[hotfix/*] --> D
    DEP[dependabot/*] --> D
    D --> R[release/X.Y.Z]
    H -. "da main" .-> R
    R --> M[main]
    R -. "back-merge" .-> D
    M -. "tag vX.Y.Z + Release + APK" .-> T((Publicado))
```

| Destino ↓ / Origem → | feat/fix/chore | hotfix/* | dependabot/* | develop | release/* | main |
|---|:--:|:--:|:--:|:--:|:--:|:--:|
| **develop** | ✅ | ✅ (backport) | ✅ | — | ✅ (back-merge) | ❌ |
| **release/\*** | ❌ | ✅ | ❌ | ✅ | — | ❌ |
| **main** | ❌ | ❌ | ❌ | ❌ | ✅ **única** | — |

Qualquer combinação fora da tabela é **bloqueada** (local: hooks; servidor: workflow *Branch Policy* e *CI*).

> **Nota de projeto — back-merge `release/* → develop` e automação `dependabot/* → develop`:** exceções necessárias e documentadas. Sem o back-merge, o `version.txt` e o histórico da release nunca voltam à `develop` e o próximo release conflita. As branches de atualização automática de dependências abertas pelo GitHub Dependabot (`dependabot/*`) são autorizadas a abrir PRs exclusivamente apontando para a base `develop`.

---

## Título IV — Versionamento (SemVer)

Formato `MAJOR.MINOR.PATCH`, guardado em **`version.txt`** (fonte única). O Gradle deriva `versionName = X.Y.Z` e `versionCode = X*10000 + Y*100 + Z`.

| Mudança contida na release | Bump mínimo |
|---|---|
| `feat` | **MINOR** (`1.2.0 → 1.3.0`) |
| `fix`, `hotfix`, `chore`, `docs`, `refactor`… | **PATCH** (`1.2.0 → 1.2.1`) |
| `!` no tipo (`feat!:`) ou `BREAKING CHANGE:` no corpo | **MAJOR** (`1.2.0 → 2.0.0`) |

Regras inegociáveis:
1. **Toda release aumenta a versão.** Versão `≤` à da `main` é rejeitada (`scripts/policy/check-version.sh`).
2. O número em `release/X.Y.Z` **deve ser igual** a `version.txt`.
3. O bump deve respeitar o mínimo exigido pelos commits desde a `main`.
4. A tag `vX.Y.Z` é imutável. Se já existir, o workflow *Release* falha.
5. Release composta **apenas de hotfix/fix** é, no mínimo, **PATCH**.

---

## Título V — Commits

[Conventional Commits](https://www.conventionalcommits.org/) obrigatório (hook `commit-msg` + checagem do título do PR):

```
<tipo>(<escopo opcional>)<!>: <descrição>
tipos: feat | fix | docs | chore | refactor | perf | test | ci | build | hotfix | release
```

Exemplos: `feat(trip): persiste hodômetro` · `fix: corrige crash ao desplugar USB` · `feat(api)!: remove endpoint legado`.

---

## Título VI — Fluxos Operacionais

### 6.1 Funcionalidade, correção ou manutenção
```powershell
git switch develop; git pull
git switch -c feat/minha-feature          # ou fix/ | chore/
# ...trabalho... (cada commit roda o CI local)
git push -u origin feat/minha-feature
gh pr create --base develop --title "feat: minha feature"
```
Merge: **squash** (histórico limpo na `develop`). A branch é apagada.

### 6.2 Release
```powershell
git switch develop; git pull
git switch -c release/1.3.0
"1.3.0" | Set-Content version.txt -NoNewline       # + CHANGELOG.md, se desejado
git commit -am "release: 1.3.0"                    # único commit direto permitido em release/*
git push -u origin release/1.3.0
gh pr create --base main --title "release: 1.3.0"  # PR da release para a main
```
Merge: **merge commit** (preserva ancestralidade). Ao entrar na `main`, o workflow cria `v1.3.0`, a GitHub Release e anexa o APK. Em seguida: PR `release/1.3.0 → develop` (back-merge, merge commit).

### 6.3 Hotfix (produção quebrada)
```powershell
git switch main; git pull
git switch -c hotfix/crash-serial
# ...correção + teste...
gh pr create --base develop --title "hotfix: ..."                 # backport (obrigatório)
git switch -c release/1.2.1 main ; "1.2.1" | Set-Content version.txt -NoNewline
git commit -am "release: 1.2.1" ; git push -u origin release/1.2.1
gh pr create --base release/1.2.1 --head hotfix/crash-serial      # hotfix → release
gh pr create --base main --head release/1.2.1                     # release → main
```
O hotfix **sempre** sobe pela release (a `main` só recebe `release/*`) e **sempre** é portado para a `develop`.

---

## Título VII — Gates de Qualidade

### 7.1 Local (hooks versionados em `.githooks/`)
Ativação única após o clone: `.\scripts\install-hooks.ps1`

| Hook | Bloqueia |
|---|---|
| `pre-commit` | commit direto em `main`/`develop`; nome de branch inválido; **CI local (lint + testes + build)** se houver mudança em `celta-launcher/` |
| `commit-msg` | mensagem fora de Conventional Commits |
| `pre-push` | push em `main`/`develop`; push em `release/*` com algo além de `version.txt`/`CHANGELOG.md`; versão de release inválida; **CI local completo** |

Mudanças só de documentação/scripts/CI dispensam o Gradle (rápidas).
Requer **Git Bash** (instalado com o Git for Windows) e JDK 17 + Android SDK.

### 7.2 Servidor (GitHub Actions)
| Workflow | Função |
|---|---|
| `CI` | lint + testes + build (idêntico ao local); higiene do PR: título convencional, sem APK/keystore/segredos/binários, imagens só em `docs/screenshots/vN/` |
| `Branch Policy` | matriz origem→destino, nome de branch, versão da release; **auditoria de push direto** (abre issue 🚨 se algo entrar em `main`/`develop` sem PR) |
| `Release` | na entrada em `main`: tag `vX.Y.Z`, GitHub Release, APK anexado |

### 7.3 Contornos (`--no-verify`, `SKIP_CI=1`)
Existem por emergência técnica do ambiente local, **nunca** para pular erro de código. O servidor reaplica tudo: o que foi pulado localmente será reprovado no PR. Uso indevido é falha de processo e deve ser revertido.

---

## Título VIII — Limites do Plano Gratuito (repositório privado)

O GitHub Free **não** oferece *branch protection* nem *rulesets* em repositório privado. Por isso, a proteção é feita em camadas:

| Camada | Garantia |
|---|---|
| Hooks locais | impedem o erro antes de sair da máquina (contornável com `--no-verify`) |
| Workflows | reprovam o PR e **auditam** pushes diretos (não bloqueiam o merge) |
| Configuração do repo (`scripts/github-branch-protection.ps1`) | `develop` como branch padrão, branches de PR apagadas após merge, token do Actions somente leitura, alertas do Dependabot |
| Disciplina | PR só é mesclado com **CI verde** |

**Ao migrar para GitHub Pro / repositório público**, rode `scripts/github-branch-protection.ps1` com a seção de proteção habilitada para tornar tudo isso **obrigatório no servidor** (checks exigidos, sem force-push, sem push direto, PR obrigatório).

---

## Título IX — Responsabilidades

| Papel | Dever |
|---|---|
| Autor | branch correta, commits convencionais, CI local verde antes do PR, PR descrito |
| Revisor | confere a matriz do Título III, o checklist do template e o CI verde |
| Responsável de release | escolhe o bump (Título IV), faz o PR para `main` e o back-merge para `develop` |
| Agentes de IA | seguem este documento como qualquer autor; trabalham em **git worktree** próprio para não colidir com outras sessões |

## Título X — Emendas
Este documento só muda por PR `chore/*` → `develop`, com a política em `scripts/policy/` alterada **no mesmo PR**.
