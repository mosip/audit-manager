package io.mosip.kernel.auditmanager.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One event row returned by {@code GET /audits/search}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditViewDto {

	/** {@code log_id}. */
	private String logId;

	/** {@code log_dtimes} (insert time used for search). */
	private LocalDateTime logDtimes;

	/** {@code event_id}. */
	private String eventId;

	/** {@code event_name}. */
	private String eventName;

	/** {@code event_type}. */
	private String eventType;

	/** {@code app_id}. */
	private String applicationId;

	/** {@code app_name}. */
	private String applicationName;

	/** {@code module_id}. */
	private String moduleId;

	/** {@code module_name}. */
	private String moduleName;

	/** {@code session_user_id}. */
	private String sessionUserId;

	/** {@code session_user_name}. */
	private String sessionUserName;

	/** {@code host_name}. */
	private String hostName;

	/** {@code host_ip}. */
	private String hostIp;

	/** {@code ref_id}. */
	private String refId;

	/** {@code ref_id_type}. */
	private String refIdType;

	/** {@code log_desc}. */
	private String description;

	/** {@code cr_by}. */
	private String createdBy;
}
