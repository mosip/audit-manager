# ui/

```
.
├── src/app/              app.component.ts|html|css   KPI · hourly · app · type · module · event name · table q · size
├── src/assets/           config.json · logos
├── proxy.conf.json       /v1/auditmanager → :8081
├── default.conf          nginx /audit-manager-ui · :8080
├── Dockerfile
└── run-local.bat|sh      init|start|stop
```

CI: kattu `NODE_VERSION: '20'` · `ng-build.cjs` drops `--prod`
local: http://127.0.0.1:4200 · backend `:8081` must be up
cluster: `helm/auditmanager-ui` · prefix `/audit-manager-ui`
colors: teal `#0b6a82` · pink `#ff4081` / `#fd518c`
