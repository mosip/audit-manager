package io.mosip.kernel.auditmanager.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Paged search payload inside {@code GET /audits/search} {@code ResponseWrapper}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditSearchResponseDto {

	/** Total matching rows (not just this page). */
	private long total;

	/** Zero-based page index actually used. */
	private int page;

	/** Page size actually used (clamped 1–200). */
	private int size;

	/** Events on this page, newest {@code log_dtimes} first. */
	private List<AuditViewDto> events;
}
