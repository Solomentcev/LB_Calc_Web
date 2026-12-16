package com.lb_calc_web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lb_calc_web.domain.attributes.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Данные для создания учётной записи сотрудника администратором. */
@Schema(description = "Данные создания учётной записи сотрудника администратором.")
public class CreateEmployeeDTO {

  @NotBlank(message = "Укажите имя")
  @Size(max = 255, message = "Имя не должно превышать 255 символов")
  @Schema(
      description = "Имя сотрудника.",
      example = "Иван",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String firstName;

  @NotBlank(message = "Укажите фамилию")
  @Size(max = 20, message = "Фамилия не должна превышать 20 символов")
  @Schema(
      description = "Фамилия сотрудника, не более 20 символов.",
      example = "Иванов",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String lastName;

  @NotBlank(message = "Укажите адрес электронной почты")
  @Size(max = 50, message = "Адрес электронной почты не должен превышать 50 символов")
  @Email(message = "Укажите корректный адрес электронной почты")
  @Schema(
      description = "Уникальный адрес электронной почты.",
      example = "employee@example.com",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String email;

  @NotNull(message = "Укажите роль сотрудника")
  @Schema(description = "Роль сотрудника в системе.", requiredMode = Schema.RequiredMode.REQUIRED)
  private Role role;

  @NotBlank(message = "Укажите пароль")
  @Size(max = 120, message = "Пароль не должен превышать 120 символов")
  @Schema(
      description = "Пароль длиной не более 120 символов.",
      example = "StrongPassword123",
      requiredMode = Schema.RequiredMode.REQUIRED,
      accessMode = Schema.AccessMode.WRITE_ONLY)
  private String password;

  @NotBlank(message = "Повторите пароль")
  @Size(max = 120, message = "Повтор пароля не должен превышать 120 символов")
  @Schema(
      description = "Повтор пароля. Должен совпадать с password.",
      example = "StrongPassword123",
      requiredMode = Schema.RequiredMode.REQUIRED,
      accessMode = Schema.AccessMode.WRITE_ONLY)
  private String confirmPassword;

  /** Проверяет совпадение пароля и его подтверждения. */
  @AssertTrue(message = "Пароли не совпадают")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isPasswordConfirmationValid() {
    return password == null || confirmPassword == null || password.equals(confirmPassword);
  }

  public String getFirstName() {
    return firstName;
  }

  public void setFirstName(String firstName) {
    this.firstName = firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public void setLastName(String lastName) {
    this.lastName = lastName;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public Role getRole() {
    return role;
  }

  public void setRole(Role role) {
    this.role = role;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getConfirmPassword() {
    return confirmPassword;
  }

  public void setConfirmPassword(String confirmPassword) {
    this.confirmPassword = confirmPassword;
  }
}
