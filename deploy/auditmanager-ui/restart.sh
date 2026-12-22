#!/bin/bash
# Restart the auditmanager-ui service
## Usage: ./restart.sh [kubeconfig]

if [ $# -ge 1 ] ; then
  export KUBECONFIG=$1
fi

function Restarting_auditmanager_ui() {
  NS=kernel
  kubectl -n $NS rollout restart deploy/auditmanager-ui
  kubectl -n $NS rollout status deploy/auditmanager-ui
  echo Restarted auditmanager-ui
  return 0
}

set -e
set -o errexit
set -o nounset
set -o errtrace
set -o pipefail
Restarting_auditmanager_ui
