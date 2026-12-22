package io.mosip.kernel.auditmanager.exception;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.ContentCachingRequestWrapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import io.mosip.kernel.auditmanager.constant.AuditErrorCode;
import io.mosip.kernel.auditmanager.constant.AuditErrorCodes;
import io.mosip.kernel.core.exception.ExceptionUtils;
import io.mosip.kernel.core.exception.ServiceError;
import io.mosip.kernel.core.http.ResponseWrapper;
import io.mosip.kernel.core.util.EmptyCheckUtils;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Maps validation, parse, and unexpected errors to MOSIP {@link ResponseWrapper}
 * bodies. Jackson 2 {@link ObjectMapper} reads the cached request for id/version.
 *
 * @author Dharmesh Khandelwal
 * @author Bal Vikash Sharma
 * @since 1.0.0
 */
@RestControllerAdvice(basePackages = "io.mosip.kernel.auditmanager")
public class ApiExceptionHandler {

	/** Separator between field name and Bean Validation message. */
	private static final String WHITESPACE = " ";

	/** Jackson 2 mapper (not tools.jackson). */
	@Autowired
	private ObjectMapper objectMapper;

	/**
	 * Bean Validation failures on {@code @Valid} request bodies (KER-AUD-001).
	 *
	 * @param httpServletRequest original request (for id/version)
	 * @param e                  binding errors
	 * @return HTTP 200 with errors array (MOSIP convention)
	 * @throws IOException if the cached body cannot be parsed
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ResponseWrapper<ServiceError>> methodArgumentNotValidException(
			HttpServletRequest httpServletRequest, final MethodArgumentNotValidException e) throws IOException {
		ResponseWrapper<ServiceError> responseWrapper = setErrors(httpServletRequest);
		BindingResult bindingResult = e.getBindingResult();
		final List<FieldError> fieldErrors = bindingResult.getFieldErrors();
		fieldErrors.forEach(x -> {
			ServiceError error = new ServiceError(AuditErrorCodes.HANDLEREXCEPTION.getErrorCode(),
					Character.toUpperCase(x.getField().charAt(0)) + x.getField().substring(1) + WHITESPACE
							+ x.getDefaultMessage());
			responseWrapper.getErrors().add(error);
		});
		ExceptionUtils.logRootCause(e);
		return new ResponseEntity<>(responseWrapper, HttpStatus.OK);

	}

	/**
	 * Unreadable JSON, including bad {@code actionTimeStamp} (KER-AUD-002).
	 *
	 * @param httpServletRequest original request
	 * @param e                  parse error
	 * @return HTTP 200 with errors array
	 * @throws IOException if the cached body cannot be parsed
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ResponseWrapper<ServiceError>> onHttpMessageNotReadable(HttpServletRequest httpServletRequest,
			final HttpMessageNotReadableException e) throws IOException {
		ResponseWrapper<ServiceError> responseWrapper = setErrors(httpServletRequest);
		ServiceError error = new ServiceError(AuditErrorCode.INVALIDFORMAT.getErrorCode(), e.getMessage());
		responseWrapper.getErrors().add(error);
		ExceptionUtils.logRootCause(e);
		return new ResponseEntity<>(responseWrapper, HttpStatus.OK);
	}

	/**
	 * Preserves {@link ResponseStatusException} HTTP status (export format, missing
	 * log id, bad time window).
	 *
	 * @param httpServletRequest original request
	 * @param e                  status exception
	 * @return MOSIP wrapper with the original status
	 * @throws IOException if the cached body cannot be parsed
	 */
	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ResponseWrapper<ServiceError>> responseStatus(HttpServletRequest httpServletRequest,
			ResponseStatusException e) throws IOException {
		ResponseWrapper<ServiceError> responseWrapper = setErrors(httpServletRequest);
		String message = e.getReason() == null ? e.getMessage() : e.getReason();
		responseWrapper.getErrors().add(new ServiceError(AuditErrorCode.INVALIDFORMAT.getErrorCode(), message));
		ExceptionUtils.logRootCause(e);
		return new ResponseEntity<>(responseWrapper, HttpStatus.valueOf(e.getStatusCode().value()));
	}

	/**
	 * Catch-all mapped to KER-AUD-500.
	 *
	 * @param httpServletRequest original request
	 * @param e                  unexpected error
	 * @return HTTP 500 with errors array
	 * @throws IOException if the cached body cannot be parsed
	 */
	@ExceptionHandler(value = { Exception.class, RuntimeException.class })
	public ResponseEntity<ResponseWrapper<ServiceError>> defaultErrorHandler(HttpServletRequest httpServletRequest,
			Exception e) throws IOException {
		ResponseWrapper<ServiceError> responseWrapper = setErrors(httpServletRequest);
		ServiceError error = new ServiceError(AuditErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), e.getMessage());
		responseWrapper.getErrors().add(error);
		ExceptionUtils.logRootCause(e);
		return new ResponseEntity<>(responseWrapper, HttpStatus.INTERNAL_SERVER_ERROR);
	}

	/**
	 * Copies {@code id} and {@code version} from the cached JSON body when present.
	 *
	 * @param httpServletRequest request, possibly a {@link ContentCachingRequestWrapper}
	 * @return wrapper with UTC {@code responsetime}
	 * @throws IOException if Jackson cannot parse the body
	 */
	private ResponseWrapper<ServiceError> setErrors(HttpServletRequest httpServletRequest) throws IOException {
		ResponseWrapper<ServiceError> responseWrapper = new ResponseWrapper<>();
		responseWrapper.setResponsetime(LocalDateTime.now(ZoneId.of("UTC")));
		String requestBody = null;
		if (httpServletRequest instanceof ContentCachingRequestWrapper) {
			requestBody = new String(((ContentCachingRequestWrapper) httpServletRequest).getContentAsByteArray());
		}
		if (EmptyCheckUtils.isNullEmpty(requestBody)) {
			return responseWrapper;
		}
		objectMapper.registerModule(new JavaTimeModule());
		JsonNode reqNode = objectMapper.readTree(requestBody);
		responseWrapper.setId(reqNode.path("id").asText());
		responseWrapper.setVersion(reqNode.path("version").asText());
		return responseWrapper;
	}

}
