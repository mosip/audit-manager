# helm/auditmanager-ui/

```
.
├── Chart.yaml
├── values.yaml          springServicePort 8080
└── templates/           deployment service virtualservice configmap extra-list
```

image `audit-manager-ui` · nginx `:8080` · prefix `/audit-manager-ui/`
ConfigMap → `assets/config.json` (`baseUrl` · `login` · `logout` · `validateToken` · `BASE_URL` · `AUDIT_URL`) + nginx `default.conf`
mosip-config `audit-default.properties` `auth.allowed.urls` must include `https://${mosip.audit.host}/audit-manager-ui/`
Keycloak `mosip-audit-client` Valid Redirect URIs: `https://<api-internal>/v1/auditmanager/login-redirect/*`
secret from config-server override `mosip.audit.client.secret` (not `mosip.admin.client.secret`)
edit `values.yaml` + templates · no `run-local`
