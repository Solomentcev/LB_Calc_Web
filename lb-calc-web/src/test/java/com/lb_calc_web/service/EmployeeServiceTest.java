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

import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.findById(null));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.findById(0L));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.findById(-1L));

    verifyNoInteractions(employeeRepository);
  }

  @Test
  void employeeStatusOperations_shouldRejectInvalidIdsBeforeRepositoryAccess() {
    assertThrows(
        java.util.NoSuchElementException.class, () -> employeeService.deactivateById(null));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.deactivateById(0L));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.deactivateById(-1L));

    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.activateById(null));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.activateById(0L));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.activateById(-1L));

    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.isActive(null));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.isActive(0L));
    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.isActive(-1L));

    verifyNoInteractions(employeeRepository);
  }

  @Test
  void create_shouldPersistDomainEmployeeAndEncodedPassword() {
    Employee domain =
        new Employee(
            "Иван",
            "Иванов",
            "ivan@example.com",
            java.time.LocalDate.of(2026, 1, 1),
            com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
    EmployeeEntity saved = new EmployeeEntity();
    saved.setFirstName("Иван");
    saved.setLastName("Иванов");
    saved.setEmail("ivan@example.com");
    saved.setRole(com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
    saved.setRegistrationDate(java.time.LocalDate.of(2026, 1, 1));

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
    employee.setRole(com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
    employee.setRegistrationDate(java.time.LocalDate.of(2026, 1, 1));
    when(employeeRepository.findEntityById(15L)).thenReturn(employee);
    when(employeeRepository.save(employee)).thenReturn(employee);

    Employee result = employeeService.changePassword(15L, "new-encoded-password");

    assertEquals("new-encoded-password", employee.getEncryptedPassword());
    assertEquals("ivan@example.com", result.getEmail());
    verify(employeeRepository).save(employee);
  }

  @Test
  void updateProfile_shouldLoadEmployeeOnceAndPreserveRegistrationDateAndActivity() {
    final java.time.LocalDate registrationDate = java.time.LocalDate.of(2024, 5, 10);
    EmployeeEntity existing = org.mockito.Mockito.spy(employee);
    org.mockito.Mockito.doReturn(15L).when(existing).getId();
    existing.setFirstName("Иван");
    existing.setLastName("Иванов");
    existing.setEmail("old@example.com");
    existing.setRegistrationDate(registrationDate);
    existing.setRole(com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
    existing.setActive(false);

    when(employeeRepository.findEntityById(15L)).thenReturn(existing);
    when(employeeRepository.existsByEmail("new@example.com")).thenReturn(false);
    when(employeeRepository.save(existing)).thenReturn(existing);

    Employee updated =
        employeeService.updateProfile(
            15L,
            "Пётр",
            "Петров",
            "new@example.com",
            com.lb_calc_web.domain.attributes.Role.ROLE_ADMIN);

    assertEquals("Пётр", updated.getFirstName());
    assertEquals("Петров", updated.getLastName());
    assertEquals("new@example.com", updated.getEmail());
    assertEquals(registrationDate, updated.getRegistrationDate());
    assertFalse(updated.isActive());
    assertEquals(com.lb_calc_web.domain.attributes.Role.ROLE_ADMIN, updated.getRole());
    verify(employeeRepository, times(1)).findEntityById(15L);
    verify(employeeRepository).save(existing);
  }

  @Test
  void deactivateById_shouldDeactivateWithoutDeletingEmployee() {
    when(employeeRepository.findEntityById(15L)).thenReturn(employee);
    when(employeeRepository.save(employee)).thenReturn(employee);

    employeeService.deactivateById(15L);

    assertFalse(employee.isActive());
    verify(employeeRepository).save(employee);
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void deactivateById_shouldBeIdempotent() {
    employee.setActive(false);
    when(employeeRepository.findEntityById(15L)).thenReturn(employee);

    employeeService.deactivateById(15L);

    assertFalse(employee.isActive());
    verify(employeeRepository, never()).save(any());
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void activateById_shouldReactivateEmployee() {
    employee.setActive(false);
    when(employeeRepository.findEntityById(15L)).thenReturn(employee);
    when(employeeRepository.save(employee)).thenReturn(employee);

    employeeService.activateById(15L);

    assertTrue(employee.isActive());
    verify(employeeRepository).save(employee);
    verify(employeeRepository, never()).deleteById(anyLong());
  }

  @Test
  void deactivateById_shouldFailWhenEmployeeDoesNotExist() {
    when(employeeRepository.findEntityById(15L)).thenThrow(java.util.NoSuchElementException.class);

    assertThrows(java.util.NoSuchElementException.class, () -> employeeService.deactivateById(15L));

    verify(employeeRepository, never()).save(any());
    verify(employeeRepository, never()).deleteById(anyLong());
  }
}
