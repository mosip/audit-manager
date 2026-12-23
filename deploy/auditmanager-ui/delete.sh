#!/bin/bash
# Uninstalls auditmanager-ui helm chart
## Usage: ./delete.sh [kubeconfig]

if [ $# -ge 1 ] ; then
  export KUBECONFIG=$1
fi

function deleting_auditmanager_ui() {
  NS=kernel
  while true; do
      read -p "Are you sure you want to delete auditmanager-ui helm chart?(Y/n) " yn
      if [ "$yn" = "Y" ]
        then
          helm -n $NS delete auditmanager-ui
          break
        else
          break
      fi
  done
  return 0
}

set -e
set -o errexit
set -o nounset
set -o errtrace
set -o pipefail
deleting_auditmanager_ui
