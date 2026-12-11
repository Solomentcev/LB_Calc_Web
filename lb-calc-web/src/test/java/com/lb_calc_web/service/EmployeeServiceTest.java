package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import java.time.LocalDate;
import java.util.Optional;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;







/** Проверки управления активностью учётных записей сотрудников. */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

  @Mock private EmployeeRepository employeeRepository;

  @InjectMocks private EmployeeService employeeService;

  private EmployeeEntity employee;

  @BeforeEach
  void setUp() {
    employee = new EmployeeEntity();
    employee.setActive(true);
  }

  @Test
  void findById_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> employeeService.findById(null));
    assertThrows(NoSuchElementException.class, () -> employeeService.findById(0L));
    assertThrows(NoSuchElementException.class, () -> employeeService.findById(-1L));

    verifyNoInteractions(employeeRepository);
  }

  @Test
  void employeeStatusOperations_shouldRejectInvalidIdsBeforeRepositoryAccess() {
    assertThrows(
        NoSuchElementException.class, () -> employeeService.deactivateById(null));
    assertThrows(NoSuchElementException.class, () -> employeeService.deactivateById(0L));
    assertThrows(NoSuchElementException.class, () -> employeeService.deactivateById(-1L));

    assertThrows(NoSuchElementException.class, () -> employeeService.activateById(null));
    assertThrows(NoSuchElementException.class, () -> employeeService.activateById(0L));
    assertThrows(NoSuchElementException.class, () -> employeeService.activateById(-1L));

    assertThrows(NoSuchElementException.class, () -> employeeService.isActive(null));
    assertThrows(NoSuchElementException.class, () -> employeeService.isActive(0L));
    assertThrows(NoSuchElementException.class, () -> employeeService.isActive(-1L));

    verifyNoInteractions(employeeRepository);
  }

  @Test
  void create_shouldPersistDomainEmployeeAndEncodedPassword() {
    final Employee domain =
        new Employee(
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 1, 1),
            Role.ROLE_MANAGER);
    EmployeeEntity saved = new EmployeeEntity();
    saved.setFirstName("Иван");
    saved.setLastName("Иванов");
    saved.setEmail("ivan@example.com");
    saved.setRole(Role.ROLE_MANAGER);
    saved.setRegistrationDate(LocalDate.of(2026, 1, 1));

    when(employeeRepository.existsByEmail("ivan@example.com")).thenReturn(false);
    when(employeeRepository.save(any(EmployeeEntity.class)))
        .thenAnswer(
            invocation -> {
              EmployeeEntity entity = invocation.getArgument(0);
              assertEquals("encoded-password", entity.getEncryptedPassword());
              return entity;
            });

    Employee result = employeeService.create(domain, "encoded-password");

    assertEquals("ivan@example.com", result.getEmail());
  }

  @Test
  void changePassword_shouldUpdateOnlyPasswordAndReturnDomainEmployee() {
    employee.setFirstName("Иван");
    employee.setLastName("Иванов");
    employee.setEmail("ivan@example.com");
    employee.setRole(Role.ROLE_MANAGER);
    employee.setRegistrationDate(LocalDate.of(2026, 1, 1));
    when(employeeRepository.findById(15L)).thenReturn(Optional.of(employee));
    when(employeeRepository.save(employee)).thenReturn(employee);

    Employee result = employeeService.changePassword(15L, "new-encoded-password");

    assertEquals("new-encoded-password", employee.getEncryptedPassword());
    assertEquals("ivan@example.com", result.getEmail());
    verify(employeeRepository).save(employee);
  }

  @Test
  void updateProfile_shouldLoadEmployeeOnceAndPreserveRegistrationDateAndActivity() {
    final LocalDate registrationDate = LocalDate.of(2024, 5, 10);
    EmployeeEntity existing = Mockito.spy(employee);
    Mockito.doReturn(15L).when(existing).getId();
    existing.setFirstName("Иван");
    existing.setLastName("Иванов");
    existing.setEmail("old@example.com");
    existing.setRegistrationDate(registrationDate);
    existing.setRole(Role.ROLE_MANAGER);
    existing.setActive(false);

    when(employeeRepository.findById(15L)).thenReturn(Optional.of(existing));
    when(employeeRepository.existsByEmail("new@example.com")).thenReturn(false);
    when(employeeRepository.save(existing)).thenReturn(existing);

    Employee updated =
        employeeService.updateProfile(
            15L,
            "Пётр",
            "Петров",
            "new@example.com",
            Role.ROLE_ADMIN);

    assertEquals("Пётр", updated.getFirstName());
    assertEquals("Петров", updated.getLastName());
    assertEquals("new@example.com", updated.getEmail());
    assertEquals(registrationDate, updated.getRegistrationDate());
    assertFalse(updated.isActive());
    assertEquals(Role.ROLE_ADMIN, updated.getRole());
    verify(employeeRepository, times(1)).findById(15L);
    verify(employeeRepository).save(existing);
  }

  @Test
  void deactivateById_shouldDeactivateWithoutDeletingEmployee() {
    when(employeeRepository.findById(15L)).thenReturn(Optional.of(employee));
    when(employeeRepository.save(employee)).thenReturn(employee);

    employeeService.deactivateById(15L);

    assertFalse(employee.isActive());
    verify(employeeRepository).save(employee);
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void deactivateById_shouldBeIdempotent() {
    employee.setActive(false);
    when(employeeRepository.findById(15L)).thenReturn(Optional.of(employee));

    employeeService.deactivateById(15L);

    assertFalse(employee.isActive());
    verify(employeeRepository, never()).save(any());
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void activateById_shouldReactivateEmployee() {
    employee.setActive(false);
    when(employeeRepository.findById(15L)).thenReturn(Optional.of(employee));
    when(employeeRepository.save(employee)).thenReturn(employee);

    employeeService.activateById(15L);

    assertTrue(employee.isActive());
    verify(employeeRepository).save(employee);
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void deactivateById_shouldFailWhenEmployeeDoesNotExist() {
    when(employeeRepository.findById(15L)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> employeeService.deactivateById(15L));

    verify(employeeRepository, never()).save(any());
    verify(employeeRepository, never()).deleteById(anyLong());
  }
}
