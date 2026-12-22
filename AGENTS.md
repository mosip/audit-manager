# audit-manager

Audit trail · JDK21 · Boot4.1.1 · Cloud2025.1.3

```
.
├── kernel/                 Java reactor — kernel/AGENTS.md
│   └── local-dev-setup/    Kafka Docker + host JVM — kernel/local-dev-setup/AGENTS.md
├── ui/                     Angular :4200
├── helm/                   service + UI charts
├── deploy/                 NS=kernel
├── db_scripts/             schema audit
├── db_upgrade_scripts/     one-version hops
├── .github/                CI
├── licenses/               3rd-party texts
└── api-docs/               swagger yml
```

`cd kernel && mvn clean install "-Dgpg.skip=true"`
`cd kernel/local-dev-setup` `run-local.bat|sh` `init|start|smoke|stop|test|all|docker` · `:8081` `/v1/auditmanager`

work: 1 folder → that `AGENTS.md` → Grep/Glob → short read → answer
no: subagents · walks · README LICENSE NOTICE THIRD-PARTY* target/ .local logs node_modules dist

freeze: `POST /v1/auditmanager/audits` · `jackson2.bom.version` 2.22.3 · `spring-boot-jackson2` · no `kernel-bom` · no `kernel-logger-logback` · JaCoCo ≥90% · `service-git.properties` · GC only in `kernel/local-dev-setup/run-local.*`
