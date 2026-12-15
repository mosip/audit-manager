package io.mosip.kernel.auditmanager.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * POST {@code /audits} request body (inside MOSIP {@code RequestWrapper}).
 * Timestamp JSON uses Jackson 2 {@link JsonFormat} UTC
 * {@code yyyy-MM-dd'T'HH:mm:ss.SSS'Z'}.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditRequestDto {

	/** Event identifier, 1–64 characters. */
	@NotNull
	@Size(min = 1, max = 64)
	private String eventId;

	/** Event display name, 1–128 characters. */
	@NotNull
	@Size(min = 1, max = 128)
	private String eventName;

	/** Event category, 1–64 characters. */
	@NotNull
	@Size(min = 1, max = 64)
	private String eventType;

	/**
	 * Action time in UTC. JSON pattern {@code yyyy-MM-dd'T'HH:mm:ss.SSS'Z'}
	 * (KER-AUD-002 if the parser cannot read it).
	 */
	@NotNull
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
	private LocalDateTime actionTimeStamp;

	/** Caller host name, 1–128 characters. */
	@NotNull
	@Size(min = 1, max = 128)
	private String hostName;

	/** Caller host IP, 1–256 characters. */
	@NotNull
	@Size(min = 1, max = 256)
	private String hostIp;

	/** MOSIP application id, 1–64 characters. */
	@NotNull
	@Size(min = 1, max = 64)
	private String applicationId;

	/** MOSIP application name, 1–128 characters. */
	@NotNull
	@Size(min = 1, max = 128)
	private String applicationName;

	/** Session user id, 1–256 characters. */
	@NotNull
	@Size(min = 1, max = 256)
	private String sessionUserId;

	/** Optional session user name, max 128 characters. */
	@Size(min = 1, max = 128)
	private String sessionUserName;

	/** Optional referenced entity id, max 64 characters. */
	@Size(max = 64)
	private String id;

	/** Optional referenced entity type, max 64 characters. */
	@Size(max = 64)
	private String idType;

	/** Actor who created the event, 1–256 characters. */
	@NotNull
	@Size(min = 1, max = 256)
	private String createdBy;

	/** Optional module name, max 128 characters. */
	@Size(max = 128)
	private String moduleName;

	/** Optional module id, max 64 characters. */
	@Size(max = 64)
	private String moduleId;

	/** Optional free-text description, max 2048 characters. */
	@Size(max = 2048)
	private String description;

}
