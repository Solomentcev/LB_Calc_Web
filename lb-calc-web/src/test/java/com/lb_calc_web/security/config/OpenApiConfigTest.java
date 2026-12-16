package com.lb_calc_web.security.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.controller.api.response.ApiResult;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;

/** Проверяет схемы успешных ответов, геометрические ограничения и авторизацию REST API. */
class OpenApiConfigTest {

  @Test
  void responseWithPayload_shouldRequireData() throws Exception {
    Operation operation = customize("withPayload");

    var required =
        operation
            .getResponses()
            .get("200")
            .getContent()
            .get("application/json")
            .getSchema()
            .getRequired();

    assertNotNull(required);
    assertTrue(required.contains("status"));
    assertTrue(required.contains("timestamp"));
    assertTrue(required.contains("data"));
  }

  @Test
  void responseWithoutPayload_shouldNotDeclareData() throws Exception {
    Operation operation = customize("withoutPayload");

    var schema =
        operation
            .getResponses()
            .get("200")
            .getContent()
            .get("application/json")
            .getSchema();

    assertFalse(schema.getProperties().containsKey("data"));
    assertFalse(schema.getRequired() != null && schema.getRequired().contains("data"));
  }

  @Test
  void securedOperations_shouldDocumentBearerAndCookieAuthentication() {
    final Operation securedOperation =
        new Operation()
            .responses(new ApiResponses())
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    final Map<String, Operation> publicOperations =
        Map.of(
            "/api/v1/login", new Operation().responses(new ApiResponses()),
            "/api/v1/registration", new Operation().responses(new ApiResponses()),
            "/api/v1/refresh", new Operation().responses(new ApiResponses()),
            "/api/v1/logout", new Operation().responses(new ApiResponses()));
    final Paths paths = new Paths();
    paths.addPathItem("/api/v1/projects", new PathItem().get(securedOperation));
    publicOperations.forEach(
        (path, operation) -> paths.addPathItem(path, new PathItem().post(operation)));

    final OpenAPI openApi = new OpenAPI();
    openApi.setPaths(paths);

    new OpenApiConfig().restApiErrorResponses().customise(openApi);

    assertTrue(
        securedOperation.getSecurity().stream()
            .anyMatch(requirement -> requirement.containsKey("bearerAuth")));
    assertTrue(
        securedOperation.getSecurity().stream()
            .anyMatch(requirement -> requirement.containsKey("jwtAccessCookie")));
    publicOperations.values().forEach(
        operation ->
            assertTrue(operation.getSecurity() == null || operation.getSecurity().isEmpty()));
  }

  @Test
  void geometryBoundsSchemas_shouldUseConfiguredSizeBounds() {
    final var bounds =
        TestDataFactory.createSizeBounds(
            Map.of(
                "size.height.min", "130",
                "size.height.max", "2200",
                "size.count.cells.max", "18"));

    final OpenAPI openApi = new OpenAPI();
    Components components = new Components();
    components.addSchemas("ALSDTO", schema("height", "depth", "upperFrame", "bottomFrame"));
    components.addSchemas(
        "LBDTO",
        schema(
            "height", "width", "depth", "upperFrame", "bottomFrame",
            "doorThickness", "countCells", "heightCell", "depthCell", "widthCell"));
    components.addSchemas(
        "LBCDTO",
        schema(
            "height", "width", "depth", "upperFrame", "bottomFrame",
            "doorThickness", "countCells", "heightCell", "depthCell", "widthCell"));
    components.addSchemas("LCDTO", schema("height", "depth", "upperFrame", "bottomFrame"));
    openApi.setComponents(components);

    new OpenApiConfig().geometryBoundsSchemas(bounds).customise(openApi);

    assertEquals(
        BigDecimal.valueOf(130), property(openApi, "ALSDTO", "height").getMinimum());
    assertEquals(
        BigDecimal.valueOf(2200), property(openApi, "LBDTO", "height").getMaximum());
    assertEquals(
        BigDecimal.valueOf(18), property(openApi, "LBCDTO", "countCells").getMaximum());
    assertEquals(
        BigDecimal.valueOf(600), property(openApi, "LCDTO", "height").getMinimum());
  }

  private static Schema<?> schema(String... properties) {
    Schema<Object> schema = new Schema<>();
    for (String property : properties) {
      schema.addProperty(property, new IntegerSchema());
    }
    return schema;
  }

  private static Schema<?> property(OpenAPI openApi, String dto, String field) {
    return (Schema<?>) openApi.getComponents().getSchemas().get(dto).getProperties().get(field);
  }

  private Operation customize(String methodName) throws Exception {
    Method method =
        ContractController.class.getDeclaredMethod(methodName);
    Operation operation =
        new Operation()
            .responses(
                new ApiResponses()
                    .addApiResponse(
                        "200",
                        new ApiResponse()
                            .description("OK")
                            .content(
                                new Content()
                                    .addMediaType("application/json", new MediaType()))));

    return new OpenApiConfig()
        .typedSuccessResponseSchemas()
        .customize(operation, new HandlerMethod(new ContractController(), method));
  }

  private static class ContractController {
    public ResponseEntity<ApiResult<String>> withPayload() {
      return null;
    }

    public ResponseEntity<ApiResult<Void>> withoutPayload() {
      return null;
    }
  }
}
