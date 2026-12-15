package io.mosip.kernel.auditmanager.constant;

/**
 * Service-layer error codes used by {@code ApiExceptionHandler}.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
public enum AuditErrorCode {

	/** Required field missing or invalid. */
	HANDLEREXCEPTION("KER-AUD-001", "Invalid Audit Request. Required parameters must be present"),

	/** Request JSON / timestamp could not be parsed. */
	INVALIDFORMAT("KER-AUD-002", "Invalid Audit Request. Format is incorrect."),

	/** Unhandled exception mapped to HTTP 500. */
	INTERNAL_SERVER_ERROR("KER-AUD-500", "Internal server error");

	/** MOSIP error code in {@code errors[].errorCode}. */
	private final String errorCode;

	/** Default English message. */
	private final String errorMessage;

	/**
	 * @param errorCode    KER-AUD code
	 * @param errorMessage default message
	 */
	private AuditErrorCode(final String errorCode, final String errorMessage) {
		this.errorCode = errorCode;
		this.errorMessage = errorMessage;
	}

	/**
	 * @return MOSIP error code
	 */
	public String getErrorCode() {
		return errorCode;
	}

	/**
	 * @return default English message
	 */
	public String getErrorMessage() {
		return errorMessage;
	}

}
