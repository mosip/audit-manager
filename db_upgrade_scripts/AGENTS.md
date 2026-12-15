# db_upgrade_scripts/

```
mosip_audit/
├── upgrade.sh            sql/${CURRENT}_to_${UPGRADE}_upgrade.sql
├── upgrade.properties
└── sql/                  same from_to for _rollback.sql · one-version hops only
```

latest: `1.3.2_to_1.4.0` (no-op) · `1.4.0_to_1.4.1` (partition `app_audit_log_p`)
no skip pair `1.3.2_to_1.4.1`
