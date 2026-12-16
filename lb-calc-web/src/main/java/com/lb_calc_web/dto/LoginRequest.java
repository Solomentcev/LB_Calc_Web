package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Данные запроса аутентификации пользователя. */
@Schema(description = "Данные запроса входа в систему.")
public class LoginRequest {
  @NotBlank(message = "Укажите адрес электронной почты")
  @Email(message = "Укажите корректный адрес электронной почты")
  @Schema(
      description = "Адрес электронной почты учётной записи.",
      example = "user@example.com",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String email;

  @NotBlank(message = "Укажите пароль")
  @Schema(
      description = "Пароль учётной записи.",
      example = "StrongPassword123",
      requiredMode = Schema.RequiredMode.REQUIRED,
      accessMode = Schema.AccessMode.WRITE_ONLY)
  private String password;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  public LoginRequest() {
    // Конструктор необходим для создания DTO при десериализации JSON.
  }

  /** Создаёт запрос аутентификации с указанными учётными данными.
   *
   * @param email адрес электронной почты
   * @param password пароль пользователя
   */
  public LoginRequest(String email, String password) {
    this.email = email;
    this.password = password;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }
}
