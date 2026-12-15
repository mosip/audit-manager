package io.mosip.kernel.auditmanager.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import io.mosip.kernel.auditmanager.dto.AuditResponseDto;
import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.request.AuditRequestDto;
import io.mosip.kernel.auditmanager.service.AuditManagerService;
import io.mosip.kernel.core.http.RequestWrapper;
import io.mosip.kernel.core.http.ResponseFilter;
import io.mosip.kernel.core.http.ResponseWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Frozen write API: {@code POST /audits} persists one {@link Audit} event.
 * Path, request wrapper, and success body ({@code status: true}) must not
 * change. Kafka, when enabled, is an internal buffer behind this method.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@RestController
@Tag(name = "Audit manager controller", description = "Rest endpoints which consist of operations related to Audit Management")
public class AuditManagerController {

	/** MOSIP response {@code id} field for add-audit. */
	@Value("${mosip.kernel.auditmanager.add-audit.api-id:mosip.kernel.auditmanager.addAudit}")
	private String apiId;

	/** MOSIP response {@code version} field for add-audit. */
	@Value("${mosip.kernel.auditmanager.add-audit.api-version:1.0}")
	private String apiVersion;

	/**
	 * Service that delegates to {@code AuditHandler} (JDBC or Kafka).
	 */
	@Autowired
	AuditManagerService service;

	/**
	 * Accepts a MOSIP {@link RequestWrapper} of {@link AuditRequestDto} and
	 * returns {@link AuditResponseDto#isStatus()} after the handler runs.
	 *
	 * @param requestDto wrapper whose {@code request} is the audit event
	 * @return wrapper with {@code status} true/false, {@code id}, and {@code version}
	 */
	@Operation(summary = "Persist a audit", description = "persist a audit")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "200", description = "Success or you may find errors in error array in response"),
			@ApiResponse(responseCode = "401", description = "Unauthorized" ,content = @Content(schema = @Schema(hidden = true))),
			@ApiResponse(responseCode = "403", description = "Forbidden" ,content = @Content(schema = @Schema(hidden = true))),
			@ApiResponse(responseCode = "404", description = "Not Found" ,content = @Content(schema = @Schema(hidden = true)))})
	//@PreAuthorize("hasAnyRole(@authorizedRoles.getPostaudits())")
	//@PreAuthorize("hasAnyRole('INDIVIDUAL','ID_AUTHENTICATION','TEST', 'REGISTRATION_ADMIN', 'REGISTRATION_SUPERVISOR', 'REGISTRATION_OFFICER', 'REGISTRATION_PROCESSOR','PRE_REGISTRATION','PRE_REGISTRATION_ADMIN','RESIDENT','ZONAL_ADMIN','GLOBAL_ADMIN')")
	@ResponseFilter
	@PostMapping(value = "/audits", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseWrapper<AuditResponseDto> addAudit(@RequestBody @Valid RequestWrapper<AuditRequestDto> requestDto) {
		ResponseWrapper<AuditResponseDto> response = new ResponseWrapper<>();
		response.setResponse(service.addAudit(requestDto.getRequest()));
		response.setId(apiId);
		response.setVersion(apiVersion);
		response.setErrors(null);
		return response;
	}
}
