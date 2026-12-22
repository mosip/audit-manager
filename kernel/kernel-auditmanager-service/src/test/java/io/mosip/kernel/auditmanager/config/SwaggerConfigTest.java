package io.mosip.kernel.auditmanager.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.test.util.ReflectionTestUtils;

import io.swagger.v3.oas.models.OpenAPI;

/**
 * Swagger UI has no Authorize button: {@code @PreAuthorize} is commented out.
 */
public class SwaggerConfigTest {

	@Test
	public void openApiHasNoSecurityScheme() {
		SwaggerConfig config = new SwaggerConfig();
		ReflectionTestUtils.setField(config, "openApiProperties", sampleProperties());

		OpenAPI api = config.openApi();
		assertTrue(api.getComponents().getSecuritySchemes() == null
				|| api.getComponents().getSecuritySchemes().isEmpty());
		assertTrue(api.getSecurity() == null || api.getSecurity().isEmpty());
		assertEquals(1, api.getServers().size());
		assertEquals("/v1/auditmanager", api.getServers().get(0).getUrl());
	}

	@Test
	public void groupedOpenApiMatchesAllPaths() {
		SwaggerConfig config = new SwaggerConfig();
		ReflectionTestUtils.setField(config, "openApiProperties", sampleProperties());
		GroupedOpenApi grouped = config.groupedOpenApi();
		assertEquals("Audit Manager Service", grouped.getGroup());
		assertTrue(grouped.getPathsToMatch().contains("/**"));
	}

	private static OpenApiProperties sampleProperties() {
		LicenseProperty license = new LicenseProperty();
		license.setName("Mosip");
		license.setUrl("https://docs.mosip.io/platform/license");
		InfoProperty info = new InfoProperty();
		info.setTitle("Audit Manager Service");
		info.setDescription("Rest Endpoints for operations related to audit");
		info.setVersion("1.0");
		info.setLicense(license);
		Server server = new Server();
		server.setUrl("/v1/auditmanager");
		server.setDescription("Audit Manager Service");
		Service service = new Service();
		service.setServers(List.of(server));
		Group group = new Group();
		group.setName("Audit Manager Service");
		group.setPaths(List.of("/**"));
		OpenApiProperties properties = new OpenApiProperties();
		properties.setInfo(info);
		properties.setService(service);
		properties.setGroup(group);
		return properties;
	}
}
