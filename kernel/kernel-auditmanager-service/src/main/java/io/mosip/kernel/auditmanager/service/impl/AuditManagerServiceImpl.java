package io.mosip.kernel.auditmanager.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import io.mosip.kernel.auditmanager.dto.AuditResponseDto;
import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;
import io.mosip.kernel.auditmanager.service.AuditManagerService;
import io.mosip.kernel.core.auditmanager.spi.AuditHandler;

/**
 * Default {@link AuditManagerService}: copies handler success into
 * {@link AuditResponseDto}.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Service
public class AuditManagerServiceImpl implements AuditManagerService {

	/**
	 * JDBC {@code AuditHandlerImpl}, or {@code KafkaAuditHandler} when Kafka is on.
	 */
	@Autowired
	private AuditHandler<AuditRequestDto> auditHandler;

	/**
	 * {@inheritDoc}
	 *
	 * @param auditRequestDto POST /audits payload
	 * @return DTO whose {@code status} mirrors {@link AuditHandler#addAudit}
	 */
	@Override
	public AuditResponseDto addAudit(AuditRequestDto auditRequestDto) {
		AuditResponseDto auditResponseDto = new AuditResponseDto();
		auditResponseDto.setStatus(auditHandler.addAudit(auditRequestDto));
		return auditResponseDto;
	}

}
