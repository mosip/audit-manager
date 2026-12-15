import http from "k6/http";
import { check } from "k6";

const BASE = __ENV.BASE || "http://127.0.0.1:8081/v1/auditmanager";
const APPS = ["prereg", "ida", "regproc", "resident", "admin", "audit"];
const TYPES = ["SYSTEM", "USER", "AUTH"];

export const options = {
  vus: Number(__ENV.VUS || 20),
  iterations: Number(__ENV.COUNT || 10000),
  thresholds: {
    http_req_failed: ["rate<0.01"],
    http_req_duration: ["p(95)<2000"],
  },
};

function utcNow() {
  const d = new Date();
  return d.toISOString().replace("Z", "").split(".")[0] + "." + String(d.getUTCMilliseconds()).padStart(3, "0") + "Z";
}

export default function () {
  const i = __ITER;
  const ts = utcNow();
  const app = APPS[i % APPS.length];
  const type = TYPES[i % TYPES.length];
  const body = JSON.stringify({
    id: "mosip.kernel.auditmanager.addAudit",
    version: "1.0",
    requesttime: ts,
    request: {
      eventId: "PERF-" + i,
      eventName: "PerfLoad",
      eventType: type,
      actionTimeStamp: ts,
      hostName: "local",
      hostIp: "127.0.0.1",
      applicationId: app,
      applicationName: app,
      sessionUserId: "perf",
      createdBy: "local-dev-setup",
      description: "k6 http load",
    },
  });
  const res = http.post(BASE + "/audits", body, {
    headers: { "Content-Type": "application/json" },
    timeout: "30s",
  });
  check(res, {
    "http 200": (r) => r.status === 200,
    "status true": (r) => {
      try {
        return r.json("response.status") === true;
      } catch (e) {
        return false;
      }
    },
  });
}
