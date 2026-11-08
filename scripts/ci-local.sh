#!/usr/bin/env bash
# Pipeline de CI ÚNICO: usado pelos hooks locais e pelo GitHub Actions (paridade total).
# Uso: scripts/ci-local.sh [--fast]   (--fast = só lint+testes, sem assembleDebug)
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel)"
cd "$ROOT/celta-launcher"

GRADLE="./gradlew"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) GRADLE="./gradlew.bat" ;; esac
[ -x "$GRADLE" ] || chmod +x "$GRADLE" 2>/dev/null || true

TASKS=(lintDebug testDebugUnitTest)
[ "${1:-}" = "--fast" ] || TASKS+=(assembleDebug)

echo "▶ CI local: ${TASKS[*]}"
"$GRADLE" "${TASKS[@]}" --console=plain
echo "✔ CI local OK"
