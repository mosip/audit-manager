#!/bin/bash
# Installs auditmanager-ui helm chart
## Usage: ./install.sh [kubeconfig]

if [ $# -ge 1 ] ; then
  export KUBECONFIG=$1
fi

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
NS=kernel
CHART_VERSION=0.0.1-develop

echo Create $NS namespace
kubectl get ns $NS >/dev/null 2>&1 || kubectl create ns $NS

function installing_auditmanager_ui() {
  echo Istio label
  kubectl label ns $NS istio-injection=enabled --overwrite
  helm repo update

  echo Copy configmaps
  COPY_UTIL=$SCRIPT_DIR/../copy_cm.sh
  if [ -x "$COPY_UTIL" ]; then
    "$COPY_UTIL"
  fi

  API_HOST=$(kubectl get cm global -n default -o jsonpath={.data.mosip-api-internal-host} 2>/dev/null | tr -d '\r\n')
  if [ -z "$API_HOST" ]; then
    API_HOST=$(kubectl get cm global -o jsonpath={.data.mosip-api-internal-host} | tr -d '\r\n')
  fi
  echo "Using audit.apiHost: '$API_HOST'"

  echo Installing auditmanager-ui
  helm -n $NS install auditmanager-ui mosip/auditmanager-ui --set audit.apiHost=$API_HOST --version $CHART_VERSION

  kubectl -n $NS get deploy -l app.kubernetes.io/name=auditmanager-ui -o name | xargs -n1 -t kubectl -n $NS rollout status

  echo Installed auditmanager-ui
  return 0
}

set -e
set -o errexit
set -o nounset
set -o errtrace
set -o pipefail
installing_auditmanager_ui
