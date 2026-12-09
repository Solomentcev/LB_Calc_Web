#!/usr/bin/env bash
set -uo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$PROJECT_ROOT"

maven_status=0
mvn --batch-mode --no-transfer-progress clean verify || maven_status=$?

bash scripts/quality/collect-reports.sh

exit "$maven_status"
