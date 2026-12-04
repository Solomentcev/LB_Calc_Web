package com.lb_calc_web.security;

import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Проверяет получение доменной модели текущего сотрудника из контекста безопасности. */
class CurrentEmployeeProviderTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final CurrentEmployeeProvider provider = new CurrentEmployeeProvider(employeeRepository);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentEmployee_shouldLoadByPrincipalId() {
        EmployeePrincipal principal = new EmployeePrincipal(
                15L, "ivan@example.com", "encoded", Role.ROLE_MANAGER, true);
        EmployeeEntity entity = createEntity();
        when(employeeRepository.findEntityById(15L)).thenReturn(entity);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        Employee result = provider.getCurrentEmployee();

        assertEquals(15L, result.getId());
        assertEquals("ivan@example.com", result.getEmail());
        verify(employeeRepository).findEntityById(15L);
    }

    @Test
    void getCurrentEmployee_shouldLoadByAuthenticationNameForOtherPrincipalTypes() {
        EmployeeEntity entity = createEntity();
        when(employeeRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(entity));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "ivan@example.com", null, List.of(new SimpleGrantedAuthority("ROLE_MANAGER"))));

        Employee result = provider.getCurrentEmployee();

        assertEquals(15L, result.getId());
        verify(employeeRepository).findByEmail("ivan@example.com");
    }

    @Test
    void getCurrentEmployee_shouldRejectAnonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThrows(java.util.NoSuchElementException.class, provider::getCurrentEmployee);
    }

    private EmployeeEntity createEntity() {
        EmployeeEntity entity = new EmployeeEntity();
        entity.setFirstName("Иван");
        entity.setLastName("Иванов");
        entity.setEmail("ivan@example.com");
        entity.setEncryptedPassword("encoded");
        entity.setRegistrationDate(LocalDate.of(2026, 1, 1));
        entity.setRole(Role.ROLE_MANAGER);
        try {
            var idField = EmployeeEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, 15L);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Не удалось установить ID тестового сотрудника", exception);
        }
        return entity;
    }
}
