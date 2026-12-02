#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 scripts/check-wrapper.py
(cd backend && ./mvnw -B -ntp verify)
(cd frontend && npm ci --no-fund && npm run typecheck && npm run lint && npm run format:check && npm test && npm run build)
python3 scripts/e2e.py
python3 scripts/check-repository.py
git diff --check
