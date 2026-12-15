# kernel-auditmanager-api/

```
io.mosip.kernel.auditmanager
├── entity/        Audit · BaseAudit          app_audit_log · log_id · log_dtimes
├── repository/    AuditRepository            search/stats on log_dtimes
├── request/       AuditRequestDto            Jackson2 @JsonFormat UTC .SSS'Z'
├── builder/       AuditRequestBuilder
├── util/          AuditUtils                 KER-AUD-001/002
├── impl/          AuditHandlerImpl           validate → save
├── config/        AuditConfig                no Boot repackage
└── constant/      AuditErrorCodes
```

pom: `kernel-core` · data-jpa · validation · H2 runtime · no `kernel-bom`
git: `service-git.properties`
