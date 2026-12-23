# deploy/

```
.
├── install.sh [kubeconfig]   wrapper: auditmanager/install.sh → auditmanager-ui/install.sh
├── copy_cm.sh                shared · called by component install.sh
├── auditmanager/             install.sh delete.sh restart.sh
└── auditmanager-ui/          install.sh delete.sh restart.sh
```

NS `kernel` · charts `0.0.1-develop` · no `run-local`
