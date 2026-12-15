package io.mosip.kernel.auditmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Named count used by stats charts (event type, application, or hour bucket).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditCountItem {

	/** Group key (type, app id, or {@code yyyy-MM-dd'T'HH:00}). */
	private String name;

	/** Number of events in that group. */
	private long count;
}
