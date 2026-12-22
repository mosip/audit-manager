# Local setup for Audit Manager

Docker Compose runs **Bitnami Kafka** (`mosipid/kafka:3.2.1-debian-11-r9`, same image as cluster) **+ ZooKeeper** and a UI. `kernel-auditmanager-service` stays on the host. Local is **1 broker, RF=1**; cluster is 5 brokers, RF=3. All local testing is from this folder — there is no `run-local` next to the service module. `POST /v1/auditmanager/audits` does not change: with Kafka on, the handler publishes JSON and `AuditKafkaWriter` inserts the row.

| Service | Host URL / port |
|---|---|
| **Audit Manager** | `http://127.0.0.1:8081/v1/auditmanager` |
| Kafka | `localhost:9092` |
| Kafka UI | `http://127.0.0.1:8092` |
| WireMock IAM | `http://127.0.0.1:8082` |
| Swagger | `http://127.0.0.1:8081/v1/auditmanager/swagger-ui/index.html` |

WireMock serves a committed 10-year JWT from `deps/wiremock/mappings/auth-client-token.json` (`POST /v1/authmanager/authenticate/clientidsecretkey`) and the matching public key from `oidc-certs.json`. Local UI (`config.local.json`) stores that token in the `Authorization` cookie. Cluster login is Keycloak through this service: `https://<api-internal>/v1/auditmanager/login/`.

## Requirements

| Tool | Check |
|---|---|
| JDK 21 | `java -version` |
| Maven 3.9+ | `mvn -version` |
| Docker Desktop + Compose V2 | `docker compose version` |
| curl | `curl --version` (Windows: `curl.exe`) |

## Quick setup

From `kernel/local-dev-setup/`:

```bat
run-local.bat init
run-local.bat start
run-local.bat smoke
```

```bash
./run-local.sh init
./run-local.sh start
./run-local.sh smoke
```

Kafka path (optional):

```bat
run-local-stack.bat up
set MOSIP_AUDIT_KAFKA_ENABLED=true
run-local.bat start
run-local.bat kafka-smoke
```

Open Kafka UI → cluster **audit-local** → topic `mosip.audit.app-audit-log`.

**Persistence:** topic logs live on named volume `audit-kafka-data` (`/bitnami/kafka`; `down` / broker restart keep them). ZooKeeper data is `audit-zookeeper-data`. **`wipe` is the only reset** (`down -v`). Local H2 is in-memory: host `stop`/`start` clears searchable rows; Kafka does not replay consumed offsets. Production uses PostgreSQL.

## Commands

Host JVM (`run-local.bat|sh`):

| Command | What it does |
|---------|----------------|
| `init` | Maven `clean install` of the kernel reactor (skip tests) |
| `start` | Start on port **8081**, wait until ready |
| `smoke` | `GET …/actuator/health` and Swagger UI |
| `stop` | Stop the process |
| `test` | Maven unit tests |
| `all` | `init` + `test` + `start` + `smoke` |
| `docker` | `init`, docker build, run |
| `up` / `down` | Kafka compose (`down` keeps volume `audit-kafka-data`) |
| `wipe` | Kafka `down -v` then `up` — **deletes** topic logs |
| `kafka-smoke` | POST `/audits` then GET `/audits/search` |

Docker Kafka (`run-local-stack.bat|sh`):

| Command | What it does |
|---------|----------------|
| `up` | Start Kafka + Kafka UI |
| `down` | Stop containers (keep volume) |
| `wipe` | `down -v` then `up` |
| `status` | `docker compose ps` |
| `logs [svc]` | Follow logs (`kafka` default) |
| `smoke` | Same as `kafka-smoke` |

Logs and PID: `.local/` (gitignored). `start` uses Generational ZGC; GC flags stay here, not in the Dockerfile.

## Manual curl

`actionTimeStamp` on POST must be UTC `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'` (KER-AUD-002 otherwise). Search `from`/`to` are **server local** `LocalDateTime` on `log_dtimes` (no `Z`). Body: [`sample-audit.json`](sample-audit.json) — smoke scripts stamp *now* before POST.

```bat
curl.exe -sS -X POST http://127.0.0.1:8081/v1/auditmanager/audits -H "Content-Type: application/json" --data-binary @sample-audit.json
curl.exe -sS "http://127.0.0.1:8081/v1/auditmanager/audits/search?from=2026-12-14T00:00:00&to=2026-12-15T00:00:00"
```

Console consumer:

```bat
docker exec audit-kafka kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic mosip.audit.app-audit-log --from-beginning --timeout-ms 5000
```

## Properties

Host profile `local` (H2). Kafka flag from the environment, not committed as `true`:

| Property | Value |
|----------|-------|
| `mosip.audit.kafka.enabled` | `false` default (old JDBC). `true` via `MOSIP_AUDIT_KAFKA_ENABLED` |
| `mosip.audit.kafka.batch-size` | `50` — Kafka poll + DB `saveAll` chunk (config-server / local) |
| `spring.kafka.bootstrap-servers` | `localhost:9092` |
| `mosip.audit.kafka.topic` | `mosip.audit.app-audit-log` |
| `mosip.audit.kafka.group-id` | `audit-writer` |

Default `run-local start` (`MOSIP_AUDIT_KAFKA_ENABLED=false`) is the old path: `POST /audits` → JDBC, no broker. Override `mosip.audit.kafka.batch-size` from mosip-config when Kafka is on.

## Postman and performance

- Collection: [`postman/`](postman/README.md)
- Load (up to 1 million): [`perf/`](perf/README.md)

```bat
cd perf
run-perf.bat million
```
