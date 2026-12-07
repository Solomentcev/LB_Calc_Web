package com.lb_calc_web.entity;

import com.lb_calc_web.domain.attributes.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.util.Objects;

/**
 * JPA-сущность сотрудника системы.
 *
 * <p>Содержит персональные данные сотрудника, его роль и зашифрованный пароль для аутентификации.
 *
 * <p>Исходный пароль в базе не хранится. Поле {@code encryptedPassword} содержит результат работы
 * {@code PasswordEncoder}.
 */
@Entity
@Table(
    name = "employee",
    uniqueConstraints = {@UniqueConstraint(name = "uk_employee_email", columnNames = "email")})
public class EmployeeEntity {

  /** Идентификатор сотрудника. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Имя сотрудника. */
  @Column(name = "first_name", nullable = false)
  private String firstName;

  /** Фамилия сотрудника. */
  @Column(name = "last_name", nullable = false)
  private String lastName;

  /**
   * Электронная почта.
   *
   * <p>Используется как уникальный идентификатор сотрудника при аутентификации в текущей системе.
   */
  @Column(nullable = false)
  private String email;

  /**
   * Зашифрованный пароль сотрудника.
   *
   * <p>Исходный пароль здесь не хранится.
   */
  @Column(name = "encrypted_password", nullable = false)
  private String encryptedPassword;

  /** Дата регистрации сотрудника. */
  @Column(name = "registration_date", nullable = false)
  private LocalDate registrationDate;

  /** Роль сотрудника. */
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 50)
  private Role role;

  /** Признак активности учётной записи. */
  @Column(name = "is_active", nullable = false)
  private boolean active = true;

  /** Конструктор для JPA. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public EmployeeEntity() {
    // Конструктор необходим JPA для создания сущности.
  }

  public Long getId() {
    return id;
  }

  public String getFirstName() {
    return firstName;
  }

  public void setFirstName(String firstName) {
    this.firstName = Objects.requireNonNull(firstName, "Имя сотрудника не должно быть null");
  }

  public String getLastName() {
    return lastName;
  }

  public void setLastName(String lastName) {
    this.lastName = Objects.requireNonNull(lastName, "Фамилия сотрудника не должна быть null");
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = Objects.requireNonNull(email, "Email сотрудника не должен быть null");
  }

  public String getEncryptedPassword() {
    return encryptedPassword;
  }

  public void setEncryptedPassword(String encryptedPassword) {
    this.encryptedPassword =
        Objects.requireNonNull(encryptedPassword, "Зашифрованный пароль не должен быть null");
  }

  public LocalDate getRegistrationDate() {
    return registrationDate;
  }

  public void setRegistrationDate(LocalDate registrationDate) {
    this.registrationDate =
        Objects.requireNonNull(registrationDate, "Дата регистрации не должна быть null");
  }

  public Role getRole() {
    return role;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public void setRole(Role role) {
    this.role = Objects.requireNonNull(role, "Роль сотрудника не должна быть null");
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o == null || getClass() != o.getClass()) {
      return false;
    }

    EmployeeEntity that = (EmployeeEntity) o;

    if (id == null || that.id == null) {
      return false;
    }

    return id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "EmployeeEntity{"
        + "id="
        + id
        + ", firstName='"
        + firstName
        + '\''
        + ", lastName='"
        + lastName
        + '\''
        + ", email='"
        + email
        + '\''
        + ", encryptedPassword='[PROTECTED]'"
        + ", registrationDate="
        + registrationDate
        + ", role="
        + role
        + ", active="
        + active
        + '}';
  }
}
