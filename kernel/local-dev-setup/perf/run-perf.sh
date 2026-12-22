#!/usr/bin/env bash
# Performance load for audit-manager. From kernel/local-dev-setup/perf
#
#   ./run-perf.sh http  [count] [workers]
#   ./run-perf.sh kafka [count]
#   ./run-perf.sh k6    [count] [vus]
#   ./run-perf.sh search [duration]
#   ./run-perf.sh drain | verify [expect] | million
set -euo pipefail
cd "$(dirname "$0")"

PY=""
if command -v python3 >/dev/null 2>&1; then
  PY=python3
elif command -v python >/dev/null 2>&1; then
  PY=python
fi

need_py() {
  [[ -n "$PY" ]] || { echo "error: Python 3 is required" >&2; exit 1; }
}

usage() {
  cat <<EOF
Local audit-manager performance

  ./run-perf.sh http [count] [workers]   default 10000 16
  ./run-perf.sh kafka [count]            default 1000000
  ./run-perf.sh k6 [count] [vus]         default 10000 20
  ./run-perf.sh search [duration]        default 60s
  ./run-perf.sh drain
  ./run-perf.sh verify [expect]
  ./run-perf.sh million                  kafka 1e6 + drain + verify
EOF
}

cmd="${1:-help}"
case "$cmd" in
  -h|--help|help) usage ;;
  http)
    need_py
    "$PY" load.py http --count "${2:-10000}" --workers "${3:-16}"
    ;;
  kafka)
    need_py
    "$PY" load.py kafka --count "${2:-1000000}"
    ;;
  k6)
    command -v k6 >/dev/null 2>&1 || { echo "error: k6 is required" >&2; exit 1; }
    k6 run -e COUNT="${2:-10000}" -e VUS="${3:-20}" k6-post-audits.js
    ;;
  search)
    command -v k6 >/dev/null 2>&1 || { echo "error: k6 is required" >&2; exit 1; }
    k6 run -e DURATION="${2:-60s}" k6-search.js
    ;;
  drain)
    need_py
    "$PY" load.py drain --timeout 900
    ;;
  verify)
    need_py
    "$PY" load.py verify --expect "${2:-1}" --timeout 900
    ;;
  million)
    need_py
    echo "==> million: kafka 1000000 then drain then verify"
    "$PY" load.py kafka --count 1000000
    "$PY" load.py drain --timeout 900
    "$PY" load.py verify --expect 1000000 --timeout 900
    ;;
  *) echo "error: unknown command '$cmd'" >&2; usage; exit 1 ;;
esac
