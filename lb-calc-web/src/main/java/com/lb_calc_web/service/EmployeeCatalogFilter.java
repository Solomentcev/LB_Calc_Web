package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Role;
import java.time.LocalDate;



/** Независимые параметры фильтрации списков сотрудников и профилей. */
public record EmployeeCatalogFilter(
    Long id,
    String firstName,
    String lastName,
    String email,
    Role role,
    Boolean active,
    LocalDate registrationDateFrom,
    LocalDate registrationDateTo) {}
