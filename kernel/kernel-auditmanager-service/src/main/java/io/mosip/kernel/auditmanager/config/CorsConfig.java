package io.mosip.kernel.auditmanager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for the local Angular dashboard on port 4200. Cluster traffic goes
 * through the gateway; this mapping is for {@code ng serve} only.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

	/**
	 * Allows credentialed GET/POST/OPTIONS from {@code http://localhost:4200} and {@code http://127.0.0.1:4200}
	 * so the Keycloak session cookie is sent with audit calls.
	 *
	 * @param registry Spring CORS registry
	 */
	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/**").allowedOrigins("http://127.0.0.1:4200", "http://localhost:4200")
				.allowedMethods("GET", "POST", "OPTIONS").allowedHeaders("*").allowCredentials(true);
	}
}
