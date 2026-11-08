#!/usr/bin/env bash
# Política de fluxo de branches (GitFlow do projeto). Fonte única de verdade, ver docs/GITFLOW.md.
#
#   check_pr   <head> <base>   -> valida origem/destino de um PR
#   check_name <branch>        -> valida o nome da branch
#
# Matriz (head -> base permitido):
#   feat|fix|chore|hotfix/*  -> develop
#   dependabot/*             -> develop
#   release/X.Y.Z            -> develop (back-merge) | main
#   develop                  -> release/*
#   hotfix/*                 -> release/*
#   main                     -> (nunca é origem)

NAME_RE='^(feat|fix|chore|hotfix)/[a-z0-9][a-z0-9._-]*$|^release/[0-9]+\.[0-9]+\.[0-9]+$|^(main|develop)$|^dependabot/.+$|^codex/.+$'

check_name() {
  if [[ "$1" =~ $NAME_RE ]]; then return 0; fi
  echo "✖ Nome de branch inválido: '$1'. Use feat/*, fix/*, chore/*, hotfix/*, release/X.Y.Z, dependabot/* ou codex/*" >&2
  return 1
}

check_pr() {
  local head="$1" base="$2" ok=1
  case "$base" in
    develop)
      [[ "$head" =~ ^(feat|fix|chore|hotfix)/ || "$head" =~ ^release/ || "$head" =~ ^dependabot/ || "$head" =~ ^codex/ ]] && ok=0 ;;
    release/*)
      [[ "$head" == "develop" || "$head" =~ ^hotfix/ ]] && ok=0 ;;
    main)
      [[ "$head" =~ ^release/ ]] && ok=0 ;;
  esac
  if [ $ok -ne 0 ]; then
    echo "✖ PR '$head' -> '$base' não permitido pela política GitFlow." >&2
    echo "  develop  <- feat|fix|chore|hotfix/* | dependabot/* | codex/*  (e back-merge de release/*)" >&2
    echo "  release/ <- develop | hotfix/*" >&2
    echo "  main     <- release/* (somente)" >&2
    return 1
  fi
  return 0
}

is_protected() { [[ "$1" =~ ^(main|develop|release/.+)$ ]]; }
