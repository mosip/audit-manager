# helm/

```
.
├── auditmanager/       Boot :8081 /v1/auditmanager
│   ├── Chart.yaml
│   ├── values.yaml
│   └── templates/      deployment service virtualservice servicemonitor extra-list service-account
└── auditmanager-ui/    nginx :8080 /audit-manager-ui
    ├── Chart.yaml
    ├── values.yaml
    └── templates/      + configmap → assets/config.json
```

ver `0.0.1-develop` · Bitnami `common` 1.x · edit values/image/tag · no Java pins · no `run-local`
