# helm/auditmanager/

```
.
├── Chart.yaml
├── values.yaml
└── templates/   deployment service virtualservice servicemonitor extra-list service-account
```

image `kernel-auditmanager-service` · `:8081` · health `/v1/auditmanager/actuator/health`
Keycloak `mosip-audit-client`: `/v1/auditmanager/login/` · `/login-redirect/` · `validateToken` · `/logout/user`
edit `values.yaml` + templates · no `run-local`
