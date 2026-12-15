package io.mosip.kernel.auditmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Success body of {@code POST /audits}: {@code status} is {@code true} when
 * the handler accepted the event.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditResponseDto {

	/** {@code true} if the event was saved or published. */
	private boolean status;

}
