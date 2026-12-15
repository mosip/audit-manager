#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
cmd="${1:-start}"
case "$cmd" in
  init) npm install ;;
  start)
    [[ -d node_modules ]] || npm install
    npm start
    ;;
  stop) fuser -k 4200/tcp 2>/dev/null || true ;;
  *) echo "usage: run-local.sh init|start|stop" >&2; exit 1 ;;
esac
