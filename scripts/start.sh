#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT_DIR/scripts/env.sh"
cd "$ROOT_DIR/backend"
if [ ! -f target/csv-validator.jar ]; then
  echo "target/csv-validator.jar 不存在，请先执行 ./scripts/build.sh" >&2
  exit 1
fi
exec java -jar target/csv-validator.jar
