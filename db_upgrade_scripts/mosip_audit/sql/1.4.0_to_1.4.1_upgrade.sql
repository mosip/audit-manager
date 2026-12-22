-- Partitioned audit table (RANGE on log_dtimes). Keep old table until cutover.
-- POST /v1/auditmanager/audits is unchanged; writer inserts into the partitioned table.

CREATE TABLE IF NOT EXISTS audit.app_audit_log_p (
	log_id character varying(64) NOT NULL,
	log_dtimes timestamp NOT NULL,
	log_desc character varying(2048),
	event_id character varying(64) NOT NULL,
	event_type character varying(64) NOT NULL,
	event_name character varying(128) NOT NULL,
	action_dtimes timestamp NOT NULL,
	host_name character varying(128) NOT NULL,
	host_ip character varying(256) NOT NULL,
	session_user_id character varying(256) NOT NULL,
	session_user_name character varying(128),
	app_id character varying(64) NOT NULL,
	app_name character varying(128) NOT NULL,
	module_id character varying(64),
	module_name character varying(128),
	ref_id character varying(64),
	ref_id_type character varying(64),
	cr_by character varying(256) NOT NULL,
	CONSTRAINT pk_audlog_p PRIMARY KEY (log_dtimes, log_id)
) PARTITION BY RANGE (log_dtimes);

CREATE TABLE IF NOT EXISTS audit.app_audit_log_p_default PARTITION OF audit.app_audit_log_p DEFAULT;

CREATE TABLE IF NOT EXISTS audit.app_audit_log_p_2026_12 PARTITION OF audit.app_audit_log_p
	FOR VALUES FROM ('2026-12-01') TO ('2027-01-01');
