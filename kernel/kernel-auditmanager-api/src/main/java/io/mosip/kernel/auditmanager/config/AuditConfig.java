package io.mosip.kernel.auditmanager.config;

import org.modelmapper.ModelMapper;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Audit API Spring configuration: JPA entity scan and a {@link ModelMapper}
 * bean. Component scan is limited to API packages so embedding this library
 * does not pull in the runnable service.
 */
@Configuration
@EntityScan("io.mosip.kernel.auditmanager.entity")
@ComponentScan(basePackages = {
		"io.mosip.kernel.auditmanager.impl",
		"io.mosip.kernel.auditmanager.builder",
		"io.mosip.kernel.auditmanager.util",
		"io.mosip.kernel.auditmanager.repository"
})
public class AuditConfig {

	/**
	 * Optional DTO↔entity mapper. {@link io.mosip.kernel.auditmanager.impl.AuditHandlerImpl}
	 * maps fields by hand today; this bean remains for callers that want ModelMapper.
	 *
	 * @return a new {@link ModelMapper}
	 */
	@Bean
	public ModelMapper modelMapper() {
		return new ModelMapper();
	}

}
