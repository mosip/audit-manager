# kernel/

```
.
├── pom.xml                          Boot 4.1.1 parent · jackson2.bom 2.22.3 · no kernel-bom
├── kernel-auditmanager-api/         library — see that AGENTS.md
├── kernel-auditmanager-service/     Boot ZIP — see that AGENTS.md
└── local-dev-setup/                 Bitnami Kafka + ZK Docker + host JVM — local-dev-setup/AGENTS.md
```

`mvn clean install "-Dgpg.skip=true"`
prereq: `../commons/kernel` → `kernel-core` · `kernel-auth-adapter` · `kernel-authcodeflowproxy-api`
test: `local-dev-setup/run-local.bat|sh` `init|start|smoke` · Kafka `up` then `MOSIP_AUDIT_KAFKA_ENABLED=true`
