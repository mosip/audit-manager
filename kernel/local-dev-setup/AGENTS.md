# local-dev-setup

Bitnami Kafka + ZooKeeper in Docker (same family as cluster); host JVM. How-to: `LOCAL-DEV-SETUP.md`.

```text
Ports
├─ 9092   Kafka CLIENT (advertised localhost:9092)
├─ 8092   Kafka UI  http://127.0.0.1:8092
├─ 8082   WireMock  clientidsecretkey JWT kept in mappings (10y)
└─ 8081   host app  /v1/auditmanager

Files
├─ deps/docker-compose.yml     zookeeper + kafka + kafka-ui + wiremock
├─ deps/wiremock/mappings/     auth-client-token.json · oidc-certs.json (10y, committed)
├─ sample-audit.json           POST /audits body (UTC .SSS'Z')
├─ postman/                    collection + env
├─ perf/                       http|kafka|k6|million  (load.py)
├─ run-local.bat|.sh           init|start|stop|smoke|test|all|docker|up|down|wipe|kafka-smoke
└─ run-local-stack.bat|.sh     up|down|wipe|status|logs|smoke

Cmds
├─ run-local.bat init && start && smoke
├─ Kafka: up → MOSIP_AUDIT_KAFKA_ENABLED=true start → kafka-smoke
└─ perf: run-perf.bat million  (1e6 via Kafka) · Postman import postman/
```

## Rules

- Edit only this tree + service `application-local.properties`.
- Deps in Compose; never put the Boot service in Compose.
- Topic `mosip.audit.app-audit-log` · group `audit-writer` · `acks=all` · `mosip.audit.kafka.batch-size` (default 50).
- `MOSIP_AUDIT_KAFKA_ENABLED=false` → JDBC `AuditHandlerImpl` (old path, no broker).
- Topic logs: named volume `audit-kafka-data` (`/bitnami/kafka`). `down` keeps; **`wipe` deletes**. Local RF=1; cluster is 5 brokers RF=3.
- After `wipe`: Kafka already `up`; restart host with Kafka enabled (H2 was in-memory).
- Swagger on `:8081` (not Angular `:4200`). No Authorize (`@PreAuthorize` commented).
- GC flags only here (not Dockerfile). Logs `.local/` (gitignored).
