#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT_DIR/scripts/env.sh"

echo "==> Building frontend"
cd "$ROOT_DIR/frontend"
npm ci
npm run build

echo "==> Copying frontend dist into backend static"
mkdir -p "$ROOT_DIR/backend/src/main/resources/static"
if command -v rsync >/dev/null 2>&1; then
  rsync -a --delete "$ROOT_DIR/frontend/dist/" "$ROOT_DIR/backend/src/main/resources/static/"
else
  rm -rf "${ROOT_DIR:?}/backend/src/main/resources/static"
  mkdir -p "$ROOT_DIR/backend/src/main/resources/static"
  cp -R "$ROOT_DIR/frontend/dist/." "$ROOT_DIR/backend/src/main/resources/static/"
fi

echo "==> Building backend fat jar (runs tests)"
cd "$ROOT_DIR/backend"
mvn clean package

echo "Done. Start with: ./scripts/start.sh (http://localhost:8080)"
