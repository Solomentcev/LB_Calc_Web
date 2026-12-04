package com.lb_calc_web.service;

import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Проверки управления активностью учётных записей сотрудников.
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private EmployeeEntity employee;

    @BeforeEach
    void setUp() {
        employee = new EmployeeEntity();
        employee.setActive(true);
    }

    @Test
    void create_shouldPersistDomainEmployeeAndEncodedPassword() {
        Employee domain = new Employee(
                "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 1, 1), com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
        EmployeeEntity saved = new EmployeeEntity();
        saved.setFirstName("Иван");
        saved.setLastName("Иванов");
        saved.setEmail("ivan@example.com");
        saved.setRole(com.lb_calc_web.domain.attributes.Role.ROLE_MANAGER);
        saved.setRegistrationDate(java.time.LocalDate.of(2026, 1, 1));

        when(employeeRepository.existsByEmail("ivan@example.com")).thenReturn(false);
        when(employeeRepository.save(any(EmployeeEntity.class))).thenAnswer(invocation -> {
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
    void deactivateById_shouldDeactivateWithoutDeletingEmployee() {
        when(employeeRepository.findEntityById(15L))
                .thenReturn(employee);
        when(employeeRepository.save(employee))
                .thenReturn(employee);

        employeeService.deactivateById(15L);

        assertFalse(employee.isActive());
        verify(employeeRepository).save(employee);
        verify(employeeRepository, never()).deleteById(anyLong());
    }

    @Test
    void deactivateById_shouldBeIdempotent() {
        employee.setActive(false);
        when(employeeRepository.findEntityById(15L))
                .thenReturn(employee);

        employeeService.deactivateById(15L);

        assertFalse(employee.isActive());
        verify(employeeRepository, never()).save(any());
        verify(employeeRepository, never()).deleteById(anyLong());
    }

    @Test
    void activateById_shouldReactivateEmployee() {
        employee.setActive(false);
        when(employeeRepository.findEntityById(15L))
                .thenReturn(employee);
        when(employeeRepository.save(employee))
                .thenReturn(employee);

        employeeService.activateById(15L);

        assertTrue(employee.isActive());
        verify(employeeRepository).save(employee);
        verify(employeeRepository, never()).deleteById(anyLong());
    }

    @Test
    void deactivateById_shouldFailWhenEmployeeDoesNotExist() {
        when(employeeRepository.findEntityById(15L))
                .thenThrow(java.util.NoSuchElementException.class);

        assertThrows(
                java.util.NoSuchElementException.class,
                () -> employeeService.deactivateById(15L)
        );

        verify(employeeRepository, never()).save(any());
        verify(employeeRepository, never()).deleteById(anyLong());
    }

    @Test
    void getCurrentEmployee_shouldRejectAnonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))
                )
        );

        try {
            assertThrows(
                    java.util.NoSuchElementException.class,
                    () -> employeeService.getCurrentEmployee()
            );
            verifyNoInteractions(employeeRepository);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

}
