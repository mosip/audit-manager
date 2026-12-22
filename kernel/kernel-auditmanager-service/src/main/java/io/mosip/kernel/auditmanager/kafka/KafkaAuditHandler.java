package io.mosip.kernel.auditmanager.kafka;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.impl.AuditHandlerImpl;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;
import io.mosip.kernel.auditmanager.util.AuditUtils;
import io.mosip.kernel.core.auditmanager.spi.AuditHandler;

/**
 * {@link AuditHandler} that validates, maps the DTO, and publishes JSON to
 * Kafka instead of inserting synchronously. {@code @Primary} so
 * {@link io.mosip.kernel.auditmanager.service.impl.AuditManagerServiceImpl}
 * keeps calling {@code addAudit} unchanged. When
 * {@code mosip.audit.kafka.enabled=false} (default), this bean is not created
 * and {@link AuditHandlerImpl} writes JDBC as before.
 */
@Service
@Primary
@ConditionalOnProperty(name = "mosip.audit.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaAuditHandler implements AuditHandler<AuditRequestDto> {

	/** JDBC handler used only to copy DTO fields onto {@link Audit}. */
	private final AuditHandlerImpl jdbcHandler;

	/** Kafka publisher ({@code acks=all}). */
	private final AuditKafkaProducer producer;

	/**
	 * @param jdbcHandler DTO → entity mapper
	 * @param producer    Kafka send
	 */
	public KafkaAuditHandler(AuditHandlerImpl jdbcHandler, AuditKafkaProducer producer) {
		this.jdbcHandler = jdbcHandler;
		this.producer = producer;
	}

	/**
	 * Validates, maps, and publishes. Does not wait for the DB writer.
	 *
	 * @param auditRequest POST /audits payload
	 * @return {@code true} when Kafka accepted the record
	 */
	@Override
	public boolean addAudit(AuditRequestDto auditRequest) {
		AuditUtils.validateAuditRequestDto(auditRequest);
		Audit event = jdbcHandler.getAuditEntity(auditRequest);
		return producer.publish(event);
	}
}
