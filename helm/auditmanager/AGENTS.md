# helm/auditmanager/

```
.
├── Chart.yaml
├── values.yaml
└── templates/   deployment service virtualservice servicemonitor extra-list service-account
```

image `kernel-auditmanager-service` · `:8081` · health `/v1/auditmanager/actuator/health`
edit `values.yaml` + templates · no `run-local`
