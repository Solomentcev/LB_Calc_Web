package com.lb_calc_web.security.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.controller.api.response.ApiResponse;
import java.lang.reflect.Method;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;

/** Проверяет соответствие схемы успешного ответа фактическому типу результата операции. */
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

  private Operation customize(String methodName) throws Exception {
    Method method =
        ContractController.class.getDeclaredMethod(methodName);
    Operation operation =
        new Operation()
            .responses(
                new ApiResponses()
                    .addApiResponse(
                        "200",
                        new io.swagger.v3.oas.models.responses.ApiResponse()
                            .description("OK")
                            .content(
                                new Content()
                                    .addMediaType("application/json", new MediaType()))));

    return new OpenApiConfig()
        .typedSuccessResponseSchemas()
        .customize(operation, new HandlerMethod(new ContractController(), method));
  }

  private static class ContractController {
    public ResponseEntity<ApiResponse<String>> withPayload() {
      return null;
    }

    public ResponseEntity<ApiResponse<Void>> withoutPayload() {
      return null;
    }
  }
}
