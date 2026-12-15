#!/usr/bin/env python3
"""HTTP / Kafka load and verify for local audit-manager. Stdlib only.

  python load.py http --count 10000 --workers 16
  python load.py kafka --count 1000000
  python load.py drain
  python load.py verify --expect 1000000
"""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timedelta, timezone

BASE = os.environ.get("BASE", "http://127.0.0.1:8081/v1/auditmanager")
TOPIC = os.environ.get("KAFKA_TOPIC", "mosip.audit.app-audit-log")
KAFKA_CONTAINER = os.environ.get("KAFKA_CONTAINER", "audit-kafka")
APPS = ("prereg", "ida", "regproc", "resident", "admin", "audit")
TYPES = ("SYSTEM", "USER", "AUTH")
_KAFKA_BIN: str | None = None


def kafka_bin(script: str) -> str:
    """Bitnami: /opt/bitnami/kafka/bin ; Apache image: /opt/kafka/bin."""
    global _KAFKA_BIN
    if _KAFKA_BIN is None:
        probe = (
            "command -v kafka-console-producer.sh "
            "|| ls /opt/bitnami/kafka/bin/kafka-console-producer.sh "
            "|| ls /opt/kafka/bin/kafka-console-producer.sh"
        )
        try:
            out = subprocess.check_output(
                ["docker", "exec", KAFKA_CONTAINER, "sh", "-c", probe],
                text=True,
                stderr=subprocess.STDOUT,
                timeout=20,
            ).strip().splitlines()
            _KAFKA_BIN = os.path.dirname(out[-1]) if out else "/opt/bitnami/kafka/bin"
        except (subprocess.CalledProcessError, FileNotFoundError, subprocess.TimeoutExpired, IndexError):
            _KAFKA_BIN = "/opt/bitnami/kafka/bin"
    return f"{_KAFKA_BIN}/{script}"


def utc_z(dt: datetime | None = None) -> str:
    d = (dt or datetime.now(timezone.utc)).astimezone(timezone.utc)
    return d.strftime("%Y-%m-%dT%H:%M:%S.") + f"{int(d.microsecond / 1000):03d}Z"


def local_iso(dt: datetime | None = None) -> str:
    d = dt or datetime.now()
    return d.strftime("%Y-%m-%dT%H:%M:%S")


def http_body(i: int) -> bytes:
    ts = utc_z()
    app = APPS[i % len(APPS)]
    payload = {
        "id": "mosip.kernel.auditmanager.addAudit",
        "version": "1.0",
        "requesttime": ts,
        "request": {
            "eventId": f"PERF-{i}",
            "eventName": "PerfLoad",
            "eventType": TYPES[i % len(TYPES)],
            "actionTimeStamp": ts,
            "hostName": "local",
            "hostIp": "127.0.0.1",
            "applicationId": app,
            "applicationName": app,
            "sessionUserId": "perf",
            "createdBy": "local-dev-setup",
            "description": "perf http",
        },
    }
    return json.dumps(payload, separators=(",", ":")).encode("utf-8")


def kafka_line(i: int) -> str:
    now = datetime.now()
    ts = now.strftime("%Y-%m-%dT%H:%M:%S.") + f"{int(now.microsecond / 1000):03d}"
    app = APPS[i % len(APPS)]
    rec = {
        "uuid": str(uuid.uuid4()),
        "createdAt": ts,
        "eventId": f"PERF-{i}",
        "eventName": "PerfLoad",
        "eventType": TYPES[i % len(TYPES)],
        "actionTimeStamp": ts,
        "hostName": "local",
        "hostIp": "127.0.0.1",
        "applicationId": app,
        "applicationName": app,
        "sessionUserId": "perf",
        "sessionUserName": None,
        "id": None,
        "idType": None,
        "createdBy": "local-dev-setup",
        "moduleName": "perf",
        "moduleId": "PERF",
        "description": "perf kafka",
    }
    return json.dumps(rec, separators=(",", ":"))


def post_one(i: int, opener: urllib.request.OpenerDirector) -> bool:
    req = urllib.request.Request(
        BASE + "/audits",
        data=http_body(i),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with opener.open(req, timeout=30) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            return bool(body.get("response", {}).get("status"))
    except (urllib.error.URLError, TimeoutError, json.JSONDecodeError, OSError):
        return False


def cmd_http(count: int, workers: int) -> int:
    opener = urllib.request.build_opener()
    ok = 0
    fail = 0
    lock = threading.Lock()
    started = time.perf_counter()
    print(f"==> HTTP POST {count}  workers={workers}  {BASE}/audits")

    def run(i: int) -> bool:
        return post_one(i, opener)

    done = 0
    chunk = max(workers * 8, 256)
    with ThreadPoolExecutor(max_workers=workers) as pool:
        i = 0
        while i < count:
            n = min(chunk, count - i)
            futures = [pool.submit(run, i + j) for j in range(n)]
            for fut in as_completed(futures):
                success = fut.result()
                with lock:
                    if success:
                        ok += 1
                    else:
                        fail += 1
                    done += 1
                    if done % 10000 == 0 or done == count:
                        elapsed = time.perf_counter() - started
                        rps = done / elapsed if elapsed else 0
                        print(f"    {done}/{count}  ok={ok} fail={fail}  {rps:.0f} rps")
            i += n
    elapsed = time.perf_counter() - started
    print(f"done  ok={ok} fail={fail}  {elapsed:.1f}s  {ok / elapsed if elapsed else 0:.0f} ok/s")
    return 0 if fail == 0 else 1


def cmd_kafka(count: int) -> int:
    producer = [
        "docker",
        "exec",
        "-i",
        KAFKA_CONTAINER,
        kafka_bin("kafka-console-producer.sh"),
        "--bootstrap-server",
        "localhost:9092",
        "--topic",
        TOPIC,
    ]
    print(f"==> Kafka produce {count}  topic={TOPIC}  container={KAFKA_CONTAINER}")
    started = time.perf_counter()
    try:
        proc = subprocess.Popen(
            producer,
            stdin=subprocess.PIPE,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
            text=True,
            bufsize=1 << 20,
        )
    except FileNotFoundError:
        print("error: docker is required on PATH", file=sys.stderr)
        return 1
    assert proc.stdin is not None
    try:
        for i in range(count):
            proc.stdin.write(kafka_line(i) + "\n")
            if (i + 1) % 50000 == 0:
                proc.stdin.flush()
                elapsed = time.perf_counter() - started
                print(f"    {i + 1}/{count}  {((i + 1) / elapsed if elapsed else 0):.0f} msg/s")
        proc.stdin.close()
    except (BrokenPipeError, OSError) as exc:
        err = ""
        if proc.stderr:
            try:
                err = proc.stderr.read()
            except OSError:
                pass
        print(f"error: producer pipe broke ({exc})\n{err}", file=sys.stderr)
        proc.kill()
        proc.wait()
        return 1
    rc = proc.wait()
    elapsed = time.perf_counter() - started
    print(f"produced {count} in {elapsed:.1f}s  {count / elapsed if elapsed else 0:.0f} msg/s  rc={rc}")
    if rc != 0 and proc.stderr:
        print(proc.stderr.read(), file=sys.stderr)
    return rc


def search_total() -> int | None:
    now = datetime.now()
    frm = local_iso(now - timedelta(days=1))
    to = local_iso(now + timedelta(minutes=5))
    url = f"{BASE}/audits/search?from={frm}&to={to}&page=0&size=1"
    try:
        with urllib.request.urlopen(url, timeout=60) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            return int(body.get("response", {}).get("total") or 0)
    except (urllib.error.URLError, TimeoutError, json.JSONDecodeError, OSError, ValueError):
        return None


def cmd_verify(expect: int, timeout_s: int) -> int:
    print(f"==> verify search total >= {expect}  (timeout {timeout_s}s)")
    deadline = time.time() + timeout_s
    last = None
    while time.time() < deadline:
        last = search_total()
        print(f"    total={last}")
        if last is not None and last >= expect:
            print("verify ok")
            return 0
        time.sleep(5)
    print(f"error: total={last} expected>={expect}", file=sys.stderr)
    return 1


def cmd_drain(timeout_s: int) -> int:
    cmd = [
        "docker",
        "exec",
        KAFKA_CONTAINER,
        kafka_bin("kafka-consumer-groups.sh"),
        "--bootstrap-server",
        "localhost:9092",
        "--group",
        "audit-writer",
        "--describe",
    ]
    print(f"==> wait consumer lag=0  group=audit-writer  (timeout {timeout_s}s)")
    deadline = time.time() + timeout_s
    while time.time() < deadline:
        try:
            out = subprocess.check_output(cmd, text=True, stderr=subprocess.STDOUT, timeout=30)
        except (subprocess.CalledProcessError, FileNotFoundError, subprocess.TimeoutExpired) as exc:
            print(f"warn: {exc}")
            time.sleep(5)
            continue
        lag = 0
        found = False
        lag_idx = None
        for line in out.splitlines():
            parts = line.split()
            if not parts:
                continue
            upper = [p.upper() for p in parts]
            if "LAG" in upper and "TOPIC" in upper:
                lag_idx = upper.index("LAG")
                continue
            if lag_idx is None or lag_idx >= len(parts):
                continue
            found = True
            try:
                lag += max(0, int(parts[lag_idx]))
            except ValueError:
                pass
        print(f"    lag={lag}\n{out.strip()}")
        if found and lag == 0:
            print("drain ok")
            return 0
        time.sleep(5)
    print("error: consumer still lagging", file=sys.stderr)
    return 1


def main() -> int:
    p = argparse.ArgumentParser(description="Audit manager local load")
    sub = p.add_subparsers(dest="cmd", required=True)
    h = sub.add_parser("http", help="POST /audits")
    h.add_argument("--count", type=int, default=10000)
    h.add_argument("--workers", type=int, default=16)
    k = sub.add_parser("kafka", help="produce Audit JSON to Kafka (writer inserts)")
    k.add_argument("--count", type=int, default=1000000)
    v = sub.add_parser("verify", help="GET /audits/search until total >= expect")
    v.add_argument("--expect", type=int, default=1)
    v.add_argument("--timeout", type=int, default=600)
    d = sub.add_parser("drain", help="wait Kafka consumer lag=0")
    d.add_argument("--timeout", type=int, default=600)
    args = p.parse_args()
    if args.cmd == "http":
        return cmd_http(args.count, args.workers)
    if args.cmd == "kafka":
        return cmd_kafka(args.count)
    if args.cmd == "verify":
        return cmd_verify(args.expect, args.timeout)
    if args.cmd == "drain":
        return cmd_drain(args.timeout)
    return 1


if __name__ == "__main__":
    sys.exit(main())
