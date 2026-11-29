# Changelog

Todas as alterações notáveis neste projeto serão documentadas neste arquivo.

O formato é baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/),
e este projeto adere ao [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [1.2.0] - 2026-11-29

### Adicionado
- Painel inicial atualizado com acesso direto ao diagnóstico, música e informações de viagem.
- Cena animada 2D leve, com estados de horário e movimento sem depender de renderização 3D.
- Leituras OBD2 e dados de combustível tratados com estados explícitos de indisponibilidade e persistência local.
- Gestos de música para avançar, voltar, pausar e retomar quando o player oferecer suporte.

### Modificado
- Interface e navegação revisadas para a central ADAK K2401 (Android 10, 2 GB RAM).
- Remoção dos acessos e integrações da garagem 3D.

## [1.1.0] - 2026-11-08

### Adicionado
- **Constituição GitFlow e Governança:**
  - Definição completa do fluxo de branches (`main`, `develop`, `feature/*`, `release/*`, `hotfix/*`, `chore/*`) documentada em `docs/GITFLOW.md`.
  - Automação de CI no GitHub Actions com validação de branches, políticas e builds.
  - Hooks locais de Git (`pre-commit` e `pre-push`) com scripts de verificação de branch naming, convenção de commits e SemVer.
  - Scripts de política em `scripts/policy/` (`check-branch-name.sh`, `check-commit-msg.sh`, `check-version.sh`, `enforce-gitflow.sh`).
- **Templates de Issues:**
  - Templates nativos no GitHub (`.github/ISSUE_TEMPLATE/`) para *Bug Report* e *Feature Request* contextualizados para o ambiente automotivo.
- **Funcionalidades e Telemetria Automotiva:**
  - Integração e leitura de telemetria OBD2 em tempo real.
  - Persistência de dados do computador de bordo e odômetro.
  - Modo de condução segura com travas e interface adaptativa.

### Modificado
- **Reorganização Estrutural do Repositório:**
  - Migração de documentações e capturas de tela para diretórios dedicados (`docs/`, `docs/screenshots/v1`).
  - Organização da infraestrutura de scripts em `scripts/` e `scripts/policy/`.
  - Padronização do arquivo de versão raiz `version.txt`.
