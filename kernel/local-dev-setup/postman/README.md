# Postman — Audit Manager Local APIs

## Import

1. [Audit-Manager-Local.postman_collection.json](Audit-Manager-Local.postman_collection.json)
2. [Audit-Manager-Local.postman_environment.json](Audit-Manager-Local.postman_environment.json)

Select environment **Audit-Manager-Local**. No token.

## Start the service

```bat
cd ..
run-local.bat start
```

Kafka path: `run-local-stack.bat up` then `set MOSIP_AUDIT_KAFKA_ENABLED=true` and `run-local.bat start`.

## Suggested order

1. **00 - Health** — actuator, OpenAPI, Swagger UI
2. **01 - POST /audits** — happy path, prereg/ida samples, bad timestamp
3. **02 - Search** — local `from`/`to` on `log_dtimes`
4. **03 - Stats** — dashboard aggregates

Million-record load is **not** Postman. Use [`../perf/README.md`](../perf/README.md).

## Environment

| Variable | Default | Purpose |
|----------|---------|---------|
| `baseUrl` | `http://127.0.0.1:8081/v1/auditmanager` | Service |
| `kafkaUi` | `http://127.0.0.1:8092` | Kafka UI |
| `applicationId` | `audit` | Search filter |
| `eventType` | `SYSTEM` | Search filter |

Collection pre-request sets `utcNow` (POST) and `fromLocal` / `toLocal` / `dayFrom` / `dayTo` (search).
