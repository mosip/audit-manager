# Audit Manager UI

## Install

```sh
./install.sh [kubeconfig]
```

Opens at `https://<mosip-api-internal-host>/audit-manager-ui/`. API calls go to `/v1/auditmanager/` on the same host (`audit.apiHost` from the `global` ConfigMap).

## Uninstall

```sh
./delete.sh [kubeconfig]
```

## Restart

```sh
./restart.sh [kubeconfig]
```
