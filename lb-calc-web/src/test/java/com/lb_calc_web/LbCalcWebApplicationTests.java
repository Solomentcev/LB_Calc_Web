package com.lb_calc_web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Проверяет доступность приложения и ключевые контракты сгенерированной OpenAPI-спецификации. */
@SpringBootTest
@AutoConfigureMockMvc
class LbCalcWebApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void openApi_shouldDescribeActualSuccessAndErrorResponses() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.responses['201'].content['*/*'].schema.properties.data.$ref")
                        .value("#/components/schemas/EquipmentDTO"))
                .andExpect(jsonPath("$.paths['/api/v1/projects'].post.responses['201'].content['*/*'].schema.properties.data.$ref")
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
    void openApi_shouldExposeReusableErrorSchemaAndExample() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.responses.BadRequest.content['application/json'].schema.$ref")
                        .value("#/components/schemas/ApiErrorResponse"))
                .andExpect(jsonPath("$.components.schemas.ApiResponse").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.status").exists())
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.message").exists())
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.errors").exists())
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse.properties.timestamp.format")
                        .value("date"))
                .andExpect(jsonPath("$.components.responses.BadRequest.content['application/json'].examples.example")
                        .exists());
    }

    @Test
    void openApi_shouldDocumentRequestBodyAndJwtSecurity() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.requestBody.required").value(true))
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.requestBody.content['application/json'].schema.$ref")
                        .value("#/components/schemas/LoginRequest"))
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.requestBody.content['application/json'].examples.example.value.email")
                        .value("user@example.com"))
                .andExpect(jsonPath("$.paths['/api/v1/equipment'].post.requestBody.content['application/json'].examples.example.value.category")
                        .value("BAR_READER"))
                .andExpect(jsonPath("$.paths['/api/v1/employees'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/equipment'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.responses['200'].content['*/*'].schema.properties.data.$ref")
                        .value("#/components/schemas/JwtResponse"))
                .andExpect(jsonPath("$.paths['/api/v1/projects'].get.responses['200'].content['*/*'].schema.properties.data.type")
                        .value("array"))
                .andExpect(jsonPath("$.paths['/api/v1/projects'].get.responses['200'].content['*/*'].schema.properties.data.items.$ref")
                        .value("#/components/schemas/ProjectDTO"))
                .andExpect(jsonPath("$.paths['/api/v1/projects/{id}'].get.responses['200'].content['*/*'].schema.properties.data.$ref")
                        .value("#/components/schemas/ProjectDTO"))
                .andExpect(jsonPath("$.paths['/api/v1/projects/{id}'].delete.responses['200'].content['*/*'].schema.properties.data")
                        .doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/logout'].post.responses['200'].content['*/*'].schema.properties.data")
                        .doesNotExist())
                .andExpect(jsonPath("$.components.schemas.LoginRequest.required").isArray())
                .andExpect(jsonPath("$.components.schemas.LoginRequest.required").value(
                        org.hamcrest.Matchers.hasItems("email", "password")))
                .andExpect(jsonPath("$.components.schemas.JwtResponse.properties.accessToken").exists())
                .andExpect(jsonPath("$.components.schemas.JwtResponse.properties.refreshToken").exists())
                .andExpect(jsonPath("$.components.schemas.ALSDTO.properties.width.readOnly").value(true))
                .andExpect(jsonPath("$.components.schemas.ALSDTO.properties.countCells.readOnly").value(true))
                .andExpect(jsonPath("$.components.schemas.ProjectDTO.required").value(
                        org.hamcrest.Matchers.hasItems("name", "company")))
                .andExpect(jsonPath("$.paths['/api/v1/projects/{id}'].get.parameters[0].schema.minimum")
                        .value(1))
                .andExpect(jsonPath("$.paths['/api/v1/projects/{id}/export'].post.responses['200'].content['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'].schema.format")
                        .value("binary"))
                .andExpect(jsonPath("$.paths['/api/v1/projects/{id}/export'].post.responses['409']")
                        .doesNotExist());
    }
}
