package io.mosip.kernel.auditmanager.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.repository.AuditRepository;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;
import io.mosip.kernel.auditmanager.util.AuditUtils;
import io.mosip.kernel.core.auditmanager.spi.AuditHandler;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link AuditHandler}: validates the request, maps it to {@link Audit},
 * and inserts a row into {@code audit.app_audit_log}.
 *
 * <p>
 * When {@code mosip.audit.kafka.enabled=true}, {@code KafkaAuditHandler} is
 * {@code @Primary} and this class is used only to map DTO → entity.
 * </p>
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Service
public class AuditHandlerImpl implements AuditHandler<AuditRequestDto> {

	/**
	 * JPA repository for {@code audit.app_audit_log}.
	 */
	@Autowired
	private AuditRepository auditRepository;

	/**
	 * Validates {@code auditRequest}, maps it to {@link Audit}, and saves it.
	 *
	 * @param auditRequest caller payload (must not be null; fields checked by
	 *                     {@link AuditUtils#validateAuditRequestDto})
	 * @return {@code true} when the row was saved; {@code false} on
	 *         {@link DataAccessException}
	 */
	@Override
	@Transactional
	public boolean addAudit(AuditRequestDto auditRequest) {
		try {
			AuditUtils.validateAuditRequestDto(auditRequest);
			Audit event = getAuditEntity(auditRequest);
			auditRepository.save(event);
			return true;
		} catch (DataAccessException ex) {
			return false;
		}
	}

	/**
	 * Copies DTO fields onto a new {@link Audit}. {@code log_id} and
	 * {@code log_dtimes} are assigned in {@link io.mosip.kernel.auditmanager.entity.BaseAudit}.
	 *
	 * @param auditRequestDto validated request
	 * @return entity ready for insert
	 */
	public Audit getAuditEntity(AuditRequestDto auditRequestDto) {
		Audit audit = new Audit();
		audit.setEventId(auditRequestDto.getEventId());
		audit.setEventName(auditRequestDto.getEventName());
		audit.setEventType(auditRequestDto.getEventType());
		audit.setActionTimeStamp(auditRequestDto.getActionTimeStamp());
		audit.setHostName(auditRequestDto.getHostName());
		audit.setHostIp(auditRequestDto.getHostIp());
		audit.setApplicationId(auditRequestDto.getApplicationId());
		audit.setApplicationName(auditRequestDto.getApplicationName());
		audit.setSessionUserId(auditRequestDto.getSessionUserId());
		audit.setSessionUserName(auditRequestDto.getSessionUserName());
		audit.setId(auditRequestDto.getId());
		audit.setIdType(auditRequestDto.getIdType());
		audit.setCreatedBy(auditRequestDto.getCreatedBy());
		audit.setModuleName(auditRequestDto.getModuleName());
		audit.setModuleId(auditRequestDto.getModuleId());
		audit.setDescription(auditRequestDto.getDescription());
		return audit;
	}

}
