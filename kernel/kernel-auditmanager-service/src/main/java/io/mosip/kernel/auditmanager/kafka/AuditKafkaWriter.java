package io.mosip.kernel.auditmanager.kafka;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.repository.AuditRepository;

/**
 * Batch consumer that inserts Kafka payloads into {@code audit.app_audit_log}.
 * Active only when {@code mosip.audit.kafka.enabled=true}. Duplicate
 * {@code log_id} rows are skipped so at-least-once delivery is safe.
 * Chunk size is {@code mosip.audit.kafka.batch-size} (config-server / local).
 */
@Component
@ConditionalOnProperty(name = "mosip.audit.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class AuditKafkaWriter {

	/** Target table via JPA. */
	private final AuditRepository auditRepository;

	/** Jackson 2 mapper used to deserialize JSON payloads to {@link Audit}. */
	private final ObjectMapper objectMapper;

	/** Max rows per {@code saveAll}, from {@code mosip.audit.kafka.batch-size}. */
	private final int batchSize;

	/**
	 * @param auditRepository JPA repository
	 * @param objectMapper    Jackson 2 mapper (not Jackson 3)
	 * @param batchSize       {@code mosip.audit.kafka.batch-size} (minimum 1)
	 */
	public AuditKafkaWriter(AuditRepository auditRepository, ObjectMapper objectMapper,
			@Value("${mosip.audit.kafka.batch-size:50}") int batchSize) {
		this.auditRepository = auditRepository;
		this.objectMapper = objectMapper;
		this.batchSize = batchSize < 1 ? 50 : batchSize;
	}

	/**
	 * Deserializes the poll, inserts in {@link #batchSize} chunks, then
	 * acknowledges. On a unique-key clash, retries one row at a time and ignores
	 * further duplicates.
	 *
	 * @param payloads JSON strings produced by {@link AuditKafkaProducer}
	 * @param ack      manual Kafka ack
	 * @throws Exception JSON parse errors fail the batch (no ack)
	 */
	@KafkaListener(topics = "${mosip.audit.kafka.topic:mosip.audit.app-audit-log}", groupId = "${mosip.audit.kafka.group-id:audit-writer}", containerFactory = "kafkaListenerContainerFactory")
	public void consume(List<String> payloads, Acknowledgment ack) throws Exception {
		List<Audit> batch = new ArrayList<>();
		for (String payload : payloads) {
			batch.add(objectMapper.readValue(payload, Audit.class));
		}
		saveInChunks(batch);
		ack.acknowledge();
	}

	/**
	 * {@code saveAll} in slices of {@link #batchSize}. Duplicate {@code log_id}
	 * falls back to per-row save.
	 *
	 * @param batch deserialized events from one Kafka poll
	 */
	private void saveInChunks(List<Audit> batch) {
		for (int i = 0; i < batch.size(); i += batchSize) {
			List<Audit> chunk = new ArrayList<>(batch.subList(i, Math.min(i + batchSize, batch.size())));
			try {
				auditRepository.saveAll(chunk);
			} catch (DataIntegrityViolationException duplicate) {
				for (Audit audit : chunk) {
					try {
						auditRepository.save(audit);
					} catch (DataIntegrityViolationException skip) {
						// duplicate log_id — skip
					}
				}
			}
		}
	}
}
