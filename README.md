[![Maven Package upon a push](https://github.com/mosip/audit-manager/actions/workflows/push_trigger.yml/badge.svg?branch=develop)](https://github.com/mosip/audit-manager/actions/workflows/push_trigger.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=mosip_audit-manager&metric=alert_status)](https://sonarcloud.io/dashboard?branch=develop&id=mosip_audit-manager)

# Audit Manager

Centralised, tamper-evident audit trail for the MOSIP identity platform. Other services call a single HTTP endpoint to persist events into `audit.app_audit_log`. The Angular dashboard reads the same table through search and stats APIs.

| | |
|---|---|
| **JDK** | 21 |
| **Spring Boot** | 4.1.1 (**no** `kernel-bom`) |
| **Spring Cloud** | 2025.1.3 |
| **springdoc** | 3.1.1 |
| **JSON** | Jackson **2.22.3** (`com.fasterxml.jackson` via `spring-boot-jackson2` — **not** Jackson 3 / `tools.jackson`) |
| **Module version** | `1.4.1-SNAPSHOT` |
| **HTTP port / context** | `8081` / `/v1/auditmanager` |
| **Coverage** | JaCoCo / Sonar **90%** instruction and line (config, dto, entity, exception, constant, repository, request, `*BootApplication` excluded) |
| **Git metadata** | `service-git.properties` (git-commit-id-plugin) |
| **License** | [MPL 2.0](LICENSE) — see [NOTICE](NOTICE) · Copyright (c) 2018-2026 MOSIP |

**Quick links (after `kernel/local-dev-setup/run-local … start`):**

| Purpose | URL |
|---------|-----|
| Health | http://localhost:8081/v1/auditmanager/actuator/health |
| Swagger UI | http://localhost:8081/v1/auditmanager/swagger-ui/index.html |
| OpenAPI | http://localhost:8081/v1/auditmanager/v3/api-docs |
| Audits API | `POST` http://localhost:8081/v1/auditmanager/audits |
| Search | `GET` http://localhost:8081/v1/auditmanager/audits/search?from=&to=&q=&size= |
| Stats | `GET` http://localhost:8081/v1/auditmanager/audits/stats?from=&to= |
| Audit dashboard | http://127.0.0.1:4200 (`cd ui && run-local.bat start`) |

Swagger UI has **no Authorize button**. `@PreAuthorize` on `POST /audits` is commented out, so Try-it-out needs no token. `mosip.global.end-points` already includes `/**/audits/**`.

---

## Modules

| Module | Role |
|--------|------|
| [`kernel-auditmanager-api`](kernel/kernel-auditmanager-api/) | Embeddable library: entity, repository, `AuditUtils`, `AuditHandlerImpl`, builder |
| [`kernel-auditmanager-service`](kernel/kernel-auditmanager-service/) | Runnable Spring Boot service (fat ZIP JAR) |
| [`ui`](ui/) | Angular dashboard (pre-reg look, Grafana-style explorer) · Helm `auditmanager-ui` |

```
POST /v1/auditmanager/audits
  → Controller → ServiceImpl → AuditHandlerImpl
      → kafka.enabled=false → AuditRepository.save
      → kafka.enabled=true  → Kafka (acks=all) → batch INSERT
GET  /v1/auditmanager/audits/search|/audits/stats  (from/to, q, size ≤200, max 31 days)
  → ui/ dashboard :4200
```

Frozen contract: **do not change** `POST /v1/auditmanager/audits` path, wrapper, or success `{ "status": true }`.

---

## Prerequisites

- **JDK 21**, **Maven 3.9+**
- **Docker** (optional — Kafka in `kernel/local-dev-setup`, or `run-local … docker`)
- Local SNAPSHOTs (or your snapshot repo), aligned with **commons** / **bio-utils**:
  - `commons/kernel` → `kernel-core`, `kernel-auth-adapter`
- Config (production): [mosip-config](https://github.com/mosip/mosip-config)

---

## Build

```bash
cd kernel
mvn clean install "-Dgpg.skip=true"
```

| Goal | Command |
|------|---------|
| Skip tests | `mvn clean install "-DskipTests=true" "-Dgpg.skip=true"` |
| One module | `mvn test -pl kernel-auditmanager-service "-Dgpg.skip=true"` |
| One test class | `mvn test -pl kernel-auditmanager-service "-Dtest=AuditServiceTest" "-Dgpg.skip=true"` |
| Coverage | `mvn verify "-Dgpg.skip=true"` then `*/target/site/jacoco/index.html` (gate **90%**) |
| OpenAPI JSON | `mvn verify -pl kernel-auditmanager-service -P openapi-doc-generate-profile "-Dgpg.skip=true"` |

`init` / `test` in `kernel/local-dev-setup/run-local.*` run Maven from the **kernel reactor** so the sibling API is installed (not a stale Central SNAPSHOT).

---

## Local setup

All host JVM and Kafka testing lives in [`kernel/local-dev-setup/`](kernel/local-dev-setup/) (id-repository style: deps in Docker, service on the host). Guide: [`LOCAL-DEV-SETUP.md`](kernel/local-dev-setup/LOCAL-DEV-SETUP.md).

- Windows cmd: `kernel/local-dev-setup/run-local.bat`
- Linux / macOS / Git Bash: `kernel/local-dev-setup/run-local.sh`

Working directory must be **`kernel/local-dev-setup/`**. Logs and PID: `kernel/local-dev-setup/.local/` (gitignored).

### Commands

| Command | What it does |
|---------|----------------|
| `init` | Maven `clean install` of the kernel reactor (skip tests) |
| `start` | Start on port **8081**, wait until ready, print URLs |
| `smoke` | `GET …/actuator/health` and Swagger UI |
| `stop` | Stop the process |
| `test` | Maven unit tests + JaCoCo |
| `all` | `init` + `test` + `start` + `smoke` |
| `docker` | `init`, docker build, run |
| `up` / `down` | Kafka :9092 + UI :8092 (`down` **keeps** topic logs) |
| `wipe` | Kafka `down -v` then `up` — **deletes** topic logs |
| `kafka-smoke` | POST `/audits` then GET `/audits/search` |
| _(no args)_ / `help` | Usage + endpoint URLs |

Default profile is **`local`** (H2 in-memory). `start` uses Generational ZGC and MOSIP `--add-opens` / `--enable-preview`. GC flags stay in `kernel/local-dev-setup/run-local.*`, not in the Dockerfile.

### Windows (cmd)

```bat
cd kernel\local-dev-setup
run-local.bat init
run-local.bat start
run-local.bat smoke
```

```bat
set PORT=8081
set SPRING_PROFILES_ACTIVE=local
set SPRING_CLOUD_CONFIG_URI=http://localhost:51000
set SPRING_CLOUD_CONFIG_LABEL=master
set loader_path_env=.
run-local.bat start
```

### Linux / macOS / Git Bash

```bash
cd kernel/local-dev-setup
chmod +x run-local.sh run-local-stack.sh
./run-local.sh init
./run-local.sh start
./run-local.sh smoke
```

### Environment variables

| Variable | Default | Meaning |
|----------|---------|---------|
| `PORT` | `8081` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | `local` | Spring profile (`local` = H2) |
| `SPRING_CLOUD_CONFIG_URI` | _(empty)_ | Config-server URI |
| `SPRING_CLOUD_CONFIG_LABEL` | _(empty)_ | Config-server label / branch |
| `loader_path_env` | `.` | Optional extra JARs (`-Dloader.path`); auth-adapter is in the fat JAR |
| `IMAGE` | `kernel-auditmanager-service` | Docker image name |
| `JDK_JAVA_OPTIONS` | _(empty)_ | Extra JVM options for `docker` runs |

---

## Configuration

Production config is served by Spring Cloud Config (`kernel-auditmanager-service`):

1. [application-default.properties](https://github.com/mosip/mosip-config/blob/master/application-default.properties)
2. [kernel-default.properties](https://github.com/mosip/mosip-config/blob/master/kernel-default.properties)

Local profiles under `kernel/kernel-auditmanager-service/src/main/resources/`:

| Profile | DB | Config server |
|---------|-----|---------------|
| `local` | H2 in-memory | disabled |
| `dev` | PostgreSQL (see `application-dev.properties`) | disabled |

### Notable properties

| Property | Meaning |
|----------|---------|
| `server.port` / `server.servlet.path` | `8081` / `/v1/auditmanager` |
| `spring.http.converters.preferred-json-mapper` | `jackson2` (keep Jackson 2) |
| `mosip.audit.kafka.enabled` | Optional Kafka buffer (default `false` = old JDBC `POST /audits`) |
| `mosip.audit.kafka.topic` | `mosip.audit.app-audit-log` |
| `mosip.audit.kafka.group-id` | `audit-writer` |
| `mosip.audit.kafka.batch-size` | Kafka poll + DB `saveAll` chunk (default `50`; from config-server) |
| `mosip.role.auditmanager.postaudits` | Roles when `@PreAuthorize` is enabled |
| `openapi.*` | Swagger title, license, relative server URL |

`POST /audits` `actionTimeStamp` must be UTC `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'` (KER-AUD-002 otherwise).

---

## Database

- Schema / table: `audit.app_audit_log` (search uses `log_dtimes`, not `action_dtimes`)
- DDL: `spring.jpa.hibernate.ddl-auto=none` in prod — scripts in [`db_scripts/mosip_audit/`](db_scripts/mosip_audit/)
- Upgrades: [`db_upgrade_scripts/`](db_upgrade_scripts/) — **one-version hops only** (`1.3.2_to_1.4.0`, `1.4.0_to_1.4.1`). `upgrade.sh` uses `sql/${CURRENT_VERSION}_to_${UPGRADE_VERSION}_upgrade.sql` and the matching `_rollback.sql` (same from_to, not reversed).
- `1.4.0_to_1.4.1` creates partitioned `audit.app_audit_log_p` (RANGE on `log_dtimes`) in parallel; JPA still writes `app_audit_log` until cutover.

---

## Kafka (optional)

Default **off** for H2 / CI. Same pattern as id-repository: deps in Docker, service on the host. Guide: [`kernel/local-dev-setup/LOCAL-DEV-SETUP.md`](kernel/local-dev-setup/LOCAL-DEV-SETUP.md).

```bat
cd kernel\local-dev-setup
run-local-stack.bat up
set MOSIP_AUDIT_KAFKA_ENABLED=true
run-local.bat start
run-local.bat kafka-smoke
```

Local Kafka is **Bitnami 3.2 + ZooKeeper** (Compose). Kafka UI: http://127.0.0.1:8092 (topic `mosip.audit.app-audit-log`). `POST /audits` is unchanged: handler publishes JSON (`acks=all`) and `AuditKafkaWriter` batch-inserts. Cluster stays Bitnami (5 brokers); this repo does not deploy Strimzi.

**Kafka topic logs are not the audit database.** After a row is in `app_audit_log`, Kafka still keeps a copy until retention or `wipe`. Local rules:

| Action | Kafka topic (`mosip.audit.app-audit-log`) | Searchable rows (local H2) |
|--------|-------------------------------------------|----------------------------|
| Broker / container **restart**, `up`, `down` then `up` | **Kept** (named volume `audit-kafka-data`) | Unchanged (JVM still running) |
| **`wipe`** (`down -v`) | **Deleted** | Unchanged until JVM restart |
| Host **`stop` / `start`** | Kept | **Deleted** (H2 is in-memory) |

**`wipe` is the only command that drops Kafka logs.** `down` without `-v` keeps the volume. After JVM restart, `audit-writer` does **not** replay already-consumed offsets — search stays empty until new `POST /audits`. Production uses PostgreSQL, not H2.

---

## Docker & deploy

```bash
cd kernel/kernel-auditmanager-service
docker build -t kernel-auditmanager-service .
# or from kernel/local-dev-setup: run-local.bat docker / ./run-local.sh docker
```

Helm: [`helm/auditmanager/`](helm/auditmanager/) (service) and [`helm/auditmanager-ui/`](helm/auditmanager-ui/) (dashboard, nginx **8080**, cluster Service 80 → 8080). Install helper: [`deploy/install.sh`](deploy/) installs both; each component's own scripts are in [`deploy/auditmanager/`](deploy/auditmanager/) and [`deploy/auditmanager-ui/`](deploy/auditmanager-ui/). Cluster URL: `/audit-manager-ui/`.

Runtime env (container): `active_profile_env`, `spring_config_label_env`, `spring_config_url_env`, `loader_path_env` (optional extras). `kernel-auth-adapter` is bundled in the Boot fat JAR from Maven (no `configure_start.sh` / `iam_adapter_url_env` wget).

---

## Audit dashboard

MOSIP pre-reg look (teal header, pink actions) with Grafana-style time range, hourly volume, application-wise column/donut charts (click an app to filter details), and event table.

```bat
cd ui
run-local.bat init
run-local.bat start
```

Open http://127.0.0.1:4200 — the Angular proxy forwards `/v1/auditmanager` to `:8081`. `GET /audits/search` and `GET /audits/stats` require `from`/`to` (max 31 days). Local UI port is **4200**; cluster nginx listens on **8080**.

---

## API

`POST /audits` with MOSIP `RequestWrapper<AuditRequestDto>`. Success body: `ResponseWrapper` with `status: true`.

Roles (when adapter / `@PreAuthorize` enabled): configured via `mosip.role.auditmanager.postaudits`.

Functional tests: [mosip-functional-tests](https://github.com/mosip/mosip-functional-tests).

---

## Notices & licenses

Third-party attributions and the MOSIP license matrix: [NOTICE](NOTICE). Full texts: [`licenses/`](licenses/).

---

## License

[Mozilla Public License 2.0](LICENSE)
