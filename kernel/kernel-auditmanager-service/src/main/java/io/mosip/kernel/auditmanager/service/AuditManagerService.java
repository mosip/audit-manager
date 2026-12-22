package io.mosip.kernel.auditmanager.service;

import io.mosip.kernel.auditmanager.dto.AuditResponseDto;
import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;

/**
 * Write-side service for persisting a new {@link Audit} event.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
public interface AuditManagerService {

	/**
	 * Delegates to {@code AuditHandler#addAudit} (JDBC or Kafka).
	 *
	 * @param auditRequestDto validated POST /audits payload
	 * @return status DTO ({@code true} when the handler accepted the event)
	 */
	AuditResponseDto addAudit(AuditRequestDto auditRequestDto);

}
