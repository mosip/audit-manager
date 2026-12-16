#!/usr/bin/env bash
# Docker Kafka deps. Host JVM: ./run-local.sh in this folder.
#
#   ./run-local-stack.sh up|down|wipe|status|logs [svc]|smoke|help
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_DIR="${SCRIPT_DIR}/deps"

compose() {
  (cd "${COMPOSE_DIR}" && docker compose "$@")
}

usage() {
  cat <<EOF
Local Kafka stack (audit-manager). Deps in Docker; service on the host.

  ./run-local-stack.sh up       mint IAM token, start Kafka :9092 + WireMock :8082 + UI :8092
  ./run-local-stack.sh down     stop containers
  ./run-local-stack.sh wipe     down -v then up
  ./run-local-stack.sh status
  ./run-local-stack.sh logs [kafka|kafka-ui]
  ./run-local-stack.sh smoke    POST /audits then GET /audits/search
  ./run-local-stack.sh help

Host JVM:
  MOSIP_AUDIT_KAFKA_ENABLED=true ./run-local.sh init
  MOSIP_AUDIT_KAFKA_ENABLED=true ./run-local.sh start
EOF
}

need_docker() {
  command -v docker >/dev/null 2>&1 || { echo "error: docker is required" >&2; exit 1; }
}

mint_token() {
  local ks="${AUDIT_LOCAL_KEYSTORE:-${SCRIPT_DIR}/../../../id-repository/id-repository/local-dev-setup/keys/mosip-idrepo-ks.p12}"
  local src="${SCRIPT_DIR}/deps/wiremock/MintLocalToken.java"
  local out="${SCRIPT_DIR}/.local/mint"
  local map="${SCRIPT_DIR}/deps/wiremock/mappings"
  [[ -f "$ks" ]] || { echo "error: keystore not found: $ks" >&2; exit 1; }
  mkdir -p "$out"
  javac -d "$out" "$src"
  java -cp "$out" MintLocalToken "$ks" "$map"
}

cmd_up() {
  need_docker
  mint_token
  echo "==> kafka + wiremock + kafka-ui up"
  compose up -d --remove-orphans
  compose ps
  echo "Kafka     localhost:9092"
  echo "Kafka UI  http://127.0.0.1:8092"
  echo "WireMock  http://127.0.0.1:8082/v1/authmanager/authenticate/clientidsecretkey"
  echo "next: MOSIP_AUDIT_KAFKA_ENABLED=true ${SCRIPT_DIR}/run-local.sh start"
}

cmd_down() {
  need_docker
  echo "==> kafka down"
  compose down
}

cmd_wipe() {
  need_docker
  echo "==> kafka wipe (volumes)"
  compose down -v
  cmd_up
}

cmd_status() {
  need_docker
  compose ps -a
}

cmd_logs() {
  need_docker
  compose logs -f "${1:-kafka}"
}

cmd_smoke() {
  "${SCRIPT_DIR}/run-local.sh" kafka-smoke
}

main() {
  local cmd="${1:-up}"
  shift || true
  case "$cmd" in
    -h|--help|help) usage ;;
    up) cmd_up ;;
    down) cmd_down ;;
    wipe) cmd_wipe ;;
    status) cmd_status ;;
    logs) cmd_logs "${1:-kafka}" ;;
    smoke) cmd_smoke ;;
    *) echo "error: unknown command '$cmd'" >&2; usage; exit 1 ;;
  esac
}

main "$@"
