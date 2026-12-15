package io.mosip.kernel.auditmanager.dto;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/**
 * Roles allowed on {@code POST /audits} when {@code @PreAuthorize} is enabled.
 * Bound from {@code mosip.role.auditmanager.postaudits}.
 */
@Component("authorizedRoles")
@ConfigurationProperties(prefix = "mosip.role.auditmanager")
@Getter
@Setter
public class AuthorizedRolesDTO {

	/** Role names for {@code POST /audits} (see {@code getPostaudits()}). */
	private List<String> postaudits;

}
