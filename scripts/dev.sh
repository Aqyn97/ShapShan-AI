#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ! -f .env ]]; then echo 'Copy .env.example to .env and configure a local password and contact User-Agent.' >&2; exit 1; fi
set -a
source .env
set +a
docker compose --env-file .env -f infra/compose.yml up -d --wait
exec python3 scripts/dev.py
