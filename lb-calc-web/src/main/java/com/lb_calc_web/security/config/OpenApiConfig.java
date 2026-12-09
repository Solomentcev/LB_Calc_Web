package com.lb_calc_web.security.config;

import com.lb_calc_web.domain.configuration.SizeBounds;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

/** Единая конфигурация OpenAPI и общих контрактов ошибок REST API. */
@Configuration
@OpenAPIDefinition(
    info =
        @Info(
            title = "LB Calc Web API",
            version = "v1",
            description =
                """
                REST API приложения LB Calc Web для работы с проектами,
                конфигурациями автоматизированных камер хранения, модулями
                и оборудованием, а также для управления учётными записями.

                Защищённые операции принимают JWT access token в заголовке
                Authorization: Bearer <token> или в cookie jwtAccess.
                При истёкшем access token фильтр может автоматически обновить
                пару токенов, если передан refresh token в заголовке Refresh-Token
                или cookie jwtRefresh. Для REST-ответа новые токены возвращаются
                в заголовках Authorization и Refresh-Token. Явная операция
                /api/v1/refresh принимает refresh token только в заголовке
                Refresh-Token и возвращает пару токенов в JSON.

                REST-вход и обновление токенов возвращают токены в теле ответа;
                MVC-вход использует HttpOnly cookie. Cookie jwtAccess и jwtRefresh
                имеют атрибуты HttpOnly, SameSite=Lax и Path=/. Флаг Secure задаётся
                параметром jwt.cookie.secure; если он не задан, используется значение
                server.ssl.enabled. Операции входа, регистрации, обновления токена и
                выхода доступны без access token.

                Геометрические размеры передаются в миллиметрах. Обязательность
                и ограничения полей указаны в схемах DTO.
                """))
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "JWT access token. Передавать в заголовке Authorization: Bearer <token>.")
@SecurityScheme(
    name = "jwtAccessCookie",
    type = SecuritySchemeType.APIKEY,
    in = SecuritySchemeIn.COOKIE,
    paramName = "jwtAccess",
    description =
        "HttpOnly cookie jwtAccess; SameSite=Lax; Path=/; Secure определяется "
            + "параметром jwt.cookie.secure и по умолчанию следует server.ssl.enabled.")
public class OpenApiConfig {

  private static final String ERROR_SCHEMA = "ApiErrorResponse";

  /** Добавляет к каждой операции общие ошибки, применимые к её HTTP-контракту. */
  @Bean
  public OpenApiCustomizer restApiErrorResponses() {
    return openApi -> {
      if (openApi.getComponents() == null) {
        openApi.setComponents(new io.swagger.v3.oas.models.Components());
      }
      openApi.getComponents().addSchemas(ERROR_SCHEMA, errorSchema());
      openApi
          .getComponents()
          .addResponses(
              "BadRequest",
              errorResponse(
                  "Некорректный запрос или ошибка проверки входных данных.",
                  true,
                  "Некорректный запрос"));
      openApi
          .getComponents()
          .addResponses(
              "Unauthorized",
              errorResponse(
                  "Для выполнения операции требуется аутентификация.",
                  false,
                  "Требуется аутентификация"));
      openApi
          .getComponents()
          .addResponses(
              "InvalidCredentials",
              errorResponse("Учётные данные для входа неверны.", false, "Неверные учётные данные"));
      openApi
          .getComponents()
          .addResponses(
              "InvalidRefreshToken",
              errorResponse(
                  "Refresh token недействителен или просрочен.",
                  false,
                  "Недействительный или просроченный токен"));
      openApi
          .getComponents()
          .addResponses(
              "Forbidden",
              errorResponse(
                  "Недостаточно прав для выполнения операции.",
                  false,
                  "Недостаточно прав для выполнения операции"));
      openApi
          .getComponents()
          .addResponses(
              "NotFound",
              errorResponse(
                  "Запрашиваемый объект или вложенный ресурс не найден.",
                  false,
                  "Запрашиваемый объект не найден"));
      openApi
          .getComponents()
          .addResponses(
              "MethodNotAllowed",
              errorResponse(
                  "HTTP-метод не поддерживается для указанного ресурса.",
                  false,
                  "HTTP-метод не поддерживается"));
      openApi
          .getComponents()
          .addResponses(
              "Conflict",
              errorResponse(
                  "Операция конфликтует с текущим состоянием данных.",
                  false,
                  "Операцию невозможно выполнить из-за текущего состояния данных"));
      openApi
          .getComponents()
          .addResponses(
              "UnsupportedMediaType",
              errorResponse(
                  "Формат содержимого запроса не поддерживается.",
                  false,
                  "Формат содержимого запроса не поддерживается"));
      openApi
          .getComponents()
          .addResponses(
              "NotAcceptable",
              errorResponse(
                  "Формат ответа не поддерживается.",
                  false,
                  "Формат ответа не поддерживается"));
      openApi
          .getComponents()
          .addResponses(
              "InternalServerError",
              errorResponse(
                  "При обработке запроса произошла внутренняя ошибка сервера.",
                  false,
                  "Внутренняя ошибка сервера"));

      if (openApi.getPaths() == null) {
        return;
      }
      openApi
          .getPaths()
          .forEach(
              (path, pathItem) ->
                  pathItem
                      .readOperationsMap()
                      .forEach(
                          (method, operation) -> {
                            for (String status :
                                List.of(
                                    "400", "401", "403", "404", "405",
                                    "406", "409", "415", "500")) {
                              ApiResponse response = operation.getResponses().get(status);
                              if (response != null && response.get$ref() == null) {
                                operation.getResponses().remove(status);
                              }
                            }
                            addRequestExample(path, method.name(), operation);
                            documentEquipmentCatalogRequest(path, method.name(), operation);
                            documentOperationDescription(path, method.name(), operation);
                            documentAuthorizationDescription(path, method.name(), operation);
                            documentPathParameters(operation);
                            if (!isPublicAuthenticationEndpoint(path)) {
                              operation.addSecurityItem(
                                  new SecurityRequirement().addList("bearerAuth"));
                              operation.addSecurityItem(
                                  new SecurityRequirement().addList("jwtAccessCookie"));
                              operation
                                  .getResponses()
                                  .forEach(
                                      (status, response) -> {
                                        if (status.startsWith("2")) {
                                          response.addHeaderObject(
                                              "Authorization",
                                              new Header()
                                                  .description(
                                                      "Новый access token при автоматическом"
                                                          + " обновлении JWT.")
                                                  .schema(new StringSchema()));
                                          response.addHeaderObject(
                                              "Refresh-Token",
                                              new Header()
                                                  .description(
                                                      "Новый refresh token при автоматическом"
                                                          + " обновлении JWT.")
                                                  .schema(new StringSchema()));
                                        }
                                      });
                            }
                            operation
                                .getResponses()
                                .forEach(
                                    (status, response) -> {
                                      if (status.startsWith("2")
                                          && (response.getDescription() == null
                                              || response.getDescription().isBlank())) {
                                        response.setDescription(
                                            "Успешный ответ. Поле data содержит типизированный"
                                                + " результат операции.");
                                      }
                                    });
                            for (String status :
                                applicableErrors(
                                    path, method.name(), operation.getRequestBody() != null)) {
                              if (!operation.getResponses().containsKey(status)) {
                                operation
                                    .getResponses()
                                    .addApiResponse(
                                        status,
                                        new ApiResponse()
                                            .$ref(
                                                "#/components/responses/"
                                                    + responseName(status, path)));
                              }
                            }
                          }));
      // Удаляем generic-схему, в которой тип data зависит от первого обработанного DTO.
      openApi.getComponents().getSchemas().remove("ApiResponse");
    };
  }

  /**
   * Добавляет к числовым полям DTO фактические базовые геометрические диапазоны из SizeBounds.
   */
  @Bean
  public OpenApiCustomizer geometryBoundsSchemas(SizeBounds bounds) {
    return openApi -> {
      if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
        return;
      }
      Map<String, Schema> schemas = openApi.getComponents().getSchemas();
      setRange(schemas, "ALSDTO", "height", bounds.getHeightMin(), bounds.getHeightMax());
      setRange(schemas, "ALSDTO", "depth", bounds.getDepthMin(), bounds.getDepthMax());
      setRange(
          schemas, "ALSDTO", "upperFrame", bounds.getUpperFrameMin(), bounds.getUpperFrameMax());
      setRange(
          schemas, "ALSDTO", "bottomFrame", bounds.getBottomFrameMin(), bounds.getBottomFrameMax());

      for (String dto : List.of("LBDTO", "LBCDTO")) {
        setRange(schemas, dto, "height", bounds.getHeightMin(), bounds.getHeightMax());
        setRange(schemas, dto, "width", bounds.getWidthMin(), bounds.getWidthMax());
        setRange(schemas, dto, "depth", bounds.getDepthMin(), bounds.getDepthMax());
        setRange(
            schemas, dto, "upperFrame", bounds.getUpperFrameMin(), bounds.getUpperFrameMax());
        setRange(
            schemas, dto, "bottomFrame", bounds.getBottomFrameMin(), bounds.getBottomFrameMax());
        setRange(
            schemas,
            dto,
            "doorThickness",
            bounds.getDoorThicknessMin(),
            bounds.getDoorThicknessMax());
        setRange(schemas, dto, "countCells", bounds.getCountCellsMin(), bounds.getCountCellsMax());
        setRange(schemas, dto, "heightCell", bounds.getHeightCellMin(), null);
        setRange(schemas, dto, "depthCell", bounds.getDepthCellMin(), bounds.getDepthCellMax());
      }
      setRange(schemas, "LBDTO", "widthCell", bounds.getWidthCellMin(), null);
      setRange(schemas, "LBCDTO", "widthCell", bounds.getLbcStorageCellMinWidth(), null);
      setRange(schemas, "LCDTO", "height", bounds.getHeightLcMin(), bounds.getHeightMax());
      setRange(schemas, "LCDTO", "depth", bounds.getDepthMin(), bounds.getDepthMax());
      setRange(
          schemas, "LCDTO", "upperFrame", bounds.getUpperFrameMin(), bounds.getUpperFrameMax());
      setRange(
          schemas, "LCDTO", "bottomFrame", bounds.getBottomFrameMin(), bounds.getBottomFrameMax());
    };
  }

  private static void setRange(
      Map<String, Schema> schemas, String dtoName, String field, Integer min, Integer max) {
    Schema dto = schemas.get(dtoName);
    if (dto == null || dto.getProperties() == null) {
      return;
    }
    Schema<?> property = (Schema<?>) dto.getProperties().get(field);
    if (property == null) {
      return;
    }
    if (min != null) {
      property.setMinimum(BigDecimal.valueOf(min));
    }
    if (max != null) {
      property.setMaximum(BigDecimal.valueOf(max));
    }
  }

  /**
   * Формирует схему успешного ответа по фактическому generic-типу метода REST-контроллера.
   */
  @Bean
  public OperationCustomizer typedSuccessResponseSchemas() {
    return (operation, handlerMethod) -> {
      Type payloadType = apiResponsePayload(handlerMethod);
      if (payloadType == null) {
        return operation;
      }

      Schema<?> responseSchema = successResponseSchema(payloadType);
      if (operation.getResponses() != null) {
        operation
            .getResponses()
            .forEach(
                (status, response) -> {
                  if (status.startsWith("2") && response.getContent() != null) {
                    response
                        .getContent()
                        .values()
                        .forEach(
                            mediaType -> {
                              mediaType.setSchema(responseSchema);
                              mediaType.addExamples(
                                  "success",
                                  new Example()
                                      .summary("Пример успешного ответа")
                                      .value(successResponseExample(payloadType)));
                            });
                  }
                });
      }
      return operation;
    };
  }

  /** Создаёт пример обёртки успешного ответа с данными того же типа, что возвращает метод. */
  private static Map<String, Object> successResponseExample(Type payloadType) {
    Map<String, Object> example = new LinkedHashMap<>();
    example.put("status", "success");
    if (!isVoid(payloadType)) {
      example.put("data", payloadExample(payloadType));
    }
    example.put("timestamp", "2026-12-07");
    return example;
  }

  private static Object payloadExample(Type payloadType) {
    if (payloadType instanceof ParameterizedType parameterizedType) {
      Type rawType = parameterizedType.getRawType();
      if (rawType instanceof Class<?> rawClass && Collection.class.isAssignableFrom(rawClass)) {
        Type itemType =
            parameterizedType.getActualTypeArguments().length == 0
                ? Object.class
                : parameterizedType.getActualTypeArguments()[0];
        return List.of(payloadExample(itemType));
      }
      if (rawType instanceof Class<?> rawClass && Map.class.isAssignableFrom(rawClass)) {
        Type valueType =
            parameterizedType.getActualTypeArguments().length < 2
                ? Object.class
                : parameterizedType.getActualTypeArguments()[1];
        return Map.of("1", payloadExample(valueType));
      }
      return payloadExample(rawType);
    }
    if (!(payloadType instanceof Class<?> typeClass)) {
      return Map.of();
    }
    return switch (typeClass.getSimpleName()) {
      case "JwtResponse" ->
          Map.of(
              "accessToken", "eyJhbGciOiJIUzI1NiJ9.access-token",
              "refreshToken", "eyJhbGciOiJIUzI1NiJ9.refresh-token");
      case "EmployeeDTO", "ProfileDTO" -> employeeExample();
      case "ProjectDTO" ->
          Map.of(
              "id", 15,
              "name", "Камера хранения для бизнес-центра",
              "company", "ООО Ромашка",
              "createdAt", "2026-12-07",
              "updatedAt", "2026-12-07",
              "alsList", List.of());
      case "ALSDTO" -> alsResponseExample();
      case "LCDTO" -> lcResponseExample();
      case "LBDTO" -> lbResponseExample();
      case "LBCDTO" -> lbcResponseExample();
      case "EquipmentDTO" -> equipmentResponseExample();
      case "String" -> "ACTIVE";
      case "Long", "Integer", "int", "long" -> 1;
      case "Boolean", "boolean" -> true;
      default -> typeClass.isEnum() ? typeClass.getEnumConstants()[0].toString() : Map.of();
    };
  }

  private static Map<String, Object> employeeExample() {
    return Map.of(
        "id", 42,
        "firstName", "Иван",
        "lastName", "Иванов",
        "email", "employee@example.com",
        "registrationDate", "2026-12-07",
        "role", "ROLE_MANAGER");
  }

  private static Map<String, Object> alsResponseExample() {
    return Map.ofEntries(
        Map.entry("id", 10),
        Map.entry("height", 1940),
        Map.entry("depth", 500),
        Map.entry("upperFrame", 50),
        Map.entry("bottomFrame", 50),
        Map.entry("colorBody", "Gray"),
        Map.entry("colorDoor", "White"),
        Map.entry("lc", lcResponseExample()),
        Map.entry("lbList", List.of(lbResponseExample())),
        Map.entry(
            "moduleOrder",
            List.of(Map.of("type", "LB", "index", 0), Map.of("type", "LC", "index", 0))));
  }

  private static Map<String, Object> lcResponseExample() {
    Map<String, Object> example = new LinkedHashMap<>(lcExample());
    example.put("id", 11);
    example.put("name", "LC");
    return example;
  }

  private static Map<String, Object> lbResponseExample() {
    Map<String, Object> example = new LinkedHashMap<>(lbExample());
    example.put("id", 12);
    example.put("name", "LB");
    return example;
  }

  private static Map<String, Object> lbcResponseExample() {
    Map<String, Object> example = new LinkedHashMap<>(lbcExample());
    example.put("id", 13);
    example.put("name", "LBC");
    example.put("heightCell", 550);
    example.put("widthCell", 450);
    example.put("depthCell", 500);
    return example;
  }

  private static Map<String, Object> equipmentResponseExample() {
    Map<String, Object> example = new LinkedHashMap<>(equipmentExample());
    example.put("id", 21);
    example.put("quantity", 1);
    return example;
  }

  private static Type apiResponsePayload(HandlerMethod handlerMethod) {
    Type returnType = handlerMethod.getMethod().getGenericReturnType();
    if (!(returnType instanceof ParameterizedType responseEntity)
        || responseEntity.getRawType() != org.springframework.http.ResponseEntity.class) {
      return null;
    }

    Type bodyType = responseEntity.getActualTypeArguments()[0];
    if (!(bodyType instanceof ParameterizedType apiResponse)
        || apiResponse.getRawType() != com.lb_calc_web.controller.api.response.ApiResponse.class) {
      return null;
    }
    return apiResponse.getActualTypeArguments()[0];
  }

  private static Schema<?> successResponseSchema(Type payloadType) {
    Schema<?> schema =
        new Schema<>()
            .type("object")
            .description(
                "Успешный REST-ответ. Тип поля data соответствует результату конкретной операции.")
            .addProperty(
                "status",
                new StringSchema()
                    .description("Статус обработки запроса.")
                    ._enum(List.of("success"))
                    .example("success"))
            .addProperty(
                "message",
                new StringSchema().description("Сообщение о результате выполнения операции."))
            .addProperty(
                "timestamp",
                new StringSchema()
                    .format("date")
                    .description("Дата формирования ответа.")
                    .example("2026-12-07"))
            ;

    if (!isVoid(payloadType)) {
      schema.addProperty(
          "data",
          dataSchema(payloadType)
              .description(
                  "Полезная нагрузка. Типизирована по возвращаемому значению метода контроллера."));
      schema.addRequiredItem("data");
    }
    schema.addRequiredItem("status");
    schema.addRequiredItem("timestamp");
    return schema;
  }

  private static boolean isVoid(Type type) {
    return type == Void.class || type == void.class;
  }

  private static Schema<?> dataSchema(Type type) {
    if (type instanceof ParameterizedType parameterizedType) {
      Type rawType = parameterizedType.getRawType();
      if (rawType instanceof Class<?> rawClass && Collection.class.isAssignableFrom(rawClass)) {
        Type itemType =
            parameterizedType.getActualTypeArguments().length == 0
                ? Object.class
                : parameterizedType.getActualTypeArguments()[0];
        return new ArraySchema().items(dataSchema(itemType));
      }
      if (rawType instanceof Class<?> rawClass && Map.class.isAssignableFrom(rawClass)) {
        Type valueType =
            parameterizedType.getActualTypeArguments().length < 2
                ? Object.class
                : parameterizedType.getActualTypeArguments()[1];
        return new Schema<>().type("object").additionalProperties(dataSchema(valueType));
      }
      return dataSchema(rawType);
    }
    if (type instanceof WildcardType wildcardType) {
      Type[] upperBounds = wildcardType.getUpperBounds();
      return upperBounds.length == 0 ? new Schema<>().type("object") : dataSchema(upperBounds[0]);
    }
    if (!(type instanceof Class<?> typeClass)) {
      return new Schema<>().type("object");
    }
    if (typeClass == String.class || typeClass == Character.class || typeClass == char.class) {
      return new StringSchema();
    }
    if (typeClass == Boolean.class || typeClass == boolean.class) {
      return new BooleanSchema();
    }
    if (typeClass == Integer.class
        || typeClass == int.class
        || typeClass == Short.class
        || typeClass == short.class) {
      return new IntegerSchema().format("int32");
    }
    if (typeClass == Long.class || typeClass == long.class) {
      return new IntegerSchema().format("int64");
    }
    if (typeClass.isEnum()) {
      return new StringSchema()
          ._enum(
              java.util.Arrays.stream(typeClass.getEnumConstants()).map(Object::toString).toList());
    }
    if (typeClass.isArray()) {
      return new ArraySchema().items(dataSchema(typeClass.getComponentType()));
    }
    return new Schema<>().$ref("#/components/schemas/" + typeClass.getSimpleName());
  }

  /** Добавляет исполнимый пример JSON для известных типов входных DTO. */
  private static void addRequestExample(
      String path, String method, io.swagger.v3.oas.models.Operation operation) {
    if (operation.getRequestBody() == null || operation.getRequestBody().getContent() == null) {
      return;
    }
    Object example = requestExample(path, method);
    if (example == null) {
      return;
    }

    operation
        .getRequestBody()
        .setDescription(
            "Тело запроса в формате JSON. Ограничения и допустимые значения полей приведены в схеме"
                + " DTO.");
    operation
        .getRequestBody()
        .getContent()
        .forEach(
            (mediaType, content) ->
                content.addExamples(
                    "example", new Example().summary("Пример корректного запроса").value(example)));
  }

  private static Object requestExample(String path, String method) {
    String key = method + " " + path;
    if ("POST /api/v1/login".equals(key)) {
      return Map.of("email", "user@example.com", "password", "StrongPassword123");
    }
    if ("POST /api/v1/registration".equals(key)) {
      return Map.ofEntries(
          Map.entry("firstName", "Иван"),
          Map.entry("lastName", "Иванов"),
          Map.entry("email", "user@example.com"),
          Map.entry("password", "StrongPassword123"),
          Map.entry("confirmPassword", "StrongPassword123"));
    }
    if ("POST /api/v1/employees".equals(key)) {
      return Map.ofEntries(
          Map.entry("firstName", "Иван"),
          Map.entry("lastName", "Иванов"),
          Map.entry("email", "employee@example.com"),
          Map.entry("role", "ROLE_MANAGER"),
          Map.entry("password", "StrongPassword123"),
          Map.entry("confirmPassword", "StrongPassword123"));
    }
    if ("PUT /api/v1/employees/{id}".equals(key)
        || "PUT /api/v1/employees/profiles/{id}".equals(key)) {
      return Map.of(
          "firstName", "Иван",
          "lastName", "Иванов",
          "email", "employee@example.com",
          "role", "ROLE_MANAGER");
    }
    if ("PUT /api/v1/employees/me/password".equals(key)
        || "PUT /api/v1/employees/{id}/password".equals(key)) {
      return Map.of(
          "password", "NewStrongPassword123",
          "confirmPassword", "NewStrongPassword123");
    }
    if ("POST /api/v1/equipment".equals(key) || "PUT /api/v1/equipment/{id}".equals(key)) {
      return equipmentExample();
    }
    if ("POST /api/v1/projects".equals(key) || "PUT /api/v1/projects/{id}".equals(key)) {
      return Map.of(
          "name", "Камера хранения для бизнес-центра",
          "company", "ООО Ромашка",
          "alsList", List.of(alsExample()));
    }
    if ("POST /api/v1/alss".equals(key)
        || "PUT /api/v1/alss/{id}".equals(key)
        || "PUT /api/v1/projects/{projectId}/als/{alsId}".equals(key)) {
      return alsExample();
    }
    if ("POST /api/v1/lbs".equals(key) || "PUT /api/v1/lbs/{id}".equals(key)
        || "PUT /api/v1/alss/{alsId}/lb/{lbId}".equals(key)
        || "PUT /api/v1/projects/{projectId}/als/{alsId}/lb/{lbId}".equals(key)) {
      return lbExample();
    }
    if ("POST /api/v1/lcs".equals(key) || "PUT /api/v1/lcs/{id}".equals(key)
        || "PUT /api/v1/alss/{alsId}/lc/{lcId}".equals(key)
        || "PUT /api/v1/projects/{projectId}/als/{alsId}/lc/{lcId}".equals(key)) {
      return lcExample();
    }
    if ("POST /api/v1/lbcs".equals(key) || "PUT /api/v1/lbcs/{id}".equals(key)
        || "PUT /api/v1/alss/{alsId}/lbc/{lbcId}".equals(key)
        || "PUT /api/v1/projects/{projectId}/als/{alsId}/lbc/{lbcId}".equals(key)) {
      return lbcExample();
    }
    return null;
  }

  private static Map<String, Object> equipmentExample() {
    return Map.ofEntries(
        Map.entry("functionalType", "ACCESS"),
        Map.entry("purpose", "BAR_CODE"),
        Map.entry("category", "BAR_READER"),
        Map.entry("name", "Сканер штрихкода"),
        Map.entry("description", "Считыватель штрихкодов для выдачи заказов"),
        Map.entry("width", 80),
        Map.entry("height", 120),
        Map.entry("depth", 60));
  }

  private static Map<String, Object> lbExample() {
    return Map.ofEntries(
        Map.entry("type", "TYPE1"),
        Map.entry("height", 1940),
        Map.entry("width", 500),
        Map.entry("depth", 500),
        Map.entry("upperFrame", 50),
        Map.entry("bottomFrame", 50),
        Map.entry("doorThickness", 20),
        Map.entry("countCells", 3),
        Map.entry("directionDoorOpening", "LEFT"),
        Map.entry("colorBody", "Blue"),
        Map.entry("colorDoor", "White"));
  }

  private static Map<String, Object> lcExample() {
    return Map.ofEntries(
        Map.entry("height", 1940),
        Map.entry("width", 350),
        Map.entry("depth", 500),
        Map.entry("upperFrame", 50),
        Map.entry("bottomFrame", 50),
        Map.entry("colorBody", "Gray"),
        Map.entry("colorDoor", "White"),
        Map.entry(
            "functionalConfiguration",
            Map.of(
                "display", "INCH_10",
                "access", List.of("PIN"),
                "payment", "NONE",
                "printer", "ABSENT")),
        Map.entry("selectedEquipment", List.of()));
  }

  private static Map<String, Object> lbcExample() {
    Map<String, Object> example = new LinkedHashMap<>(lbExample());
    example.put(
        "functionalConfiguration",
        Map.of(
            "display", "INCH_10",
            "access", List.of("PIN"),
            "payment", "NONE",
            "printer", "ABSENT"));
    example.put("selectedEquipment", List.of());
    return example;
  }

  private static Map<String, Object> alsExample() {
    return Map.ofEntries(
        Map.entry("height", 1940),
        Map.entry("depth", 500),
        Map.entry("upperFrame", 50),
        Map.entry("bottomFrame", 50),
        Map.entry("colorBody", "Gray"),
        Map.entry("colorDoor", "White"),
        Map.entry("positionControlModule", "RIGHT"),
        Map.entry("lc", lcExample()),
        Map.entry("lbList", List.of(lbExample())),
        Map.entry(
            "moduleOrder",
            List.of(Map.of("type", "LB", "index", 0), Map.of("type", "LC", "index", 0))));
  }

  private static void documentAuthorizationDescription(
      String path, String method, io.swagger.v3.oas.models.Operation operation) {
    if (isPublicAuthenticationEndpoint(path)) {
      return;
    }

    String accessDescription;
    if (isAdminOnlyEndpoint(path)) {
      accessDescription = "Доступ: требуется роль ROLE_ADMIN.";
    } else if (isProjectModification(path, method)) {
      accessDescription =
          "Доступ: требуется аутентификация; изменение доступно владельцу проекта или ROLE_ADMIN.";
    } else {
      accessDescription = "Доступ: требуется аутентификация.";
    }

    String description = operation.getDescription();
    operation.setDescription(
        (description == null || description.isBlank() ? "" : description + "\n\n")
            + accessDescription);
  }

  private static boolean isConflictPossible(String path, String method) {
    if (path.startsWith("/api/v1/employees")) {
      return ("/api/v1/employees".equals(path) && "POST".equals(method))
          || ("/api/v1/employees/{id}".equals(path) && "PUT".equals(method));
    }
    return List.of("POST", "PUT", "PATCH", "DELETE").contains(method)
        && !path.endsWith("/export");
  }

  private static boolean isProjectModification(String path, String method) {
    if (!path.startsWith("/api/v1/projects") || path.endsWith("/export")) {
      return false;
    }
    return List.of("PUT", "DELETE").contains(method)
        || ("POST".equals(method) && path.contains("/als"));
  }

  private static boolean isAdminOnlyEndpoint(String path) {
    return path.startsWith("/api/v1/equipment")
        || (path.startsWith("/api/v1/employees")
            && !List.of(
                "/api/v1/employees/me",
                "/api/v1/employees/profiles",
                "/api/v1/employees/profiles/{id}",
                "/api/v1/employees/me/password")
                .contains(path));
  }

  private static boolean isPublicAuthenticationEndpoint(String path) {
    return List.of(
            "/api/v1/login",
            "/api/v1/registration",
            "/api/v1/refresh",
            "/api/v1/logout")
        .contains(path);
  }

  private static List<String> applicableErrors(String path, String method, boolean hasRequestBody) {
    List<String> errors = new java.util.ArrayList<>();
    boolean authenticationEndpoint =
        "/api/v1/login".equals(path)
            || "/api/v1/registration".equals(path)
            || "/api/v1/refresh".equals(path)
            || "/api/v1/logout".equals(path);

    if (authenticationEndpoint) {
      switch (path) {
        case "/api/v1/login" -> errors.addAll(List.of("400", "401", "415"));
        case "/api/v1/registration" -> errors.addAll(List.of("400", "409", "415"));
        case "/api/v1/refresh" -> errors.addAll(List.of("400", "401"));
        default -> {
          // Выход не требует access token и не содержит ошибок аутентификации.
        }
      }
    } else {
      errors.add("401");
      if (isAdminOnlyEndpoint(path) || isProjectModification(path, method)) {
        errors.add("403");
      }
      if (hasRequestBody || path.contains("{")) {
        errors.add("400");
      }
      if (path.contains("{") || mayReferenceEquipment(path, method, hasRequestBody)) {
        errors.add("404");
      }
      if (isConflictPossible(path, method)) {
        errors.add("409");
      }
      if (hasRequestBody) {
        errors.add("415");
      }
    }

    errors.addAll(List.of("405", "406", "500"));
    return errors;
  }

  /**
   * Определяет операции, в теле которых передаются идентификаторы существующих моделей
   * оборудования.
   */
  private static boolean mayReferenceEquipment(String path, String method, boolean hasRequestBody) {
    if (!hasRequestBody || !List.of("POST", "PUT").contains(method)) {
      return false;
    }
    return path.startsWith("/api/v1/alss")
        || path.startsWith("/api/v1/lbs")
        || path.startsWith("/api/v1/lcs")
        || path.startsWith("/api/v1/lbcs")
        || path.startsWith("/api/v1/projects");
  }

  private static String responseName(String status, String path) {
    if ("401".equals(status) && "/api/v1/login".equals(path)) {
      return "InvalidCredentials";
    }
    if ("401".equals(status) && "/api/v1/refresh".equals(path)) {
      return "InvalidRefreshToken";
    }
    return switch (status) {
      case "400" -> "BadRequest";
      case "401" -> "Unauthorized";
      case "403" -> "Forbidden";
      case "404" -> "NotFound";
      case "405" -> "MethodNotAllowed";
      case "406" -> "NotAcceptable";
      case "409" -> "Conflict";
      case "415" -> "UnsupportedMediaType";
      case "500" -> "InternalServerError";
      default -> throw new IllegalArgumentException("Неизвестный HTTP-статус: " + status);
    };
  }

  /**
   * Уточняет схему запросов каталога оборудования: в каталоге обязательны категория и название,
   * тогда как при выборе модели во вложенной комплектации эти поля могут отсутствовать.
   */
  private static void documentEquipmentCatalogRequest(
      String path, String method, io.swagger.v3.oas.models.Operation operation) {
    if (!path.startsWith("/api/v1/equipment")
        || !List.of("POST", "PUT").contains(method)
        || operation.getRequestBody() == null
        || operation.getRequestBody().getContent() == null) {
      return;
    }

    operation
        .getRequestBody()
        .getContent()
        .values()
        .forEach(
            mediaType -> {
              Schema<?> baseSchema = mediaType.getSchema();
              if (baseSchema == null) {
                return;
              }
              Schema<?> catalogFields =
                  new Schema<>()
                      .type("object")
                      .addProperty("category", new StringSchema())
                      .addProperty("name", new StringSchema())
                      .additionalProperties(true)
                      .required(List.of("category", "name"));
              mediaType.setSchema(
                  new ComposedSchema().addAllOfItem(baseSchema).addAllOfItem(catalogFields));
            });
  }

  /** Заполняет назначение каждой операции, если оно не задано непосредственно в контроллере. */
  private static void documentOperationDescription(
      String path, String method, io.swagger.v3.oas.models.Operation operation) {
    if (operation.getDescription() != null && !operation.getDescription().isBlank()) {
      return;
    }
    String description = operationDescription(method, path);
    if (description != null) {
      operation.setDescription(description);
    }
  }

  private static String operationDescription(String method, String path) {
    return switch (method + " " + path) {
      case "GET /api/v1/projects" ->
          "Возвращает список доступных проектов с их конфигурациями ALS.";
      case "POST /api/v1/projects" ->
          "Создаёт проект из названия, компании и переданного состава ALS. Сотрудник определяется"
              + " по JWT.";
      case "GET /api/v1/projects/create" ->
          "Возвращает шаблон проекта с начальными значениями для заполнения.";
      case "GET /api/v1/projects/{id}" ->
          "Возвращает проект и его конфигурации ALS по идентификатору.";
      case "PUT /api/v1/projects/{id}" ->
          "Обновляет данные проекта и его состав по идентификатору.";
      case "DELETE /api/v1/projects/{id}" -> "Удаляет проект по идентификатору.";
      case "GET /api/v1/projects/{projectId}/als/{alsId}" ->
          "Возвращает конфигурацию ALS, принадлежащую указанному проекту.";
      case "POST /api/v1/projects/{projectId}/als" -> "Добавляет новую конфигурацию ALS в проект.";
      case "PUT /api/v1/projects/{projectId}/als/{alsId}" ->
          "Обновляет конфигурацию ALS в составе указанного проекта.";
      case "DELETE /api/v1/projects/{projectId}/als/{alsId}" ->
          "Удаляет конфигурацию ALS из проекта.";
      case "GET /api/v1/projects/{projectId}/als/{alsId}/lc/{lcId}" ->
          "Возвращает управляющий модуль LC указанной конфигурации ALS.";
      case "PUT /api/v1/projects/{projectId}/als/{alsId}/lc/{lcId}" ->
          "Обновляет управляющий модуль LC в составе ALS проекта.";
      case "POST /api/v1/projects/{projectId}/als/{alsId}/replace-lbc" ->
          "Заменяет управляющий модуль ALS на новый комбинированный модуль LBC.";
      case "GET /api/v1/projects/{projectId}/als/{alsId}/lbc/{lbcId}" ->
          "Возвращает комбинированный модуль LBC указанной конфигурации ALS.";
      case "PUT /api/v1/projects/{projectId}/als/{alsId}/lbc/{lbcId}" ->
          "Обновляет комбинированный модуль LBC в составе ALS проекта.";
      case "GET /api/v1/projects/{projectId}/als/{alsId}/lb/{lbId}" ->
          "Возвращает модуль хранения LB указанной конфигурации ALS.";
      case "PUT /api/v1/projects/{projectId}/als/{alsId}/lb/{lbId}" ->
          "Обновляет модуль хранения LB в составе ALS проекта.";
      case "POST /api/v1/projects/{projectId}/als/{alsId}/lb" ->
          "Добавляет модуль хранения LB в конфигурацию ALS проекта.";
      case "DELETE /api/v1/projects/{projectId}/als/{alsId}/lb/{lbId}" ->
          "Удаляет модуль хранения LB из конфигурации ALS проекта.";
      case "POST /api/v1/projects/{id}/export" ->
          "Формирует Excel-файл проекта в формате XLSX и возвращает его как бинарное содержимое.";
      case "GET /api/v1/alss" -> "Возвращает список сохранённых конфигураций ALS.";
      case "POST /api/v1/alss" ->
          "Создаёт и сохраняет конфигурацию автоматизированной камеры хранения ALS.";
      case "GET /api/v1/alss/create" ->
          "Возвращает шаблон новой конфигурации ALS с начальными значениями.";
      case "GET /api/v1/alss/{id}" -> "Возвращает сохранённую конфигурацию ALS по идентификатору.";
      case "PUT /api/v1/alss/{id}" -> "Обновляет сохранённую конфигурацию ALS.";
      case "DELETE /api/v1/alss/{id}" -> "Удаляет конфигурацию ALS по идентификатору.";
      case "GET /api/v1/alss/{alsId}/lb/{lbId}" ->
          "Возвращает модуль хранения LB, входящий в указанную конфигурацию ALS.";
      case "PUT /api/v1/alss/{alsId}/lb/{lbId}" ->
          "Обновляет выбранный экземпляр модуля хранения LB в конфигурации ALS.";
      case "GET /api/v1/alss/{alsId}/lc/{lcId}" ->
          "Возвращает управляющий модуль LC, входящий в указанную конфигурацию ALS.";
      case "PUT /api/v1/alss/{alsId}/lc/{lcId}" ->
          "Обновляет управляющий модуль LC в конфигурации ALS.";
      case "GET /api/v1/alss/{alsId}/lbc/{lbcId}" ->
          "Возвращает модуль LBC, входящий в указанную конфигурацию ALS.";
      case "PUT /api/v1/alss/{alsId}/lbc/{lbcId}" ->
          "Обновляет модуль LBC внутри указанной конфигурации ALS.";
      case "POST /api/v1/projects/{projectId}/als/{alsId}/replace-lc" ->
          "Преобразует управляющий модуль LBC в LC в выбранной конфигурации ALS проекта.";
      case "POST /api/v1/alss/{alsId}/replace-lc" ->
          "Преобразует управляющий модуль LBC в LC в сохранённой конфигурации ALS.";
      case "POST /api/v1/alss/{alsId}/replace-lbc" ->
          "Заменяет управляющий модуль ALS на новый модуль LBC.";
      case "POST /api/v1/alss/{alsId}/lb" -> "Добавляет модуль хранения LB в конфигурацию ALS.";
      case "DELETE /api/v1/alss/{alsId}/lb/{lbId}" ->
          "Удаляет модуль хранения LB из конфигурации ALS.";
      case "GET /api/v1/lbs" -> "Возвращает список сохранённых конфигураций модулей хранения LB.";
      case "POST /api/v1/lbs" -> "Создаёт конфигурацию модуля хранения LB в каталоге.";
      case "GET /api/v1/lbs/create" ->
          "Возвращает шаблон новой конфигурации LB с начальными значениями.";
      case "GET /api/v1/lbs/{id}" -> "Возвращает конфигурацию LB по идентификатору.";
      case "PUT /api/v1/lbs/{id}" -> "Обновляет сохранённую конфигурацию LB.";
      case "DELETE /api/v1/lbs/{id}" -> "Удаляет конфигурацию LB по идентификатору.";
      case "GET /api/v1/lcs" ->
          "Возвращает список сохранённых конфигураций управляющих модулей LC.";
      case "POST /api/v1/lcs" -> "Создаёт конфигурацию управляющего модуля LC в каталоге.";
      case "GET /api/v1/lcs/create" ->
          "Возвращает шаблон новой конфигурации LC с начальными значениями.";
      case "GET /api/v1/lcs/{id}" -> "Возвращает конфигурацию LC по идентификатору.";
      case "PUT /api/v1/lcs/{id}" -> "Обновляет сохранённую конфигурацию LC.";
      case "DELETE /api/v1/lcs/{id}" -> "Удаляет конфигурацию LC по идентификатору.";
      case "GET /api/v1/lbcs" ->
          "Возвращает список сохранённых конфигураций комбинированных модулей LBC.";
      case "POST /api/v1/lbcs" -> "Создаёт конфигурацию комбинированного модуля LBC в каталоге.";
      case "GET /api/v1/lbcs/create" ->
          "Возвращает шаблон новой конфигурации LBC с начальными значениями.";
      case "GET /api/v1/lbcs/{id}" -> "Возвращает конфигурацию LBC по идентификатору.";
      case "PUT /api/v1/lbcs/{id}" -> "Обновляет сохранённую конфигурацию LBC.";
      case "DELETE /api/v1/lbcs/{id}" -> "Удаляет конфигурацию LBC по идентификатору.";
      case "GET /api/v1/equipment" -> "Возвращает каталог физических моделей оборудования.";
      case "POST /api/v1/equipment" -> "Добавляет новую физическую модель оборудования в каталог.";
      case "GET /api/v1/equipment/{id}" -> "Возвращает модель оборудования по идентификатору.";
      case "PUT /api/v1/equipment/{id}" ->
          "Обновляет физическую модель оборудования по идентификатору.";
      case "DELETE /api/v1/equipment/{id}" -> "Удаляет модель оборудования из каталога.";
      case "GET /api/v1/employees" -> "Возвращает список учётных записей сотрудников.";
      case "POST /api/v1/employees" -> "Создаёт учётную запись сотрудника с указанной ролью.";
      case "GET /api/v1/employees/statuses" ->
          "Возвращает допустимые статусы учётных записей сотрудников.";
      case "GET /api/v1/employees/{id}" ->
          "Возвращает учётную запись сотрудника по идентификатору.";
      case "PUT /api/v1/employees/{id}" -> "Обновляет данные учётной записи сотрудника.";
      case "POST /api/v1/employees/{id}/activate" -> "Активирует учётную запись сотрудника.";
      case "DELETE /api/v1/employees/{id}" -> "Деактивирует учётную запись сотрудника.";
      case "GET /api/v1/employees/me" -> "Возвращает профиль аутентифицированного сотрудника.";
      case "GET /api/v1/employees/profiles" -> "Возвращает список профилей сотрудников.";
      case "GET /api/v1/employees/profiles/{id}" ->
          "Возвращает профиль сотрудника по идентификатору.";
      case "PUT /api/v1/employees/me/password" ->
          "Изменяет пароль аутентифицированного сотрудника.";
      case "PUT /api/v1/employees/{id}/password" -> "Изменяет пароль сотрудника по идентификатору.";
      default -> null;
    };
  }

  /** Описывает path-параметры идентификаторов с учётом @Positive на уровне контроллеров. */
  private static void documentPathParameters(io.swagger.v3.oas.models.Operation operation) {
    if (operation.getParameters() == null) {
      return;
    }
    operation.getParameters().stream()
        .filter(parameter -> "path".equals(parameter.getIn()))
        .forEach(
            parameter -> {
              String name = parameter.getName();
              String description = switch (name) {
                case "projectId" -> "Положительный идентификатор проекта.";
                case "alsId" -> "Положительный идентификатор конфигурации ALS.";
                case "lbId" -> "Положительный идентификатор экземпляра LB (instanceId).";
                case "lcId" -> "Положительный идентификатор модуля LC.";
                case "lbcId" -> "Положительный идентификатор модуля LBC.";
                case "id" -> "Положительный идентификатор ресурса.";
                default -> "Идентификатор ресурса.";
              };
              if (parameter.getDescription() == null || parameter.getDescription().isBlank()) {
                parameter.setDescription(description);
              }
              if (parameter.getSchema() == null) {
                parameter.setSchema(new Schema<>().type("integer"));
              }
              parameter.getSchema().setMinimum(BigDecimal.ONE);
            });
  }

  private static ApiResponse errorResponse(
      String description, boolean includeValidationErrors, String exampleMessage) {
    Map<String, Object> example = new LinkedHashMap<>();
    example.put("status", "error");
    example.put("message", exampleMessage);
    if (includeValidationErrors) {
      example.put("errors", List.of("Поле запроса: причина ошибки проверки"));
    }
    example.put("timestamp", "2026-12-07");

    MediaType json =
        new MediaType()
            .schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA))
            .addExamples(
                "example", new Example().summary("Пример ответа с ошибкой").value(example));
    return new ApiResponse()
        .description(description)
        .content(new Content().addMediaType("application/json", json));
  }

  private static Schema<?> errorSchema() {
    return new Schema<>()
        .type("object")
        .description("Единый формат ответа REST API при ошибке.")
        .addProperty(
            "status",
            new StringSchema()
                .description("Статус обработки запроса.")
                ._enum(List.of("error"))
                .example("error"))
        .addProperty(
            "message",
            new StringSchema()
                .description("Краткое описание ошибки.")
                .example("Некорректный запрос"))
        .addProperty(
            "errors",
            new ArraySchema()
                .items(new StringSchema())
                .description("Подробности ошибок проверки входных данных."))
        .addProperty(
            "timestamp",
            new StringSchema()
                .format("date")
                .description("Дата формирования ответа.")
                .example("2026-12-07"))
        .required(List.of("status", "message", "timestamp"));
  }
}
