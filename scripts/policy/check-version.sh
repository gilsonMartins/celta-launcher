#!/usr/bin/env bash
# Valida a versão de uma branch release/X.Y.Z.
#   1) version.txt == X.Y.Z (nome da branch)
#   2) X.Y.Z  >  versão atual da main (SemVer)
#   3) bump mínimo coerente com os commits desde a main:
#        feat -> minor | fix/hotfix -> patch | "!" ou BREAKING CHANGE -> major
# Uso: check-version.sh <release-branch> [ref-da-main=origin/main]
set -euo pipefail
BRANCH="$1"; MAIN_REF="${2:-origin/main}"
[[ "$BRANCH" =~ ^release/([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || { echo "✖ '$BRANCH' não é release/X.Y.Z" >&2; exit 1; }
NEW="${BASH_REMATCH[1]}.${BASH_REMATCH[2]}.${BASH_REMATCH[3]}"
read -r nM nm np <<<"${BASH_REMATCH[1]} ${BASH_REMATCH[2]} ${BASH_REMATCH[3]}"

FILE="$(tr -d '[:space:]' < version.txt)"
[ "$FILE" = "$NEW" ] || { echo "✖ version.txt ($FILE) difere da branch ($NEW)" >&2; exit 1; }

OLD="$(git show "$MAIN_REF:version.txt" 2>/dev/null | tr -d '[:space:]' || echo 0.0.0)"
IFS=. read -r oM om op <<<"$OLD"
gt=0
if   (( nM > oM )); then gt=1
elif (( nM == oM && nm > om )); then gt=1
elif (( nM == oM && nm == om && np > op )); then gt=1; fi
[ $gt -eq 1 ] || { echo "✖ Versão $NEW deve ser MAIOR que a da main ($OLD)" >&2; exit 1; }

# bump mínimo exigido
need=patch
LOG="$(git log "$MAIN_REF..HEAD" --no-merges --format='%s%n%b' 2>/dev/null || true)"
echo "$LOG" | grep -Eq '^feat(\([a-z0-9-]+\))?:' && need=minor
echo "$LOG" | grep -Eq '^[a-z]+(\([a-z0-9-]+\))?!:|BREAKING CHANGE' && need=major

case "$need" in
  major) (( nM > oM )) || { echo "✖ Há breaking change: exige bump MAJOR (>$oM.0.0)" >&2; exit 1; } ;;
  minor) (( nM > oM || nm > om )) || { echo "✖ Há feat: exige bump MINOR ou maior" >&2; exit 1; } ;;
esac
echo "✔ Versão $OLD -> $NEW válida (bump mínimo exigido: $need)"
