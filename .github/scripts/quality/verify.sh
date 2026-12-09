#!/usr/bin/env bash
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../../.." && pwd)"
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

report_status=0
bash "$SCRIPT_DIR/collect-reports.sh" || report_status=$?

if [[ "$maven_status" -ne 0 ]]; then
    exit "$maven_status"
fi

exit "$report_status"
