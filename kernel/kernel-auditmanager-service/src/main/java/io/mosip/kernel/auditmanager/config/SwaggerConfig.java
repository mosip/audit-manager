package io.mosip.kernel.auditmanager.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Springdoc OpenAPI / Swagger UI (kernel-config-server layout: {@code openapi.*}
 * info and servers). No Authorize button — {@code @PreAuthorize} on
 * {@code POST /audits} is commented out, so Try-it-out needs no token.
 */
@Configuration
public class SwaggerConfig {

	/** Logger reserved for this configuration class. */
	private static final Logger logger = LoggerFactory.getLogger(SwaggerConfig.class);

	/** Bound {@code openapi.info}, {@code openapi.service.servers}, {@code openapi.group}. */
	@Autowired
	private OpenApiProperties openApiProperties;

	/**
	 * Root OpenAPI document: title, license, and servers from properties.
	 *
	 * @return OpenAPI model consumed by Springdoc
	 */
	@Bean
	public OpenAPI openApi() {
		OpenAPI api = new OpenAPI().components(new Components())
				.info(new Info().title(openApiProperties.getInfo().getTitle())
						.version(openApiProperties.getInfo().getVersion())
						.description(openApiProperties.getInfo().getDescription())
						.license(new License().name(openApiProperties.getInfo().getLicense().getName())
								.url(openApiProperties.getInfo().getLicense().getUrl())));

		openApiProperties.getService().getServers().forEach(server -> api
				.addServersItem(new Server().description(server.getDescription()).url(server.getUrl())));
		logger.info("swagger open api bean is ready");
		return api;
	}

	/**
	 * Single Swagger document for {@code openapi.group.paths} (typically {@code /**}).
	 *
	 * @return grouped OpenAPI definition
	 */
	@Bean
	public GroupedOpenApi groupedOpenApi() {
		return GroupedOpenApi.builder().group(openApiProperties.getGroup().getName())
				.pathsToMatch(openApiProperties.getGroup().getPaths().toArray(String[]::new)).build();
	}
}
