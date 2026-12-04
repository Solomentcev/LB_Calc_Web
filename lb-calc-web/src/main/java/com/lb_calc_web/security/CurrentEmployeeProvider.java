package com.lb_calc_web.security;

import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.mapper.entity.EmployeeEntityMapper;
import com.lb_calc_web.repository.EmployeeRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Предоставляет доменную модель текущего сотрудника на границе безопасности.
 *
 * <p>Изолирует чтение Spring Security Context и загрузку сотрудника
 * от прикладных сервисов управления профилями.</p>
 */
@Component
public class CurrentEmployeeProvider {

    private final EmployeeRepository employeeRepository;

    public CurrentEmployeeProvider(EmployeeRepository employeeRepository) {
        this.employeeRepository = Objects.requireNonNull(employeeRepository);
    }

    /** Возвращает доменную модель аутентифицированного сотрудника. */
    @Transactional(readOnly = true)
    public Employee getCurrentEmployee() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new NoSuchElementException("Пользователь не аутентифицирован");
        }

        EmployeeEntity entity;
        Object principal = authentication.getPrincipal();
        if (principal instanceof EmployeePrincipal employeePrincipal) {
            entity = employeeRepository.findEntityById(employeePrincipal.getId());
        } else {
            entity = employeeRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new NoSuchElementException(
                            "Пользователь " + authentication.getName() + " не найден"));
        }

        return EmployeeEntityMapper.toDomain(entity);
    }
}
