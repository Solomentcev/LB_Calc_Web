package com.lb_calc_web.dto;

import com.lb_calc_web.domain.attributes.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Objects;

/** Представление учётной записи сотрудника для передачи между слоями приложения и клиентом. */
@Schema(description = "Данные учётной записи сотрудника, возвращаемые REST API.")
public class EmployeeDTO {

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

    @Schema(description = "Роль сотрудника.", accessMode = Schema.AccessMode.READ_ONLY)
    private Role role;

    public EmployeeDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public @NotBlank @Size(max = 20) String getLastName() {
        return lastName;
    }

    public void setLastName(
            @NotBlank @Size(max = 20) String lastName
    ) {
        this.lastName = lastName;
    }

    public @NotBlank @Size(max = 50) @Email String getEmail() {
        return email;
    }

    public void setEmail(
            @NotBlank @Size(max = 50) @Email String email
    ) {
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
        return "EmployeeDTO{" +
                "id=" + id +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", registrationDate=" + registrationDate +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        EmployeeDTO that = (EmployeeDTO) o;

        return Objects.equals(firstName, that.firstName)
                && Objects.equals(lastName, that.lastName)
                && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(firstName, lastName, email);
    }
}