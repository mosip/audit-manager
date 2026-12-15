package io.mosip.kernel.auditmanager.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;

/**
 * Kafka producer/consumer beans used when {@code mosip.audit.kafka.enabled=true}.
 * Producer {@code acks=all}; consumer is a batch listener with manual ack.
 * When the flag is {@code false} or missing, this class is not loaded and
 * {@code AuditHandlerImpl} writes JDBC like the pre-Kafka service.
 */
@Configuration
@EnableKafka
@ConditionalOnProperty(name = "mosip.audit.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class AuditKafkaConfig {

	/** Bootstrap servers, default {@code localhost:9092}. */
	@Value("${spring.kafka.bootstrap-servers:localhost:9092}")
	private String bootstrapServers;

	/** Consumer group for the audit writer, default {@code audit-writer}. */
	@Value("${mosip.audit.kafka.group-id:audit-writer}")
	private String groupId;

	/**
	 * Max records per Kafka poll and per {@code saveAll} chunk
	 * ({@code mosip.audit.kafka.batch-size}).
	 */
	@Value("${mosip.audit.kafka.batch-size:50}")
	private int batchSize;

	/**
	 * Producer factory with String serializers and {@code acks=all}.
	 *
	 * @return factory used by {@link #kafkaTemplate()}
	 */
	@Bean
	public ProducerFactory<String, String> auditProducerFactory() {
		Map<String, Object> props = new HashMap<>();
		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		props.put(ProducerConfig.ACKS_CONFIG, "all");
		return new DefaultKafkaProducerFactory<>(props);
	}

	/**
	 * Template used by {@link io.mosip.kernel.auditmanager.kafka.AuditKafkaProducer}.
	 *
	 * @return Kafka template
	 */
	@Bean
	public KafkaTemplate<String, String> kafkaTemplate() {
		return new KafkaTemplate<>(auditProducerFactory());
	}

	/**
	 * Consumer factory with auto-commit off (manual ack in the writer).
	 *
	 * @return factory used by the listener container
	 */
	@Bean
	public ConsumerFactory<String, String> auditConsumerFactory() {
		Map<String, Object> props = new HashMap<>();
		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
		props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
		props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
		props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
		props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, Math.max(1, batchSize));
		return new DefaultKafkaConsumerFactory<>(props);
	}

	/**
	 * Batch listener container with manual acknowledgements.
	 *
	 * @return factory named {@code kafkaListenerContainerFactory}
	 */
	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
		ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
		factory.setConsumerFactory(auditConsumerFactory());
		factory.setBatchListener(true);
		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
		return factory;
	}
}
