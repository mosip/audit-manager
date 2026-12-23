#!/bin/bash
# Installs auditmanager and auditmanager-ui by calling each component's install script
## Usage: ./install.sh [kubeconfig]

if [ $# -ge 1 ] ; then
  export KUBECONFIG=$1
fi

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)

function installing_all() {
  "$SCRIPT_DIR/auditmanager/install.sh"
  "$SCRIPT_DIR/auditmanager-ui/install.sh"

  echo Installed auditmanager services
  return 0
}

# set commands for error handling.
set -e
set -o errexit   ## set -e : exit the script if any statement returns a non-true return value
set -o nounset   ## set -u : exit the script if you try to use an uninitialised variable
set -o errtrace  # trace ERR through 'time command' and other functions
set -o pipefail  # trace ERR through pipes
installing_all   # calling function
