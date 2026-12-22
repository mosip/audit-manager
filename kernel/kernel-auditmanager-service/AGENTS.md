# kernel-auditmanager-service/

```
AuditManagerBootApplication
├── controller/
│   ├── AuditManagerController     POST /audits   FROZEN
│   └── AuditSearchController      GET /audits/search · /audits/stats · /audits/export · /audits/{logId}
├── service/
│   ├── AuditManagerServiceImpl    → AuditHandler
│   └── AuditSearchService         from/to ≤31d · q · page ≤200
├── kafka/                         if mosip.audit.kafka.enabled
│   ├── KafkaAuditHandler          @Primary
│   ├── AuditKafkaProducer         acks=all
│   └── AuditKafkaWriter           batch INSERT · skip dup log_id
├── config/                        SwaggerConfig · LogoutCookieExpiryFilter · no Authorize
├── exception/                     ApiExceptionHandler (audit package only)
└── dto/ constant/
```

```
resources/
├── bootstrap.properties           :8081 /v1/auditmanager · jackson2
├── application-local.properties   H2 schema AUDIT
└── application-dev.properties     PostgreSQL
```

run: `../local-dev-setup/run-local.bat|sh` `init|start|smoke|stop|test|all|docker`
local: `:8081` `/v1/auditmanager` · swagger Try-it-out (no token)
kafka: off=`MOSIP_AUDIT_KAFKA_ENABLED=false` JDBC · on=`up` + `true` · `batch-size` 50 from config · UI `:8092`
pom: `spring-boot-jackson2` · `spring-boot-starter-cache` (swagger-ui NullValue) · `kernel-auth-adapter` · `kernel-authcodeflowproxy-api` in fat JAR · ZIP · no `kernel-bom`
cluster Keycloak on this service: `/v1/auditmanager/login/` · `/login-redirect/` · `/authorize/admin/validateToken` · `/logout/user`
cluster config: `spring.cloud.config.name=kernel,audit` · copy `audit-default.properties` to mosip-config (do not last-win those keys in kernel-default)
Keycloak `mosip-audit-client` Valid Redirect URIs: `https://<api-internal>/v1/auditmanager/login-redirect/*` · Valid post-logout URIs: `https://${mosip.audit.host}/audit-manager-ui/`
do not change `POST /audits` · Dockerfile has no GC flags
