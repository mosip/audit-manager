package io.mosip.kernel.auditmanager.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * JPA mapping of {@code audit.app_audit_log}. Columns are insert-only
 * ({@code updatable = false}).
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Entity
@Table(name = "app_audit_log", schema = "audit")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Audit extends BaseAudit {

	/** Event identifier ({@code event_id}, 1–64). */
	@NotNull
	@Size(min = 1, max = 64)
	@Column(name = "event_id", nullable = false, updatable = false, length = 64)
	private String eventId;

	/** Event display name ({@code event_name}, 1–128). */
	@NotNull
	@Size(min = 1, max = 128)
	@Column(name = "event_name", nullable = false, updatable = false, length = 128)
	private String eventName;

	/** Event category ({@code event_type}, 1–64), for example USER or SYSTEM. */
	@NotNull
	@Size(min = 1, max = 64)
	@Column(name = "event_type", nullable = false, updatable = false, length = 64)
	private String eventType;

	/** Caller-supplied action time ({@code action_dtimes}). */
	@NotNull
	@Column(name = "action_dtimes", nullable = false, updatable = false)
	private LocalDateTime actionTimeStamp;

	/** Host name of the caller ({@code host_name}, 1–128). */
	@NotNull
	@Size(min = 1, max = 128)
	@Column(name = "host_name", nullable = false, updatable = false, length = 128)
	private String hostName;

	/** Host IP of the caller ({@code host_ip}, 1–256). */
	@NotNull
	@Size(min = 1, max = 256)
	@Column(name = "host_ip", nullable = false, updatable = false, length = 256)
	private String hostIp;

	/** MOSIP application id ({@code app_id}, 1–64), for example prereg or ida. */
	@NotNull
	@Size(min = 1, max = 64)
	@Column(name = "app_id", nullable = false, updatable = false, length = 64)
	private String applicationId;

	/** MOSIP application name ({@code app_name}, 1–128). */
	@NotNull
	@Size(min = 1, max = 128)
	@Column(name = "app_name", nullable = false, updatable = false, length = 128)
	private String applicationName;

	/** Session user id ({@code session_user_id}, 1–256). */
	@NotNull
	@Size(min = 1, max = 256)
	@Column(name = "session_user_id", nullable = false, updatable = false, length = 256)
	private String sessionUserId;

	/** Optional session user name ({@code session_user_name}, max 128). */
	@Size(max = 128)
	@Column(name = "session_user_name", updatable = false, length = 128)
	private String sessionUserName;

	/** Optional referenced entity id ({@code ref_id}, max 64). */
	@Size(max = 64)
	@Column(name = "ref_id", nullable = true, updatable = false, length = 64)
	private String id;

	/** Optional referenced entity type ({@code ref_id_type}, max 64). */
	@Size(max = 64)
	@Column(name = "ref_id_type", nullable = true, updatable = false, length = 64)
	private String idType;

	/** Actor who created the event ({@code cr_by}, 1–256). */
	@NotNull
	@Size(min = 1, max = 256)
	@Column(name = "cr_by", nullable = false, updatable = false, length = 256)
	private String createdBy;

	/** Optional module name ({@code module_name}, max 128). */
	@Size(max = 128)
	@Column(name = "module_name", updatable = false, length = 128)
	private String moduleName;

	/** Optional module id ({@code module_id}, max 64). */
	@Size(max = 64)
	@Column(name = "module_id", updatable = false, length = 64)
	private String moduleId;

	/** Optional free-text description ({@code log_desc}, max 2048). */
	@Size(max = 2048)
	@Column(name = "log_desc", updatable = false, length = 2048)
	private String description;
}
