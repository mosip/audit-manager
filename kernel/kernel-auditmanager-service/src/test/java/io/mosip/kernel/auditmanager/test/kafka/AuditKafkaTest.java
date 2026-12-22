package io.mosip.kernel.auditmanager.test.kafka;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.impl.AuditHandlerImpl;
import io.mosip.kernel.auditmanager.kafka.AuditKafkaProducer;
import io.mosip.kernel.auditmanager.kafka.AuditKafkaWriter;
import io.mosip.kernel.auditmanager.kafka.KafkaAuditHandler;
import io.mosip.kernel.auditmanager.repository.AuditRepository;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;

@RunWith(MockitoJUnitRunner.class)
public class AuditKafkaTest {

	@Mock
	private KafkaTemplate<String, String> kafkaTemplate;

	@Mock
	private AuditRepository auditRepository;

	@Mock
	private Acknowledgment acknowledgment;

	@Mock
	private AuditHandlerImpl jdbcHandler;

	@Test
	public void producerPublishes() {
		when(kafkaTemplate.send(anyString(), anyString(), anyString()))
				.thenReturn(CompletableFuture.completedFuture(null));
		AuditKafkaProducer producer = new AuditKafkaProducer(kafkaTemplate, mapper(), "mosip.audit.app-audit-log");
		Audit audit = new Audit();
		audit.setUuid("u1");
		assertTrue(producer.publish(audit));
	}

	@Test
	public void producerReturnsFalseOnSendFailure() {
		CompletableFuture<Object> failed = new CompletableFuture<>();
		failed.completeExceptionally(new RuntimeException("broker down"));
		@SuppressWarnings("unchecked")
		CompletableFuture raw = failed;
		when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(raw);
		AuditKafkaProducer producer = new AuditKafkaProducer(kafkaTemplate, mapper(), "t");
		Audit audit = new Audit();
		audit.setUuid("u1");
		assertFalse(producer.publish(audit));
	}

	@Test
	public void producerInterrupted() {
		CompletableFuture<Object> never = new CompletableFuture<>() {
			@Override
			public Object get() throws InterruptedException {
				throw new InterruptedException();
			}
		};
		@SuppressWarnings("unchecked")
		CompletableFuture raw = never;
		when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(raw);
		AuditKafkaProducer producer = new AuditKafkaProducer(kafkaTemplate, mapper(), "t");
		Audit audit = new Audit();
		audit.setUuid("u1");
		assertFalse(producer.publish(audit));
	}

	@Test
	public void producerReturnsFalseOnJsonFailure() throws Exception {
		ObjectMapper failing = org.mockito.Mockito.mock(ObjectMapper.class);
		when(failing.writeValueAsString(any())).thenThrow(new JsonProcessingException("bad json") {
		});
		AuditKafkaProducer producer = new AuditKafkaProducer(kafkaTemplate, failing, "t");
		Audit audit = new Audit();
		audit.setUuid("u1");
		assertFalse(producer.publish(audit));
	}

	@Test
	public void handlerPublishesEntity() {
		when(kafkaTemplate.send(anyString(), anyString(), anyString()))
				.thenReturn(CompletableFuture.completedFuture(null));
		Audit event = new Audit();
		event.setUuid("u1");
		when(jdbcHandler.getAuditEntity(any(AuditRequestDto.class))).thenReturn(event);
		KafkaAuditHandler handler = new KafkaAuditHandler(jdbcHandler,
				new AuditKafkaProducer(kafkaTemplate, mapper(), "t"));
		AuditRequestDto dto = new AuditRequestDto();
		dto.setActionTimeStamp(java.time.LocalDateTime.now());
		dto.setApplicationId("app");
		dto.setApplicationName("app");
		dto.setCreatedBy("me");
		dto.setEventId("e");
		dto.setEventName("n");
		dto.setEventType("USER");
		dto.setHostIp("127.0.0.1");
		dto.setHostName("h");
		dto.setSessionUserId("s");
		assertTrue(handler.addAudit(dto));
	}

	@Test
	public void writerSavesBatch() throws Exception {
		ObjectMapper mapper = mapper();
		AuditKafkaWriter writer = new AuditKafkaWriter(auditRepository, mapper, 50);
		Audit audit = new Audit();
		audit.setUuid("u1");
		writer.consume(List.of(mapper.writeValueAsString(audit)), acknowledgment);
		verify(auditRepository).saveAll(anyList());
		verify(acknowledgment).acknowledge();
	}

	@Test
	public void writerChunksByConfiguredBatchSize() throws Exception {
		ObjectMapper mapper = mapper();
		AuditKafkaWriter writer = new AuditKafkaWriter(auditRepository, mapper, 2);
		List<String> payloads = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			Audit audit = new Audit();
			audit.setUuid("u" + i);
			payloads.add(mapper.writeValueAsString(audit));
		}
		writer.consume(payloads, acknowledgment);
		verify(auditRepository, times(3)).saveAll(anyList());
		verify(acknowledgment).acknowledge();
	}

	@Test
	public void writerRejectsNonPositiveBatchSizeAsDefault() throws Exception {
		ObjectMapper mapper = mapper();
		AuditKafkaWriter writer = new AuditKafkaWriter(auditRepository, mapper, 0);
		Audit audit = new Audit();
		audit.setUuid("u1");
		writer.consume(List.of(mapper.writeValueAsString(audit)), acknowledgment);
		verify(auditRepository).saveAll(anyList());
	}

	@Test
	public void writerSkipsDuplicates() throws Exception {
		ObjectMapper mapper = mapper();
		AuditKafkaWriter writer = new AuditKafkaWriter(auditRepository, mapper, 50);
		Audit audit = new Audit();
		audit.setUuid("u1");
		doThrow(new DataIntegrityViolationException("dup")).when(auditRepository).saveAll(anyList());
		doThrow(new DataIntegrityViolationException("dup")).when(auditRepository).save(any(Audit.class));
		writer.consume(List.of(mapper.writeValueAsString(audit)), acknowledgment);
		verify(acknowledgment).acknowledge();
	}

	@Test
	public void writerSavesSinglesAfterBatchConflict() throws Exception {
		ObjectMapper mapper = mapper();
		AuditKafkaWriter writer = new AuditKafkaWriter(auditRepository, mapper, 50);
		Audit audit = new Audit();
		audit.setUuid("u1");
		doThrow(new DataIntegrityViolationException("dup")).when(auditRepository).saveAll(anyList());
		writer.consume(List.of(mapper.writeValueAsString(audit)), acknowledgment);
		verify(auditRepository).save(any(Audit.class));
		verify(acknowledgment).acknowledge();
	}

	private static ObjectMapper mapper() {
		ObjectMapper mapper = new ObjectMapper();
		mapper.registerModule(new JavaTimeModule());
		return mapper;
	}
}
