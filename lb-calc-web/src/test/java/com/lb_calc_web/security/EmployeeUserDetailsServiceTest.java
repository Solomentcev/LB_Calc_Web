package com.lb_calc_web.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class EmployeeUserDetailsServiceTest {

  private EmployeeRepository employeeRepository;
  private EmployeeUserDetailsService service;

  @BeforeEach
  void setUp() {
    employeeRepository = mock(EmployeeRepository.class);
    service = new EmployeeUserDetailsService(employeeRepository);
  }

  @Test
  void loadUserByUsername_shouldReturnSecurityPrincipal() throws Exception {
    EmployeeEntity entity = new EmployeeEntity();
    entity.setFirstName("Иван");
    entity.setLastName("Иванов");
    entity.setEmail("ivan@example.com");
    entity.setEncryptedPassword("encoded-password");
    entity.setRegistrationDate(LocalDate.of(2026, 1, 1));
    entity.setRole(Role.ROLE_MANAGER);
    entity.setActive(true);
    var idField = EmployeeEntity.class.getDeclaredField("id");
    idField.setAccessible(true);
    idField.set(entity, 42L);
    when(employeeRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(entity));

    EmployeePrincipal principal = service.loadUserByUsername("ivan@example.com");

    assertEquals(42L, principal.getId());
    assertEquals("ivan@example.com", principal.getUsername());
    assertEquals("encoded-password", principal.getPassword());
    assertEquals(Role.ROLE_MANAGER, principal.getRole());
    assertTrue(principal.isEnabled());
  }

  @Test
  void loadUserByUsername_shouldThrowWhenEmployeeDoesNotExist() {
    when(employeeRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

    assertThrows(
        UsernameNotFoundException.class, () -> service.loadUserByUsername("missing@example.com"));
  }
}
