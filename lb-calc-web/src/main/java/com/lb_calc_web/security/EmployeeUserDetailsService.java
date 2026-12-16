package com.lb_calc_web.security;

import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.repository.EmployeeRepository;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Адаптер Spring Security для загрузки учётных данных сотрудника.
 *
 * <p>Изолирует контракт UserDetailsService и чтение хэша пароля от прикладного сервиса управления
 * профилями сотрудников.
 */
@Service
public class EmployeeUserDetailsService implements UserDetailsService {

  private static final Logger logger = LoggerFactory.getLogger(EmployeeUserDetailsService.class);

  private final EmployeeRepository employeeRepository;

  /** Создаёт адаптер загрузки учётных записей сотрудников для Spring Security.
   *
   * @param employeeRepository репозиторий сотрудников
   */
  public EmployeeUserDetailsService(EmployeeRepository employeeRepository) {
    this.employeeRepository = Objects.requireNonNull(employeeRepository);
  }

  /** Загружает минимальный набор данных, необходимый для аутентификации. */
  @Override
  @Transactional(readOnly = true)
  public EmployeePrincipal loadUserByUsername(String email) {
    logger.debug("Загрузка учётных данных для аутентификации");

    EmployeeEntity entity =
        employeeRepository
            .findByEmail(email)
            .orElseThrow(
                () -> new UsernameNotFoundException("Пользователь " + email + " не найден"));

    return new EmployeePrincipal(
        entity.getId(),
        entity.getEmail(),
        entity.getEncryptedPassword(),
        entity.getRole(),
        entity.isActive());
  }
}
