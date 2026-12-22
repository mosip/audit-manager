package io.mosip.kernel.auditmanager.test.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import io.mosip.auditmanager.test.AuditManagerTestBootApplication;
import io.mosip.kernel.auditmanager.dto.AuditSearchResponseDto;
import io.mosip.kernel.auditmanager.dto.AuditStatsDto;
import io.mosip.kernel.auditmanager.dto.AuditViewDto;
import io.mosip.kernel.auditmanager.repository.AuditRepository;
import io.mosip.kernel.auditmanager.service.AuditSearchService;
import io.mosip.kernel.auditmanager.service.impl.AuditManagerServiceImpl;

@SpringBootTest(classes = { AuditManagerTestBootApplication.class })
@RunWith(SpringRunner.class)
@AutoConfigureMockMvc
public class AuditSearchControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuditSearchService searchService;

	@MockitoBean
	private AuditManagerServiceImpl service;

	@MockitoBean
	private AuditRepository auditRepository;

	@WithUserDetails("reg-processor")
	@Test
	public void searchAudits() throws Exception {
		when(searchService.search(any(LocalDateTime.class), any(LocalDateTime.class), isNull(), isNull(), isNull(),
				anyInt(), anyInt())).thenReturn(new AuditSearchResponseDto(0, 0, 50, List.of()));
		mockMvc.perform(get("/audits/search").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.response.total").value(0));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void statsAudits() throws Exception {
		when(searchService.stats(any(LocalDateTime.class), any(LocalDateTime.class)))
				.thenReturn(new AuditStatsDto(0, List.of(), List.of(), List.of(), List.of(), List.of()));
		mockMvc.perform(get("/audits/stats").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.response.total").value(0));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void searchWithFilters() throws Exception {
		when(searchService.search(any(LocalDateTime.class), any(LocalDateTime.class), anyString(), anyString(),
				isNull(), anyInt(), anyInt())).thenReturn(new AuditSearchResponseDto(1, 0, 10, List.of()));
		mockMvc.perform(get("/audits/search").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00")
				.param("eventType", "USER").param("applicationId", "prereg").param("page", "0").param("size", "10"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.response.total").value(1));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void searchWithQueryAndSize() throws Exception {
		when(searchService.search(any(LocalDateTime.class), any(LocalDateTime.class), isNull(), isNull(), anyString(),
				anyInt(), anyInt())).thenReturn(new AuditSearchResponseDto(3, 0, 25, List.of()));
		mockMvc.perform(get("/audits/search").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00")
				.param("q", "kafka").param("size", "25"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.response.total").value(3));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void getByLogId() throws Exception {
		AuditViewDto dto = new AuditViewDto();
		dto.setLogId("id-1");
		when(searchService.get("id-1")).thenReturn(dto);
		mockMvc.perform(get("/audits/id-1")).andExpect(status().isOk())
				.andExpect(jsonPath("$.response.logId").value("id-1"));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void exportCsv() throws Exception {
		doAnswer(invocation -> {
			OutputStream out = invocation.getArgument(0);
			out.write("log_id\nid-1\n".getBytes(StandardCharsets.UTF_8));
			return null;
		}).when(searchService).export(any(OutputStream.class), anyString(), any(LocalDateTime.class),
				any(LocalDateTime.class), isNull(), isNull(), isNull());
		mockMvc.perform(get("/audits/export").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00"))
				.andExpect(status().isOk()).andExpect(header().string("Content-Disposition",
						org.hamcrest.Matchers.containsString("audits-2026-12-01-2026-12-02.csv")));
	}

	@WithUserDetails("reg-processor")
	@Test
	public void exportBadFormat() throws Exception {
		mockMvc.perform(get("/audits/export").param("from", "2026-12-01T00:00:00").param("to", "2026-12-02T00:00:00")
				.param("format", "pdf")).andExpect(status().isBadRequest());
	}
}
