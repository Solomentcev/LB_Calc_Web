#!/usr/bin/env bash
set -uo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$PROJECT_ROOT"

if [[ "${1:-}" == "--maven-only" ]]; then
    exec mvn --batch-mode --no-transfer-progress clean verify
fi

if [[ $# -gt 0 ]]; then
    printf 'Использование: %s [--maven-only]\n' "$0" >&2
    exit 2
fi

maven_status=0
mvn --batch-mode --no-transfer-progress clean verify || maven_status=$?

bash scripts/quality/collect-reports.sh

exit "$maven_status"
