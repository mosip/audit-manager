import http from "k6/http";
import { check } from "k6";

const BASE = __ENV.BASE || "http://127.0.0.1:8081/v1/auditmanager";

export const options = {
  vus: Number(__ENV.VUS || 10),
  duration: __ENV.DURATION || "60s",
  thresholds: {
    http_req_failed: ["rate<0.02"],
    http_req_duration: ["p(95)<3000"],
  },
};

function localStamp(d) {
  const p = (n) => String(n).padStart(2, "0");
  return (
    d.getFullYear() +
    "-" +
    p(d.getMonth() + 1) +
    "-" +
    p(d.getDate()) +
    "T" +
    p(d.getHours()) +
    ":" +
    p(d.getMinutes()) +
    ":" +
    p(d.getSeconds())
  );
}

export default function () {
  const now = new Date();
  const from = localStamp(new Date(now.getTime() - 24 * 3600 * 1000));
  const to = localStamp(new Date(now.getTime() + 60 * 1000));
  const search = http.get(BASE + "/audits/search?from=" + from + "&to=" + to + "&page=0&size=50", {
    timeout: "30s",
  });
  check(search, { "search 200": (r) => r.status === 200 });
  const stats = http.get(BASE + "/audits/stats?from=" + from + "&to=" + to, { timeout: "30s" });
  check(stats, { "stats 200": (r) => r.status === 200 });
}
