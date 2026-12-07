package com.lb_calc_web.controller.api.response;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.lb_calc_web.dto.JwtResponse;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
/** Унифицированная обёртка успешного REST-ответа и ответа с ошибкой. */
@Schema(name = "ApiResponse", description = "Единый формат REST-ответа. В успешном ответе заполняется data, в ответе с ошибкой — message и при необходимости errors.")
public class ApiResponse<T> {

    @Schema(description = "Результат обработки запроса.", allowableValues = {"success", "error"}, example = "success", requiredMode = Schema.RequiredMode.REQUIRED)
    public String status;

    @Schema(description = "Полезная нагрузка успешного ответа. Тип определяется контрактом конкретной операции.")
    public T data;

    @Schema(description = "Краткое описание результата или ошибки.")
    public String message;

    @Schema(description = "Список ошибок валидации входных данных.")
    public List<String> errors;

    @Schema(description = "Дата формирования ответа.", type = "string", format = "date", example = "2026-12-07", requiredMode = Schema.RequiredMode.REQUIRED)
    public LocalDate timestamp;

    private ApiResponse() {}

    private static <T> ApiResponse<T> base(String status) {
        ApiResponse<T> r = new ApiResponse<>();
        r.status = status;
        r.timestamp = LocalDate.now();
        return r;
    }

    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> r = base("success");
        r.data = data;
        return r;
    }
    public static <T> ApiResponse<T> success(String message, T data) {
        ApiResponse<T> r = base("success");
        r.message = message;
        r.data = data;
        return r;
    }
    public static <T> ApiResponse<T> success(String message) {
        ApiResponse<T> r = base("success");
        r.message = message;
        return r;
    }
    public static ApiResponse<Void> error(String message) {
        ApiResponse<Void> r = base("error");
        r.message = message;
        return r;
    }
    public static <T> ApiResponse<T> error(T data) {
        ApiResponse<T> r = base("error");
        r.data=data;
        return r;
    }

    public static ApiResponse<Void> error(List<String> errors) {
        ApiResponse<Void> r = base("error");
        r.errors = errors;
        return r;
    }

    public static ApiResponse<Void> error(String message, List<String> errors) {
        ApiResponse<Void> r = error(message);
        r.errors = errors;
        return r;
    }
    public static <T> ApiResponse<T> error(String message, T data) {
        ApiResponse<T> r = base("error");
        r.message = message;
        r.data=data;
        return r;
    }
}