package com.lb_calc_web.controller.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Унифицированная обёртка успешного REST-ответа и ответа с ошибкой. */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
    name = "ApiResponse",
    description =
        "Единый формат REST-ответа. В успешном ответе заполняется data, в ответе с ошибкой —"
            + " message и при необходимости errors.")
public final class ApiResponse<T> {

  @Schema(
      description = "Результат обработки запроса.",
      allowableValues = {"success", "error"},
      example = "success",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String status;

  @Schema(
      description =
          "Полезная нагрузка успешного ответа. Тип определяется контрактом конкретной операции.")
  private T data;

  @Schema(description = "Краткое описание результата или ошибки.")
  private String message;

  @Schema(description = "Список ошибок валидации входных данных.")
  private List<String> errors;

  @Schema(
      description = "Дата формирования ответа.",
      type = "string",
      format = "date",
      example = "2026-12-07",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private LocalDate timestamp;

  private ApiResponse() {}

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public T getData() {
    return data;
  }

  public void setData(T data) {
    this.data = data;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public List<String> getErrors() {
    return errors == null ? null : List.copyOf(errors);
  }

  public void setErrors(List<String> errors) {
    this.errors = errors == null ? null : new ArrayList<>(errors);
  }

  public LocalDate getTimestamp() {
    return timestamp;
  }

  public void setTimestamp(LocalDate timestamp) {
    this.timestamp = timestamp;
  }

  private static <T> ApiResponse<T> base(String status) {
    ApiResponse<T> r = new ApiResponse<>();
    r.status = status;
    r.timestamp = LocalDate.now();
    return r;
  }

  /** Создаёт успешный ответ с указанными данными.
   *
   * @param data данные ответа
   * @param <T> тип данных ответа
   * @return успешный ответ
   */
  public static <T> ApiResponse<T> success(T data) {
    ApiResponse<T> r = base("success");
    r.data = data;
    return r;
  }

  /** Создаёт успешный ответ с сообщением и данными.
   *
   * @param message описание результата
   * @param data данные ответа
   * @param <T> тип данных ответа
   * @return успешный ответ
   */
  public static <T> ApiResponse<T> success(String message, T data) {
    ApiResponse<T> r = base("success");
    r.message = message;
    r.data = data;
    return r;
  }

  /** Создаёт успешный ответ с сообщением без полезной нагрузки.
   *
   * @param message описание результата
   * @param <T> тип данных ответа
   * @return успешный ответ
   */
  public static <T> ApiResponse<T> success(String message) {
    ApiResponse<T> r = base("success");
    r.message = message;
    return r;
  }

  /** Создаёт ответ об ошибке с описанием.
   *
   * @param message описание ошибки
   * @return ответ об ошибке
   */
  public static ApiResponse<Void> error(String message) {
    ApiResponse<Void> r = base("error");
    r.message = message;
    return r;
  }

  /** Создаёт ответ об ошибке с дополнительными данными.
   *
   * @param data данные ответа
   * @param <T> тип данных ответа
   * @return ответ об ошибке
   */
  public static <T> ApiResponse<T> error(T data) {
    ApiResponse<T> r = base("error");
    r.data = data;
    return r;
  }

  /** Создаёт ответ об ошибке со списком ошибок валидации.
   *
   * @param errors список сообщений об ошибках
   * @return ответ с ошибками валидации
   */
  public static ApiResponse<Void> error(List<String> errors) {
    ApiResponse<Void> r = base("error");
    r.setErrors(errors);
    return r;
  }

  /** Создаёт ответ об ошибке с общим сообщением и деталями валидации.
   *
   * @param message общее описание ошибки
   * @param errors список сообщений об ошибках
   * @return ответ с сообщением и деталями ошибки
   */
  public static ApiResponse<Void> error(String message, List<String> errors) {
    ApiResponse<Void> r = error(message);
    r.setErrors(errors);
    return r;
  }

  /** Создаёт ответ об ошибке с сообщением и данными.
   *
   * @param message описание ошибки
   * @param data данные ответа
   * @param <T> тип данных ответа
   * @return ответ об ошибке
   */
  public static <T> ApiResponse<T> error(String message, T data) {
    ApiResponse<T> r = base("error");
    r.message = message;
    r.data = data;
    return r;
  }
}
