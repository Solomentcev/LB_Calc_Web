package com.lb_calc_web;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lb_calc_web.controller.api.ALSRestController;
import com.lb_calc_web.controller.api.AuthRestController;
import com.lb_calc_web.controller.api.EmployeeRestController;
import com.lb_calc_web.controller.api.EquipmentRestController;
import com.lb_calc_web.controller.api.LBCRestController;
import com.lb_calc_web.controller.api.LBRestController;
import com.lb_calc_web.controller.api.LCRestController;
import com.lb_calc_web.controller.api.ProjectRestController;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

/** Проверяет доступность приложения и ключевые контракты сгенерированной OpenAPI-спецификации. */
@SpringBootTest
@AutoConfigureMockMvc
class LbCalcWebApplicationTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Test
  void contextLoads() {}

  @Test
  void everyRestOperation_shouldDeclareItsOwnOpenApiResponses() {
    List<Class<?>> controllers =
        List.of(
            ALSRestController.class,
            AuthRestController.class,
            EmployeeRestController.class,
            EquipmentRestController.class,
            LBCRestController.class,
            LBRestController.class,
            LCRestController.class,
            ProjectRestController.class);

    for (Class<?> controller : controllers) {
      for (Method method : controller.getDeclaredMethods()) {
        boolean endpoint =
            method.isAnnotationPresent(GetMapping.class)
                || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PutMapping.class)
                || method.isAnnotationPresent(DeleteMapping.class)
                || method.isAnnotationPresent(PatchMapping.class);
        if (!endpoint) {
          continue;
        }

        String operation = controller.getSimpleName() + "#" + method.getName();
        assertTrue(
            method.isAnnotationPresent(Operation.class),
            operation + ": отсутствует собственная @Operation");
        var responses =
            method.getAnnotationsByType(
                io.swagger.v3.oas.annotations.responses.ApiResponse.class);
        assertTrue(
            Arrays.stream(responses).anyMatch(response -> response.responseCode().startsWith("2")),
            operation + ": отсутствует собственный успешный @ApiResponse");
        assertTrue(
            Arrays.stream(responses).anyMatch(response -> !response.responseCode().startsWith("2")),
            operation + ": отсутствуют собственные ответы ошибок @ApiResponse");
      }
    }
  }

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
  void security_shouldReturnApiErrorEnvelopeForInvalidBearerToken() throws Exception {
    mockMvc
        .perform(get("/api/v1/projects").header("Authorization", "Bearer invalid-token"))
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
        .andExpect(jsonPath("$.paths['/api/v1/alss'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/alss/{alsId}/lb'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/lbs'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/lcs'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/lbcs'].post.responses['201']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/projects/{projectId}/als'].post.responses['201']").exists())
        .andExpect(
            jsonPath(
                "$.paths['/api/v1/projects/{projectId}/als/{alsId}/lb'].post.responses['201']")
                .exists())
        .andExpect(jsonPath("$.paths['/api/v1/employees'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/registration'].post.responses['201']").exists())
        .andExpect(
            jsonPath(
                "$['paths']['/api/v1/projects/{id}/export'].post.responses['200']"
                    + ".content['application/vnd.openxmlformats-officedocument."
                    + "spreadsheetml.sheet']"
                    + ".schema.type")
                .value("string"))
        .andExpect(
            jsonPath(
                "$['paths']['/api/v1/projects/{id}/export'].post.responses['200']"
                    + ".content['application/vnd.openxmlformats-officedocument."
                    + "spreadsheetml.sheet']"
                    + ".schema.format")
                .value("binary"))
        .andExpect(
            jsonPath(
                "$['paths']['/api/v1/projects/{id}/export'].post.responses['200']"
                    + ".headers['Content-Disposition'].description")
                .value("Имя XLSX-файла для скачивания."))
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['400']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['401']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['403']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['404']").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/lbs'].post.responses['404']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/lcs'].post.responses['404']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/lbcs'].post.responses['404']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/alss'].post.responses['404']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/projects'].post.responses['404']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['405']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['406']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['409']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/employees/{id}'].put.responses['409']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/employees/{id}'].delete.responses['409']").doesNotExist())
        .andExpect(
            jsonPath("$.paths['/api/v1/employees/{id}/password'].put.responses['409']")
                .doesNotExist())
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
            jsonPath("$.components.securitySchemes.jwtAccessCookie.description")
                .value(org.hamcrest.Matchers.containsString("HttpOnly")))
        .andExpect(
            jsonPath("$.components.securitySchemes.jwtAccessCookie.description")
                .value(org.hamcrest.Matchers.containsString("SameSite=Lax")))
        .andExpect(
            jsonPath("$.components.securitySchemes.jwtAccessCookie.description")
                .value(org.hamcrest.Matchers.containsString("jwt.cookie.secure")))
        .andExpect(
            jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
        .andExpect(
            jsonPath("$.paths['/api/v1/employees'].get.security[0].bearerAuth").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/employees'].get.security[1].jwtAccessCookie").exists())
        .andExpect(jsonPath("$.paths['/api/v1/login'].post.security").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/registration'].post.security").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/refresh'].post.security").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/logout'].post.security").doesNotExist())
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
            jsonPath("$.paths['/api/v1/projects/{id}'].put.description")
                .value(org.hamcrest.Matchers.containsString("владельцу проекта или ROLE_ADMIN")))
        .andExpect(
            jsonPath("$.paths['/api/v1/projects'].get.responses['403']").doesNotExist())
        .andExpect(
            jsonPath("$.paths['/api/v1/projects/{id}'].put.responses['403']").exists())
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
    JsonNode specification = objectMapper.readTree(response);
    JsonNode paths = specification.path("paths");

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
        JsonNode responses = operation.path("responses");
        Iterator<Map.Entry<String, JsonNode>> responseIterator = responses.fields();
        while (responseIterator.hasNext()) {
          Map.Entry<String, JsonNode> responseEntry = responseIterator.next();
          if (responseEntry.getKey().startsWith("2")) {
            continue;
          }
          String responseReference = responseEntry.getValue().path("$ref").asText();
          assertTrue(
              responseReference.startsWith("#/components/responses/"),
              endpoint + ": ошибка " + responseEntry.getKey() + " не использует общую схему");
          String componentName =
              responseReference.substring(responseReference.lastIndexOf('/') + 1);
          String errorSchemaReference =
              specification
                  .path("components")
                  .path("responses")
                  .path(componentName)
                  .path("content")
                  .path("application/json")
                  .path("schema")
                  .path("$ref")
                  .asText();
          assertTrue(
              "#/components/schemas/ApiErrorResponse".equals(errorSchemaReference),
              endpoint + ": ошибка " + responseEntry.getKey() + " имеет неверную схему");
        }

        for (String statusCode : List.of("405", "406", "500")) {
          assertTrue(
              responses.has(statusCode),
              endpoint + ": не задокументирован ответ " + statusCode);
        }
        if (!publicEndpoint) {
          assertTrue(responses.has("401"), endpoint + ": не задокументирован ответ 401");
        }
        if (operation.has("requestBody")) {
          assertTrue(responses.has("400"), endpoint + ": не задокументирована ошибка валидации");
          assertTrue(
              responses.has("415"),
              endpoint + ": не задокументирован неподдерживаемый формат запроса");
          assertTrue(
              operation.path("requestBody").path("required").asBoolean(),
              endpoint + ": тело запроса должно быть обязательным");
        }
        if (pathEntry.getKey().contains("{")) {
          assertTrue(responses.has("404"), endpoint + ": не задокументирован ответ 404");
        }
        if (publicEndpoint) {
          assertTrue(
              !operation.has("security") || operation.path("security").isEmpty(),
              endpoint + ": публичная операция не должна требовать JWT");
        } else {
          String security = operation.path("security").toString();
          assertTrue(
              security.contains("bearerAuth"),
              endpoint + ": не задокументирована Bearer-аутентификация");
          assertTrue(
              security.contains("jwtAccessCookie"),
              endpoint + ": не задокументирована cookie-аутентификация");
        }

        if (operation.has("requestBody")) {
          JsonNode jsonContent =
              operation.path("requestBody").path("content").path("application/json");
          assertTrue(
              jsonContent.path("examples").has("example"),
              endpoint + ": отсутствует пример JSON-запроса");
          assertExampleMatchesSchema(
              jsonContent.path("examples").path("example").path("value"),
              jsonContent.path("schema"),
              specification,
              endpoint);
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
        .andExpect(
            jsonPath("$.paths['/api/v1/login'].post.responses['401'].$ref")
                .value("#/components/responses/InvalidCredentials"))
        .andExpect(
            jsonPath("$.paths['/api/v1/refresh'].post.responses['401'].$ref")
                .value("#/components/responses/InvalidRefreshToken"))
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
  void openApi_shouldUseTypedSuccessEnvelopeForEveryJsonResponse() throws Exception {
    String response =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode specification = objectMapper.readTree(response);
    JsonNode paths = specification.path("paths");

    Iterator<Map.Entry<String, JsonNode>> pathIterator = paths.fields();
    while (pathIterator.hasNext()) {
      Map.Entry<String, JsonNode> pathEntry = pathIterator.next();
      Iterator<Map.Entry<String, JsonNode>> operationIterator = pathEntry.getValue().fields();
      while (operationIterator.hasNext()) {
        Map.Entry<String, JsonNode> operationEntry = operationIterator.next();
        JsonNode responses = operationEntry.getValue().path("responses");
        Iterator<Map.Entry<String, JsonNode>> responseIterator = responses.fields();
        while (responseIterator.hasNext()) {
          Map.Entry<String, JsonNode> responseEntry = responseIterator.next();
          if (!responseEntry.getKey().startsWith("2")) {
            continue;
          }

          JsonNode content = responseEntry.getValue().path("content");
          JsonNode jsonContent = content.path("application/json");
          if (jsonContent.isMissingNode()) {
            jsonContent = content.path("*/*");
          }
          if (jsonContent.isMissingNode()) {
            continue;
          }

          JsonNode properties = jsonContent.path("schema").path("properties");
          String context =
              responseEntry.getKey() + " " + operationEntry.getKey() + " " + pathEntry.getKey();
          assertTrue(properties.has("status"), context + ": отсутствует status");
          assertTrue(properties.has("timestamp"), context + ": отсутствует timestamp");
          assertTrue(!properties.has("errors"), context + ": errors не должно быть в success");
          if (properties.has("data")) {
            JsonNode dataSchema = properties.path("data");
            assertTrue(
                dataSchema.has("$ref")
                    || dataSchema.has("type")
                    || dataSchema.has("items")
                    || dataSchema.has("additionalProperties"),
                context + ": поле data не имеет типизированной схемы");
          }
          JsonNode successExample = jsonContent.path("examples").path("success").path("value");
          if (!successExample.isMissingNode()) {
            assertExampleMatchesSchema(
                successExample,
                jsonContent.path("schema"),
                specification,
                context + " success example");
          }
        }
      }
    }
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
    assertTrue(
        !schemas.path("ALSDTO").path("properties").has("controlModuleSpecifiedExactlyOnce"),
        "Внутренний валидатор управляющего модуля не должен попадать в схему ALSDTO");
    assertTrue(
        !schemas.path("ALSDTO").path("properties").has("moduleOrderValid"),
        "Внутренняя проверка физического порядка не должна попадать в схему ALSDTO");
    assertTrue(
        !schemas.path("EquipmentDTO").path("properties").has("purposeValid"),
        "Внутреннюю проверку назначения нельзя публиковать в схеме EquipmentDTO");
    assertTrue(
        !schemas.path("EquipmentDTO").path("properties").has("categoryCompatible"),
        "Внутреннюю проверку категории нельзя публиковать в схеме EquipmentDTO");
    assertTrue(
        !schemas.path("RegistrationDTO").path("properties").has("passwordConfirmationValid"),
        "Внутренний валидатор паролей не должен попадать в схему RegistrationDTO");
    assertTrue(
        !schemas.path("CreateEmployeeDTO").path("properties").has("passwordConfirmationValid"),
        "Внутренний валидатор паролей не должен попадать в схему CreateEmployeeDTO");
    assertTrue(
        !schemas.path("ChangePasswordDTO").path("properties").has("passwordConfirmationValid"),
        "Внутренний валидатор паролей не должен попадать в схему ChangePasswordDTO");
    assertRequiredFields(
        schemas.path("ALSDTO"),
        List.of("height", "depth", "upperFrame", "bottomFrame", "colorDoor", "colorBody"),
        "ALSDTO");
    assertRequiredFields(
        schemas.path("LBDTO"),
        List.of(
            "type", "height", "width", "depth", "upperFrame", "bottomFrame",
            "doorThickness", "countCells", "directionDoorOpening", "colorDoor", "colorBody"),
        "LBDTO");
    assertRequiredFields(
        schemas.path("LCDTO"),
        List.of("height", "depth", "upperFrame", "bottomFrame", "colorBody", "colorDoor"),
        "LCDTO");
    assertRequiredFields(
        schemas.path("LBCDTO"),
        List.of(
            "type", "height", "width", "depth", "upperFrame", "bottomFrame",
            "doorThickness", "countCells", "directionDoorOpening", "colorDoor", "colorBody"),
        "LBCDTO");

    assertRequiredFields(
        schemas.path("LoginRequest"), List.of("email", "password"), "LoginRequest");
    assertRequiredFields(
        schemas.path("RegistrationDTO"),
        List.of("firstName", "lastName", "email", "password", "confirmPassword"),
        "RegistrationDTO");
    assertRequiredFields(
        schemas.path("CreateEmployeeDTO"),
        List.of("firstName", "lastName", "email", "role", "password", "confirmPassword"),
        "CreateEmployeeDTO");
    assertRequiredFields(
        schemas.path("ChangePasswordDTO"),
        List.of("password", "confirmPassword"),
        "ChangePasswordDTO");
    assertRequiredFields(
        schemas.path("ProfileDTO"),
        List.of("firstName", "lastName", "email", "role"),
        "ProfileDTO");
    assertRequiredFields(
        schemas.path("ProjectDTO"), List.of("name", "company"), "ProjectDTO");
    assertRequiredFields(
        schemas.path("ALSModuleOrderDTO"), List.of("type", "index"), "ALSModuleOrderDTO");

    JsonNode equipmentSchema = schemas.path("EquipmentDTO");
    assertRequiredFields(equipmentSchema, List.of("functionalType", "purpose"), "EquipmentDTO");
    assertTrue(!isRequired(equipmentSchema, "category"));
    assertTrue(!isRequired(equipmentSchema, "name"));
    assertTrue(
        equipmentSchema
            .path("properties")
            .path("purpose")
            .path("description")
            .asText()
            .contains("ACCESS — RFID"),
        "Допустимые назначения оборудования должны быть описаны в схеме");

    JsonNode catalogRequest =
        specification
            .path("paths")
            .path("/api/v1/equipment")
            .path("post")
            .path("requestBody")
            .path("content")
            .path("application/json")
            .path("schema")
            .path("allOf");
    assertTrue(
        catalogRequest.isArray(),
        "Для каталога оборудования должна быть отдельная схема запроса");
    assertTrue(isRequired(catalogRequest.get(1), "category"));
    assertTrue(isRequired(catalogRequest.get(1), "name"));
    JsonNode catalogUpdateRequest =
        specification
            .path("paths")
            .path("/api/v1/equipment/{id}")
            .path("put")
            .path("requestBody")
            .path("content")
            .path("application/json")
            .path("schema")
            .path("allOf");
    assertTrue(catalogUpdateRequest.isArray());
    assertTrue(isRequired(catalogUpdateRequest.get(1), "category"));
    assertTrue(isRequired(catalogUpdateRequest.get(1), "name"));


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
            jsonPath("$.components.schemas.ProjectDTO.properties.company.maxLength").value(255))
        .andExpect(
            jsonPath("$.components.schemas.EquipmentDTO.properties.id.minimum").value(1))
        .andExpect(
            jsonPath("$.components.schemas.EquipmentDTO.properties.quantity.minimum").value(1))
        .andExpect(
            jsonPath("$.components.schemas.EquipmentDTO.properties.name.maxLength").value(255))
        .andExpect(
            jsonPath("$.components.schemas.EquipmentDTO.properties.purpose.maxLength").value(50))
        .andExpect(
            jsonPath("$.components.schemas.ALSDTO.properties.height.minimum").value(125))
        .andExpect(
            jsonPath("$.components.schemas.ALSDTO.properties.height.maximum").value(2300))
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.depth.minimum").value(170))
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.depth.maximum").value(900))
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.doorThickness.minimum").value(5))
        .andExpect(
            jsonPath("$.components.schemas.LBCDTO.properties.widthCell.minimum").value(200))
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.heightCell.minimum").value(85))
        .andExpect(
            jsonPath("$.components.schemas.LBCDTO.properties.heightCell.minimum").value(85))
        .andExpect(
            jsonPath("$.components.schemas.LCDTO.properties.height.minimum").value(600))
        .andExpect(
            jsonPath("$.components.schemas.LBDTO.properties.height.default").doesNotExist());
  }

  @Test
  void openApi_shouldDescribeLbcToLcOperationsWithoutRequestBodies() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.paths['/api/v1/alss/{alsId}/replace-lc'].post.requestBody")
                .doesNotExist())
        .andExpect(
            jsonPath("$.paths['/api/v1/alss/{alsId}/replace-lc'].post.description")
                .value(org.hamcrest.Matchers.containsString("Тело запроса не передаётся")))
        .andExpect(
            jsonPath("$.paths['/api/v1/alss/{alsId}/replace-lc'].post.responses['404']")
                .exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/alss/{alsId}/replace-lc'].post.parameters[0].schema.minimum")
                .value(1))
        .andExpect(
            jsonPath(
                "$.paths['/api/v1/projects/{projectId}/als/{alsId}/replace-lc'].post.requestBody")
                .doesNotExist())
        .andExpect(
            jsonPath(
                "$.paths['/api/v1/projects/{projectId}/als/{alsId}/replace-lc'].post.description")
                .value(org.hamcrest.Matchers.containsString("Тело запроса не передаётся")))
        .andExpect(
            jsonPath(
                "$.paths['/api/v1/projects/{projectId}/als/{alsId}/replace-lc']"
                    + ".post.responses['404']")
                .exists());
  }

  private static void assertRequiredFields(
      JsonNode schema, List<String> fields, String schemaName) {
    for (String field : fields) {
      assertTrue(
          isRequired(schema, field),
          schemaName + ": поле " + field + " должно быть обязательным");
    }
  }

  private static boolean isRequired(JsonNode schema, String field) {
    JsonNode required = schema.path("required");
    if (!required.isArray()) {
      return false;
    }
    for (JsonNode requiredField : required) {
      if (field.equals(requiredField.asText())) {
        return true;
      }
    }
    return false;
  }

  private void assertExampleMatchesSchema(
      JsonNode example, JsonNode schema, JsonNode specification, String context) {
    JsonNode effectiveSchema = schema;
    if (schema.hasNonNull("$ref")) {
      effectiveSchema = specification.at(schema.path("$ref").asText().substring(1));
      assertTrue(!effectiveSchema.isMissingNode(), context + ": схема примера не найдена");
    }

    JsonNode allOf = effectiveSchema.path("allOf");
    if (allOf.isArray()) {
      for (JsonNode part : allOf) {
        assertExampleMatchesSchema(example, part, specification, context);
      }
      return;
    }

    JsonNode allowedValues = effectiveSchema.path("enum");
    if (allowedValues.isArray()) {
      boolean allowed =
          java.util.stream.StreamSupport.stream(allowedValues.spliterator(), false)
              .anyMatch(example::equals);
      assertTrue(allowed, context + ": значение не входит в enum: " + example);
    }

    if (example.isObject()) {
      JsonNode properties = effectiveSchema.path("properties");
      Iterator<Map.Entry<String, JsonNode>> fields = example.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        JsonNode fieldSchema = properties.path(field.getKey());
        if (fieldSchema.isMissingNode()) {
          fieldSchema = effectiveSchema.path("additionalProperties");
        }
        assertTrue(
            !fieldSchema.isMissingNode(),
            context + ": поле " + field.getKey() + " отсутствует в схеме DTO");
        assertExampleMatchesSchema(
            field.getValue(), fieldSchema, specification, context + "." + field.getKey());
      }

      JsonNode required = effectiveSchema.path("required");
      if (required.isArray()) {
        for (JsonNode requiredField : required) {
          assertTrue(
              example.has(requiredField.asText()),
              context + ": отсутствует обязательное поле " + requiredField.asText());
        }
      }
      return;
    }

    if (example.isArray() && effectiveSchema.has("items")) {
      for (int index = 0; index < example.size(); index++) {
        assertExampleMatchesSchema(
            example.get(index),
            effectiveSchema.path("items"),
            specification,
            context + "[" + index + "]");
      }
      return;
    }

    if (example.isTextual()) {
      JsonNode pattern = effectiveSchema.get("pattern");
      if (pattern != null && pattern.isTextual()) {
        assertTrue(
            java.util.regex.Pattern.matches(pattern.asText(), example.asText()),
            context + ": значение не соответствует pattern " + pattern.asText());
      }
      JsonNode minLength = effectiveSchema.get("minLength");
      if (minLength != null) {
        assertTrue(
            example.asText().length() >= minLength.asInt(),
            context + ": длина меньше minLength");
      }
      JsonNode maxLength = effectiveSchema.get("maxLength");
      if (maxLength != null) {
        assertTrue(
            example.asText().length() <= maxLength.asInt(),
            context + ": длина превышает maxLength");
      }
    }

    if (example.isNumber()) {
      JsonNode minimum = effectiveSchema.get("minimum");
      if (minimum != null) {
        assertTrue(
            example.doubleValue() >= minimum.doubleValue(),
            context + ": значение меньше minimum");
      }
      JsonNode maximum = effectiveSchema.get("maximum");
      if (maximum != null) {
        assertTrue(
            example.doubleValue() <= maximum.doubleValue(),
            context + ": значение превышает maximum");
      }
    }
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
