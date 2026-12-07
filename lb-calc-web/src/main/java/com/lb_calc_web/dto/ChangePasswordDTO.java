package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Данные запроса на изменение пароля учётной записи. */
@Schema(description = "Данные запроса изменения пароля.")
public class ChangePasswordDTO {
    @NotBlank(message = "Укажите новый пароль")
    @Size(max = 120, message = "Пароль не должен превышать 120 символов")
    @Schema(description = "Новый пароль длиной не более 120 символов.", example = "NewStrongPassword123", requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;
    @NotBlank(message = "Повторите новый пароль")
    @Size(max = 120, message = "Повтор пароля не должен превышать 120 символов")
    @Schema(description = "Повтор нового пароля. Должен совпадать с password.", example = "NewStrongPassword123", requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
    private String confirmPassword;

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
