package io.mosip.kernel.auditmanager.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.mosip.kernel.auditmanager.entity.Audit;

/**
 * Serializes {@link Audit} with Jackson 2 and sends it to
 * {@code mosip.audit.kafka.topic} with {@code acks=all}. Enabled only when
 * {@code mosip.audit.kafka.enabled=true}.
 */
@Component
@ConditionalOnProperty(name = "mosip.audit.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class AuditKafkaProducer {

	/** Spring Kafka template (String key and value). */
	private final KafkaTemplate<String, String> kafkaTemplate;

	/** Jackson 2 mapper (not tools.jackson). */
	private final ObjectMapper objectMapper;

	/** Topic name, default {@code mosip.audit.app-audit-log}. */
	private final String topic;

	/**
	 * @param kafkaTemplate Kafka producer
	 * @param objectMapper  Jackson 2
	 * @param topic         destination topic
	 */
	public AuditKafkaProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
			@Value("${mosip.audit.kafka.topic:mosip.audit.app-audit-log}") String topic) {
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.topic = topic;
	}

	/**
	 * Sends {@code audit} keyed by {@code log_id}. Blocks until the broker ack.
	 *
	 * @param audit entity to publish
	 * @return {@code false} on JSON, interrupt, or broker failure
	 */
	public boolean publish(Audit audit) {
		try {
			kafkaTemplate.send(topic, audit.getUuid(), objectMapper.writeValueAsString(audit)).get();
			return true;
		} catch (JsonProcessingException | InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		} catch (Exception e) {
			return false;
		}
	}
}
