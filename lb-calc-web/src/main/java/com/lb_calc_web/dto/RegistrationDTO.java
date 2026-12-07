package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Данные регистрации новой учётной записи. */
@Schema(description = "Данные регистрации учётной записи.")
public class RegistrationDTO {
    @NotBlank
    @Schema(description = "Имя сотрудника.", example = "Иван", requiredMode = Schema.RequiredMode.REQUIRED)
    private String firstName;
    @NotBlank
    @Size(max = 20)
    @Schema(description = "Фамилия сотрудника, не более 20 символов.", example = "Иванов", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lastName;
    @NotBlank
    @Size(max = 50)
    @Email
    @Schema(description = "Уникальный адрес электронной почты.", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
    @NotBlank
    @Size(max = 120)
    @Schema(description = "Пароль длиной не более 120 символов.", example = "StrongPassword123", requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;
    @NotBlank
    @Size(max = 120)
    @Schema(description = "Повтор пароля. Должен совпадать с password.", example = "StrongPassword123", requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
    private String confirmPassword;

    public @NotBlank String getFirstName() {
        return firstName;
    }

    public void setFirstName(@NotBlank String firstName) {
        this.firstName = firstName;
    }

    public @NotBlank @Size(max = 20) String getLastName() {
        return lastName;
    }

    public void setLastName(@NotBlank @Size(max = 20) String lastName) {
        this.lastName = lastName;
    }

    public @NotBlank @Size(max = 50) @Email String getEmail() {
        return email;
    }

    public void setEmail(@NotBlank @Size(max = 50) @Email String email) {
        this.email = email;
    }

    public @NotBlank @Size(max = 120) String getPassword() {
        return password;
    }

    public void setPassword(@NotBlank @Size(max = 120) String password) {
        this.password = password;
    }

    public @NotBlank @Size(max = 120) String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(@NotBlank @Size(max = 120) String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
