package io.mosip.kernel.auditmanager.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import io.mosip.kernel.auditmanager.dto.AuditSearchResponseDto;
import io.mosip.kernel.auditmanager.dto.AuditStatsDto;
import io.mosip.kernel.auditmanager.dto.AuditViewDto;
import io.mosip.kernel.auditmanager.service.AuditSearchService;
import io.mosip.kernel.core.http.ResponseFilter;
import io.mosip.kernel.core.http.ResponseWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Read APIs for the Angular audit dashboard ({@code GET /audits/search},
 * {@code GET /audits/stats}, {@code GET /audits/export}, {@code GET /audits/{logId}}). Does not change frozen
 * {@code POST /audits}.
 */
@RestController
@Tag(name = "Audit manager controller", description = "Rest endpoints which consist of operations related to Audit Management")
public class AuditSearchController {

	/** Search and stats implementation. */
	@Autowired
	private AuditSearchService searchService;

	/**
	 * Paged events in a time window (max 31 days). Optional {@code eventType},
	 * {@code applicationId}, and free-text {@code q} are AND-ed.
	 *
	 * @param from          ISO-8601 lower bound (required)
	 * @param to            ISO-8601 upper bound (required)
	 * @param eventType     optional event type filter
	 * @param applicationId optional application id filter
	 * @param q             optional contains-match on log id, name, type, app, module, user, host, ref, description
	 * @param page          zero-based page, default 0
	 * @param size          page size, default 50, max 200
	 * @return MOSIP {@link ResponseWrapper} of {@link AuditSearchResponseDto}
	 */
	@ResponseFilter
	@Operation(summary = "Search audit events in a time window")
	@GetMapping("/audits/search")
	public ResponseWrapper<AuditSearchResponseDto> search(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam(required = false) String eventType,
			@RequestParam(required = false) String applicationId,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size) {
		ResponseWrapper<AuditSearchResponseDto> response = new ResponseWrapper<>();
		response.setResponse(searchService.search(from, to, eventType, applicationId, q, page, size));
		return response;
	}

	/**
	 * Volume by event type, application, and hour for dashboard charts.
	 *
	 * @param from ISO-8601 lower bound (required)
	 * @param to   ISO-8601 upper bound (required)
	 * @return MOSIP {@link ResponseWrapper} of {@link AuditStatsDto}
	 */
	@ResponseFilter
	@Operation(summary = "Audit volume stats for dashboards")
	@GetMapping("/audits/stats")
	public ResponseWrapper<AuditStatsDto> stats(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
		ResponseWrapper<AuditStatsDto> response = new ResponseWrapper<>();
		response.setResponse(searchService.stats(from, to));
		return response;
	}

	/**
	 * Download matching events as CSV (Excel), JSON, or text. Same filters as
	 * search; at most 50,000 rows. No MOSIP {@link ResponseWrapper} (file body).
	 *
	 * @param from          ISO-8601 lower bound
	 * @param to            ISO-8601 upper bound
	 * @param eventType     optional event type
	 * @param applicationId optional application id
	 * @param q             optional contains-match
	 * @param format        csv (default), json, or txt
	 * @return streamed file
	 */
	@Operation(summary = "Export matching audit events as csv, json, or txt")
	@GetMapping("/audits/export")
	public ResponseEntity<StreamingResponseBody> export(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam(required = false) String eventType,
			@RequestParam(required = false) String applicationId,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "csv") String format) {
		String kind = format == null ? "csv" : format.trim().toLowerCase(Locale.ROOT);
		if ("excel".equals(kind) || "xlsx".equals(kind) || kind.isEmpty()) {
			kind = "csv";
		}
		if ("text".equals(kind)) {
			kind = "txt";
		}
		if (!"csv".equals(kind) && !"json".equals(kind) && !"txt".equals(kind)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "format must be csv, json, or txt");
		}
		final String exportKind = kind;
		String ext = "json".equals(kind) ? "json" : "txt".equals(kind) ? "txt" : "csv";
		MediaType media = "json".equals(kind) ? MediaType.APPLICATION_JSON
				: "txt".equals(kind) ? MediaType.TEXT_PLAIN : MediaType.parseMediaType("text/csv;charset=UTF-8");
		String filename = "audits-" + from.toLocalDate() + "-" + to.toLocalDate() + "." + ext;
		StreamingResponseBody body = out -> {
			try {
				searchService.export(out, exportKind, from, to, eventType, applicationId, q);
			} catch (IOException ex) {
				throw new UncheckedIOException(ex);
			}
		};
		return ResponseEntity.ok().contentType(media)
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"").body(body);
	}

	/**
	 * One event by {@code log_id} (dashboard {@code ?logId=} deep-link).
	 *
	 * @param logId primary key
	 * @return MOSIP {@link ResponseWrapper} of {@link AuditViewDto}
	 */
	@ResponseFilter
	@Operation(summary = "Get one audit event by log id")
	@GetMapping("/audits/{logId}")
	public ResponseWrapper<AuditViewDto> get(@PathVariable String logId) {
		ResponseWrapper<AuditViewDto> response = new ResponseWrapper<>();
		response.setResponse(searchService.get(logId));
		return response;
	}
}
