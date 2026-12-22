package io.mosip.kernel.auditmanager.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Shared primary key and insert timestamp for {@link Audit}.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Data
@AllArgsConstructor
@MappedSuperclass
public class BaseAudit {

	/**
	 * Immutable UUID stored as {@code log_id} (primary key on {@code app_audit_log}).
	 */
	@Id
	@Column(name = "log_id", nullable = false, updatable = false)
	private String uuid;

	/**
	 * Server insert time stored as {@code log_dtimes}. Search/stats use this column,
	 * not {@code action_dtimes}.
	 */
	@Column(name = "log_dtimes", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/**
	 * Assigns a random UUID and {@link LocalDateTime#now()} at construction.
	 */
	public BaseAudit() {
		uuid = UUID.randomUUID().toString();
		createdAt = LocalDateTime.now();
	}

}
