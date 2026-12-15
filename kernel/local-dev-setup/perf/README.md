# Performance load (up to 1 million events)

POST `/audits` stays frozen. Load either hits that HTTP API or writes **Audit JSON** to Kafka for `AuditKafkaWriter` (same path as the live service).

## Prerequisites

- Host JVM running (`run-local.bat start`)
- **Python 3** on PATH (`py -3` or `python`)
- For Kafka / million: Docker Kafka up + `MOSIP_AUDIT_KAFKA_ENABLED=true`
- Optional: [k6](https://k6.io) for VU-based HTTP

H2 in-memory can OOM at ~1e6 rows. Prefer Kafka + `mosip.audit.kafka.batch-size=500` (restart host after changing `application-local.properties`).

## Million (Kafka, recommended)

```bat
cd ..
run-local-stack.bat up
set MOSIP_AUDIT_KAFKA_ENABLED=true
run-local.bat start
cd perf
run-perf.bat million
```

`million` = produce 1 000 000 messages → wait `audit-writer` lag 0 → `GET /audits/search` total ≥ 1e6.

Or step by step:

```bat
run-perf.bat kafka 1000000
run-perf.bat drain
run-perf.bat verify 1000000
```

## HTTP (JDBC or Kafka behind POST)

Warm-up 10k, then scale:

```bat
run-perf.bat http 10000 16
run-perf.bat http 1000000 32
```

k6 (shared iterations across VUs):

```bat
run-perf.bat k6 10000 20
run-perf.bat k6 1000000 50
```

Read-side while loading:

```bat
run-perf.bat search 60s
```

## Commands

| Command | Default | What |
|---------|---------|------|
| `http [n] [workers]` | 10000 / 16 | POST `/audits` |
| `kafka [n]` | 1000000 | console-producer → `mosip.audit.app-audit-log` |
| `k6 [n] [vus]` | 10000 / 20 | k6 POST |
| `search [duration]` | 60s | k6 GET search + stats |
| `drain` | | wait consumer lag 0 |
| `verify [n]` | 1 | poll search `total` |
| `million` | | kafka 1e6 + drain + verify |

Search `from`/`to` are **server local** on `log_dtimes`. Kafka UI: http://127.0.0.1:8092
