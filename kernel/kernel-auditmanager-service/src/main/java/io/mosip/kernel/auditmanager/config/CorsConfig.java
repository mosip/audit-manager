package io.mosip.kernel.auditmanager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Browser calls to this service from the dev1 UI host are cross-origin once the
 * gateway presents the request as HTTP on the pod port. Spring then rejects any
 * origin that is not listed here with 403 {@code Invalid CORS request}.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

	/**
	 * Credentialed GET/POST/OPTIONS from MOSIP UI hosts and from local {@code ng serve}.
	 *
	 * @param registry Spring CORS registry
	 */
	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/**")
				.allowedOriginPatterns("https://*.mosip.net")
				.allowedMethods("GET", "POST", "OPTIONS").allowedHeaders("*").allowCredentials(true);
	}
}
