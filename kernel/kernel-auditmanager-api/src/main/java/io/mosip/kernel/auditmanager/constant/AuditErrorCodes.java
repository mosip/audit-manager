package io.mosip.kernel.auditmanager.constant;

/**
 * API-library error codes for validation failures (KER-AUD-001 / KER-AUD-002).
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
public enum AuditErrorCodes {

	/** Required field missing or length out of range. */
	HANDLEREXCEPTION("KER-AUD-001", "Invalid Audit Request. Required parameters must be present"),

	/** Timestamp (or other) format is not UTC {@code yyyy-MM-dd'T'HH:mm:ss.SSS'Z'}. */
	INVALIDFORMAT("KER-AUD-002", "Invalid Audit Request. Format is incorrect. (For timestamp, use UTC format)");

	/** MOSIP error code returned in {@code errors[].errorCode}. */
	private final String errorCode;

	/** Human-readable message returned in {@code errors[].message}. */
	private final String errorMessage;

	/**
	 * @param errorCode    KER-AUD code
	 * @param errorMessage default English message
	 */
	private AuditErrorCodes(final String errorCode, final String errorMessage) {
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
