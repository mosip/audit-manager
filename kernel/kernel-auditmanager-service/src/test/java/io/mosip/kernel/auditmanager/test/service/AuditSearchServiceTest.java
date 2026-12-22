package io.mosip.kernel.auditmanager.test.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import io.mosip.kernel.auditmanager.dto.AuditSearchResponseDto;
import io.mosip.kernel.auditmanager.dto.AuditStatsDto;
import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.repository.AuditRepository;
import io.mosip.kernel.auditmanager.service.AuditSearchService;

@RunWith(MockitoJUnitRunner.class)
public class AuditSearchServiceTest {

	@Mock
	private AuditRepository auditRepository;

	@InjectMocks
	private AuditSearchService searchService;

	private LocalDateTime from;
	private LocalDateTime to;
	private Audit audit;

	@Before
	public void setup() {
		from = LocalDateTime.of(2026, 12, 1, 0, 0);
		to = LocalDateTime.of(2026, 12, 2, 0, 0);
		audit = new Audit();
		audit.setUuid("id-1");
		audit.setCreatedAt(from.plusHours(1));
		audit.setEventId("E1");
		audit.setEventName("Login");
		audit.setEventType("USER");
		audit.setApplicationId("prereg");
		audit.setApplicationName("Pre-Registration");
		audit.setActionTimeStamp(from.plusHours(1));
		audit.setHostName("host");
		audit.setHostIp("127.0.0.1");
		audit.setSessionUserId("user-1");
		audit.setId("REGISTRATION_ID");
		audit.setIdType("REGISTRATION_ID");
		audit.setCreatedBy("SYSTEM");
	}

	@Test
	public void searchWithoutFilters() {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		AuditSearchResponseDto result = searchService.search(from, to, null, null, null, -1, 0);
		assertEquals(1, result.getTotal());
		assertEquals(0, result.getPage());
		assertEquals(50, result.getSize());
		assertEquals("id-1", result.getEvents().get(0).getLogId());
		assertEquals("REGISTRATION_ID", result.getEvents().get(0).getRefId());
		assertEquals("127.0.0.1", result.getEvents().get(0).getHostIp());
	}

	@Test
	public void searchByEventType() {
		when(auditRepository.searchPage(eq(from), eq(to), eq("user"), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		assertEquals(1, searchService.search(from, to, " USER ", null, null, 0, 10).getEvents().size());
	}

	@Test
	public void searchByApplicationId() {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), eq("prereg"), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		AuditSearchResponseDto result = searchService.search(from, to, "  ", "prereg", null, 0, 500);
		assertEquals(1, result.getEvents().size());
		assertEquals(200, result.getSize());
	}

	@Test
	public void searchByQuery() {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), eq("%login%"), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		assertEquals(1, searchService.search(from, to, null, null, " Login ", 0, 10).getEvents().size());
	}

	@Test
	public void searchEscapesLikeWildcards() {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), eq("%!%kafka!_%"), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		assertEquals(1, searchService.search(from, to, null, null, "%kafka_", 0, 10).getEvents().size());
	}

	@Test
	public void searchKeepsUnicodeLetters() {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), eq("%مرحبا%"), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		assertEquals(1, searchService.search(from, to, null, null, "مرحبا", 0, 10).getEvents().size());
	}

	@Test
	public void statsAggregatesHoursAndNullNames() {
		List<Object[]> byType = new java.util.ArrayList<>();
		byType.add(new Object[] { null, 2L });
		List<Object[]> byApp = new java.util.ArrayList<>();
		byApp.add(new Object[] { "prereg", 2 });
		when(auditRepository.countByEventType(from, to)).thenReturn(byType);
		when(auditRepository.countByApplicationId(from, to)).thenReturn(byApp);
		List<Object[]> byModule = new java.util.ArrayList<>();
		byModule.add(new Object[] { "auth", 2L });
		List<Object[]> byName = new java.util.ArrayList<>();
		byName.add(new Object[] { "Login", 2L });
		when(auditRepository.countByModule(from, to)).thenReturn(byModule);
		when(auditRepository.countByEventName(from, to)).thenReturn(byName);
		when(auditRepository.findCreatedAtBetween(from, to))
				.thenReturn(List.of(from.plusHours(1), from.plusHours(1).plusMinutes(10)));
		AuditStatsDto stats = searchService.stats(from, to);
		assertEquals(2, stats.getTotal());
		assertEquals("unknown", stats.getByEventType().get(0).getName());
		assertEquals("prereg", stats.getByApplication().get(0).getName());
		assertEquals("auth", stats.getByModule().get(0).getName());
		assertEquals("Login", stats.getByEventName().get(0).getName());
		assertEquals(1, stats.getByHour().size());
		assertEquals(2L, stats.getByHour().get(0).getCount());
	}

	@Test(expected = ResponseStatusException.class)
	public void missingFromRejected() {
		searchService.search(null, to, null, null, null, 0, 10);
	}

	@Test(expected = ResponseStatusException.class)
	public void missingToRejected() {
		searchService.search(from, null, null, null, null, 0, 10);
	}

	@Test(expected = ResponseStatusException.class)
	public void invertedRangeRejected() {
		searchService.stats(to, from);
	}

	@Test(expected = ResponseStatusException.class)
	public void windowOver31DaysRejected() {
		searchService.search(from, from.plusDays(32), null, null, null, 0, 10);
	}

	@Test
	public void exportCsvContainsLogId() throws Exception {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		searchService.export(out, "csv", from, to, null, null, null);
		String body = out.toString(StandardCharsets.UTF_8);
		assertTrue(body.contains("log_id"));
		assertTrue(body.contains("id-1"));
	}

	@Test
	public void exportJsonContainsLogId() throws Exception {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		searchService.export(out, "json", from, to, null, null, null);
		String body = out.toString(StandardCharsets.UTF_8);
		assertTrue(body.startsWith("["));
		assertTrue(body.contains("id-1"));
	}

	@Test
	public void exportTxtContainsLogId() throws Exception {
		when(auditRepository.searchPage(eq(from), eq(to), isNull(), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(audit)));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		searchService.export(out, "text", from, to, null, null, null);
		assertTrue(out.toString(StandardCharsets.UTF_8).contains("id-1"));
	}

	@Test(expected = ResponseStatusException.class)
	public void exportPdfRejected() throws Exception {
		searchService.export(new ByteArrayOutputStream(), "pdf", from, to, null, null, null);
	}

	@Test
	public void getByLogId() {
		when(auditRepository.findById("id-1")).thenReturn(Optional.of(audit));
		assertEquals("id-1", searchService.get("id-1").getLogId());
	}

	@Test(expected = ResponseStatusException.class)
	public void getMissingRejected() {
		when(auditRepository.findById("missing")).thenReturn(Optional.empty());
		searchService.get("missing");
	}

	@Test(expected = ResponseStatusException.class)
	public void getBlankRejected() {
		searchService.get("  ");
	}

	@Test
	public void valid31DayWindowAllowed() {
		LocalDateTime end = from.plusDays(31);
		when(auditRepository.searchPage(eq(from), eq(end), isNull(), isNull(), isNull(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of()));
		assertTrue(searchService.search(from, end, null, null, null, 0, 10).getEvents().isEmpty());
	}
}
