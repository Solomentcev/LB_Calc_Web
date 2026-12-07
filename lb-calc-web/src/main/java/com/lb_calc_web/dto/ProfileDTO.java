package com.lb_calc_web.dto;

import com.lb_calc_web.domain.attributes.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Представление профиля текущего пользователя. */
@Schema(description = "Данные профиля сотрудника для чтения и изменения.")
public class ProfileDTO {
    @Schema(description = "Идентификатор сотрудника.", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    @Schema(description = "Имя сотрудника.", example = "Иван", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Укажите имя")
    private String firstName;
    @Schema(description = "Фамилия сотрудника, не более 20 символов.", example = "Иванов", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Укажите фамилию")
    @Size(max = 20, message = "Фамилия не должна превышать 20 символов")
    private String lastName;
    @Schema(description = "Адрес электронной почты сотрудника.", example = "employee@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Укажите адрес электронной почты")
    @Size(max = 50, message = "Адрес электронной почты не должен превышать 50 символов")
    @Email(message = "Укажите корректный адрес электронной почты")
    private String email;
    @Schema(description = "Дата регистрации учётной записи.", format = "date", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate registrationDate;

    @Schema(description = "Роль сотрудника.", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Укажите роль сотрудника")
    private Role role;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDate registrationDate) {
        this.registrationDate = registrationDate;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "ProfileDTO{" +
                "id=" + id +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", email='" + email + '\'' +
                ", registrationDate=" + registrationDate +
                ", role=" + role +
                '}';
    }
}
