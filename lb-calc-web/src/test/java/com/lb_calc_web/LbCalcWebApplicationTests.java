package com.lb_calc_web;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Iterator;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Проверяет доступность приложения и ключевые контракты сгенерированной OpenAPI-спецификации. */
@SpringBootTest
@AutoConfigureMockMvc
class LbCalcWebApplicationTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Test
  void contextLoads() {}

  @Test
  void security_shouldReturnApiErrorEnvelopeForUnauthenticatedRequest() throws Exception {
    mockMvc
        .perform(get("/api/v1/projects"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value("error"))
        .andExpect(jsonPath("$.message").value("Требуется аутентификация"))
        .andExpect(jsonPath("$.timestamp").exists());
  }

  @Test
  @WithMockUser(authorities = "ROLE_MANAGER")
  void security_shouldRestrictEquipmentCatalogToAdministrators() throws Exception {
    mockMvc
        .perform(get("/api/v1/equipment"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value("error"))
        .andExpect(jsonPath("$.message").value("Недостаточно прав для выполнения операции"))
        .andExpect(jsonPath("$.timestamp").exists());
  }

  @Test
  @WithMockUser(authorities = "ROLE_MANAGER")
  void security_shouldRestrictEmployeeAdministrationToAdministrators() throws Exception {
    mockMvc
        .perform(get("/api/v1/employees"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value("error"));
  }

  @Test
  void openApi_shouldDescribeActualSuccessAndErrorResponses() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['201']").exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/equipment'].post.responses['201'].content['*/*']"
                        + ".schema.properties.data.$ref")
                .value("#/components/schemas/EquipmentDTO"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects'].post.responses['201'].content['*/*']."
                        + "schema.properties.data.$ref")
                .value("#/components/schemas/ProjectDTO"))
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['400']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['401']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['403']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['404']").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['405']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['409']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['415']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['500']").exists())
        .andExpect(jsonPath("$['paths']['/api/v1/equipment/{id}'].get.responses['404']").exists());
  }

  @Test
  void openApi_shouldDocumentCookieAuthenticationAndAutomaticTokenRefresh() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.components.securitySchemes.jwtAccessCookie.type").value("apiKey"))
        .andExpect(jsonPath("$.components.securitySchemes.jwtAccessCookie.in").value("cookie"))
        .andExpect(
            jsonPath("$.components.securitySchemes.jwtAccessCookie.name").value("jwtAccess"))
        .andExpect(
            jsonPath("$.paths['/api/v1/employees'].get.security[1].jwtAccessCookie").exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/employees'].get.responses['200'].headers.Authorization")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/employees'].get.responses['200'].headers.Refresh-Token")
                .exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/equipment'].get.description")
                .value(org.hamcrest.Matchers.containsString("ROLE_ADMIN")))
        .andExpect(
            jsonPath("$.paths['/api/v1/employees'].get.description")
                .value(org.hamcrest.Matchers.containsString("ROLE_ADMIN")))
        .andExpect(
            jsonPath("$.paths['/api/v1/employees/profiles'].get.description")
                .value(org.hamcrest.Matchers.containsString("требуется аутентификация")))
        .andExpect(
            jsonPath("$.paths['/api/v1/projects'].get.description")
                .value(org.hamcrest.Matchers.containsString("требуется аутентификация")))
        .andExpect(
            jsonPath("$.paths['/api/v1/projects'].get.responses['403']").doesNotExist())
        .andExpect(
            jsonPath("$.paths['/api/v1/employees/profiles'].get.responses['403']").doesNotExist());
  }

  @Test
  void openApi_shouldDescribeEveryOperationAndProvideExamplesForEveryRequestBody()
      throws Exception {
    String response =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode paths = objectMapper.readTree(response).path("paths");

    Iterator<Map.Entry<String, JsonNode>> pathIterator = paths.fields();
    while (pathIterator.hasNext()) {
      Map.Entry<String, JsonNode> pathEntry = pathIterator.next();
      Iterator<Map.Entry<String, JsonNode>> operationIterator = pathEntry.getValue().fields();
      while (operationIterator.hasNext()) {
        Map.Entry<String, JsonNode> operationEntry = operationIterator.next();
        JsonNode operation = operationEntry.getValue();
        if (!operation.has("operationId")) {
          continue;
        }

        String endpoint = operationEntry.getKey().toUpperCase() + " " + pathEntry.getKey();
        assertTrue(operation.hasNonNull("summary"), endpoint + ": отсутствует краткое описание");
        assertTrue(
            operation.hasNonNull("description"), endpoint + ": отсутствует назначение операции");

        boolean publicEndpoint =
            pathEntry.getKey().equals("/api/v1/login")
                || pathEntry.getKey().equals("/api/v1/registration")
                || pathEntry.getKey().equals("/api/v1/refresh")
                || pathEntry.getKey().equals("/api/v1/logout");
        if (!publicEndpoint) {
          assertTrue(
              operation.path("security").toString().contains("bearerAuth"),
              endpoint + ": не задокументирована JWT-аутентификация");
        }

        if (operation.has("requestBody")) {
          JsonNode jsonContent =
              operation.path("requestBody").path("content").path("application/json");
          assertTrue(
              jsonContent.path("examples").has("example"),
              endpoint + ": отсутствует пример JSON-запроса");
        }
      }
    }
  }

  @Test
  void openApi_shouldExposeReusableErrorSchemaAndExample() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.components.responses.BadRequest.content['application/json'].schema.$ref")
                .value("#/components/schemas/ApiErrorResponse"))
        .andExpect(jsonPath("$.components.schemas.ApiResponse").doesNotExist())
        .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.status").exists())
        .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.message").exists())
        .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.errors").exists())
        .andExpect(
            jsonPath("$.components.schemas.ApiErrorResponse.properties.timestamp.format")
                .value("date"))
        .andExpect(
            jsonPath(
                    "$.components.responses.BadRequest.content['application/json'].exa"
                        + "mples.example")
                .exists());
  }

  @Test
  void openApi_shouldContainOnlyResolvableReferencesAndValidRequiredFields() throws Exception {
    String response =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode specification = objectMapper.readTree(response);

    assertReferencesResolve(specification, specification, "OpenAPI");

    JsonNode schemas = specification.path("components").path("schemas");
    Iterator<Map.Entry<String, JsonNode>> schemaIterator = schemas.fields();
    while (schemaIterator.hasNext()) {
      Map.Entry<String, JsonNode> schemaEntry = schemaIterator.next();
      JsonNode requiredFields = schemaEntry.getValue().path("required");
      JsonNode properties = schemaEntry.getValue().path("properties");

      if (!requiredFields.isArray()) {
        continue;
      }

      for (JsonNode requiredField : requiredFields) {
        assertTrue(
            properties.has(requiredField.asText()),
            schemaEntry.getKey()
                + ": обязательное поле "
                + requiredField.asText()
                + " отсутствует в properties");
      }
    }
  }

  @Test
  void openApi_shouldDescribeMapValuesAndDtoValidationConstraints() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/employees/statuses'].get.responses['200']"
                        + ".content['*/*'].schema.properties.data.additionalProperties.type")
                .value("boolean"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/employees/statuses'].get.responses['200']"
                        + ".content['*/*'].examples.success.value.data['1']")
                .value(true))
        .andExpect(jsonPath("$.components.schemas.LBDTO.properties.type.pattern").exists())
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.directionDoorOpening.pattern")
                .exists())
        .andExpect(jsonPath("$.components.schemas.LCDTO.properties.colorBody.pattern").exists())
        .andExpect(jsonPath("$.components.schemas.ALSDTO.properties.positionControlModule.pattern")
            .exists())
        .andExpect(jsonPath("$.components.schemas.ProjectDTO.properties.name.maxLength").value(255))
        .andExpect(
            jsonPath("$.components.schemas.ProjectDTO.properties.company.maxLength").value(255));
  }

  private void assertReferencesResolve(JsonNode node, JsonNode specification, String context) {
    if (node.isObject()) {
      JsonNode reference = node.get("$ref");
      if (reference != null && reference.isTextual() && reference.asText().startsWith("#/")) {
        assertTrue(
            !specification.at(reference.asText().substring(1)).isMissingNode(),
            context + ": неразрешимая ссылка " + reference.asText());
      }

      Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        assertReferencesResolve(field.getValue(), specification, context + "." + field.getKey());
      }
    } else if (node.isArray()) {
      for (JsonNode element : node) {
        assertReferencesResolve(element, specification, context);
      }
    }
  }

  @Test
  void openApi_shouldDocumentRequestBodyAndJwtSecurity() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/login'].post.requestBody.required").value(true))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/login'].post.requestBody.content['application/js"
                        + "on'].schema.$ref")
                .value("#/components/schemas/LoginRequest"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/login'].post.requestBody.content['application/js"
                        + "on'].examples.example.value.email")
                .value("user@example.com"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/equipment'].post.requestBody.content['applicatio"
                        + "n/json'].examples.example.value.category")
                .value("BAR_READER"))
        .andExpect(jsonPath("$.paths['/api/v1/employees'].get.security[0].bearerAuth").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].get.security[0].bearerAuth").exists())
        .andExpect(jsonPath("$.paths['/api/v1/login'].post.security").doesNotExist())
        .andExpect(
            jsonPath("$.paths['/api/v1/refresh'].post.parameters[0].name").value("Refresh-Token"))
        .andExpect(jsonPath("$.paths['/api/v1/refresh'].post.parameters[0].required").value(true))
        .andExpect(jsonPath("$.paths['/api/v1/refresh'].post.parameters[0].description").exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/login'].post.responses['200'].content['*/*'].sch"
                        + "ema.properties.data.$ref")
                .value("#/components/schemas/JwtResponse"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects'].get.responses['200'].content['*/*'].s"
                        + "chema.properties.data.type")
                .value("array"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects'].get.responses['200'].content['*/*'].s"
                        + "chema.properties.data.items.$ref")
                .value("#/components/schemas/ProjectDTO"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects/{id}'].get.responses['200'].content['*/"
                        + "*'].schema.properties.data.$ref")
                .value("#/components/schemas/ProjectDTO"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects/{id}'].delete.responses['200'].content["
                        + "'*/*'].schema.properties.data")
                .doesNotExist())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/logout'].post.responses['200'].content['*/*'].sc"
                        + "hema.properties.data")
                .doesNotExist())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/login'].post.responses['200'].content['*/*'].exa"
                        + "mples.success.value.data.accessToken")
                .value("eyJhbGciOiJIUzI1NiJ9.access-token"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects'].get.responses['200'].content['*/*'].e"
                        + "xamples.success.value.data[0].name")
                .value("Камера хранения для бизнес-центра"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/logout'].post.responses['200'].content['*/*'].ex"
                        + "amples.success.value.data")
                .doesNotExist())
        .andExpect(jsonPath("$.components.schemas.LoginRequest.required").isArray())
        .andExpect(
            jsonPath("$.components.schemas.LoginRequest.required")
                .value(org.hamcrest.Matchers.hasItems("email", "password")))
        .andExpect(jsonPath("$.components.schemas.JwtResponse.properties.accessToken").exists())
        .andExpect(jsonPath("$.components.schemas.JwtResponse.properties.refreshToken").exists())
        .andExpect(jsonPath("$.components.schemas.ALSDTO.properties.width.readOnly").value(true))
        .andExpect(
            jsonPath("$.components.schemas.ALSDTO.properties.countCells.readOnly").value(true))
        .andExpect(
            jsonPath("$.components.schemas.ProjectDTO.required")
                .value(org.hamcrest.Matchers.hasItems("name", "company")))
        .andExpect(
            jsonPath("$.paths['/api/v1/projects/{id}'].get.parameters[0].schema.minimum").value(1))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/projects/{id}/export'].post.responses['200'].con"
                        + "tent['application/vnd.openxmlformats-officedocument.spreadsheetml"
                        + ".sheet'].schema.format")
                .value("binary"))
        .andExpect(
            jsonPath("$.paths['/api/v1/projects/{id}/export'].post.responses['409']")
                .doesNotExist());
  }
}
