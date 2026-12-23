# Auditmanager 

## Overview
Refer [Commons](https://docs.mosip.io/1.2.0/modules/commons).

One folder per component, matching [`helm/`](../helm):

| Component | Scripts |
| --- | --- |
| Audit manager service | [`auditmanager/`](auditmanager/) |
| Audit manager dashboard | [`auditmanager-ui/`](auditmanager-ui/) |

`copy_cm.sh` is a shared helper called by the component install scripts.

## Install 
```
./install.sh [kubeconfig]
```
Installs `auditmanager`, then `auditmanager-ui`. To install only one, run the `install.sh` in its folder. Dashboard: `https://<mosip-api-internal-host>/audit-manager-ui/`.

## Uninstall and restart
Run `delete.sh` or `restart.sh` in the component's folder.
