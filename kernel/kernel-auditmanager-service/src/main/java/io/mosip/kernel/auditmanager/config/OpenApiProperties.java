package io.mosip.kernel.auditmanager.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Data;

/**
 * Binds {@code openapi.*} properties used by {@link SwaggerConfig} (kernel-config-server /
 * springdoc style). Populated from {@code bootstrap.properties}.
 */
@Configuration
@ConfigurationProperties(prefix = "openapi")
@Data
public class OpenApiProperties {

	/** API title, description, version, and license. */
	private InfoProperty info;

	/** Published server URLs for the OpenAPI document. */
	private Service service;

	/** Springdoc grouped document name and path matchers. */
	private Group group;
}

/**
 * OpenAPI info block bound from {@code openapi.info.*}.
 */
@Data
class InfoProperty {

	/** Swagger UI page title. */
	private String title;

	/** Short description shown under the title. */
	private String description;

	/** Document version string (not the Maven module version). */
	private String version;

	/** License name and URL. */
	private LicenseProperty license;
}

/**
 * License fields bound from {@code openapi.info.license.*}.
 */
@Data
class LicenseProperty {

	/** License display name (for example Mosip). */
	private String name;

	/** License document URL. */
	private String url;
}

/**
 * Server list bound from {@code openapi.service.*}.
 */
@Data
class Service {

	/** Try-it-out server entries (relative servlet path in cluster). */
	private List<Server> servers;
}

/**
 * A single OpenAPI server URL and description.
 */
@Data
class Server {

	/** Human-readable server label. */
	private String description;

	/** Server URL; use {@code ${server.servlet.path}} so Try-it-out hits the gateway. */
	private String url;
}

/**
 * Grouped OpenAPI selection bound from {@code openapi.group.*}.
 */
@Data
class Group {

	/** Group name shown in the Swagger UI definition dropdown. */
	private String name;

	/** Path patterns included in the grouped spec (typically {@code /**}). */
	private List<String> paths;
}
