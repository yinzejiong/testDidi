#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT_DIR/scripts/env.sh"
cd "$ROOT_DIR/frontend"
if [ ! -d node_modules ]; then
  npm ci
fi
exec npm run dev
