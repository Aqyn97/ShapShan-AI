#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
(cd backend && ./mvnw -B -ntp verify)
(cd frontend && npm ci --no-fund && npm run build)
