package io.mosip.kernel.auditmanager.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Chart payload inside {@code GET /audits/stats} {@code ResponseWrapper}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditStatsDto {

	/** Number of events in the window. */
	private long total;

	/** Counts grouped by {@code event_type}. */
	private List<AuditCountItem> byEventType;

	/** Counts grouped by {@code app_id}. */
	private List<AuditCountItem> byApplication;

	/** Counts grouped by hour of {@code log_dtimes}. */
	private List<AuditCountItem> byHour;

	/** Counts grouped by module name / id. */
	private List<AuditCountItem> byModule;

	/** Counts grouped by {@code event_name}. */
	private List<AuditCountItem> byEventName;
}
