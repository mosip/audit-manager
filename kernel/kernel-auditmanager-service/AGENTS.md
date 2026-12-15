# kernel-auditmanager-service/

```
AuditManagerBootApplication
├── controller/
│   ├── AuditManagerController     POST /audits   FROZEN
│   └── AuditSearchController      GET /audits/search · /audits/stats
├── service/
│   ├── AuditManagerServiceImpl    → AuditHandler
│   └── AuditSearchService         from/to ≤31d · q · page ≤200
├── kafka/                         if mosip.audit.kafka.enabled
│   ├── KafkaAuditHandler          @Primary
│   ├── AuditKafkaProducer         acks=all
│   └── AuditKafkaWriter           batch INSERT · skip dup log_id
├── config/                        SwaggerConfig · no Authorize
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
pom: `spring-boot-jackson2` · `spring-boot-starter-cache` (swagger-ui NullValue) · `kernel-auth-adapter` in fat JAR · ZIP · no `kernel-bom`
do not change `POST /audits` · Dockerfile has no GC flags
