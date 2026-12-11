package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.mapper.entity.EmployeeEntityMapper;
import com.lb_calc_web.repository.EmployeeRepository;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



/** Сервис загрузки, изменения и поиска учётных записей и профилей сотрудников. */
@Service
public class EmployeeService {

  private static final Logger logger = LoggerFactory.getLogger(EmployeeService.class);

  private final EmployeeRepository employeeRepository;

  /** Создаёт сервис управления учётными записями сотрудников.
   *
   * @param employeeRepository репозиторий сотрудников
   */
  public EmployeeService(EmployeeRepository employeeRepository) {
    this.employeeRepository = employeeRepository;
  }

  /** Создаёт учётную запись из доменной модели и заранее хэшированного пароля. */
  @Transactional
  public Employee create(Employee employee, String encryptedPassword) {
    logger.info(
        "Создание учётной записи сотрудника: email={}",
        employee == null ? null : employee.getEmail());

    if (employee == null) {
      throw new IllegalArgumentException("Сотрудник не должен быть null");
    }
    if (encryptedPassword == null || encryptedPassword.isBlank()) {
      throw new IllegalArgumentException("Хэш пароля не должен быть пустым");
    }
    if (employee.getId() != null) {
      throw new IllegalArgumentException("Нельзя создать уже сохранённого сотрудника");
    }
    if (employeeRepository.existsByEmail(employee.getEmail())) {
      throw new IllegalStateException("Пользователь с таким email уже существует");
    }

    EmployeeEntity entity = EmployeeEntityMapper.toEntity(employee);
    entity.setEncryptedPassword(encryptedPassword);

    try {
      return EmployeeEntityMapper.toDomain(employeeRepository.save(entity));
    } catch (DataIntegrityViolationException exception) {
      throw toEmailConflict(exception);
    }
  }

  /** Изменяет хэш пароля и возвращает обновлённый профиль сотрудника. */
  @Transactional
  public Employee changePassword(Long employeeId, String encryptedPassword) {
    logger.info("Изменение пароля сотрудника: id={}", employeeId);

    if (employeeId == null || employeeId <= 0) {
      throw new IllegalArgumentException("Некорректный идентификатор сотрудника");
    }
    if (encryptedPassword == null || encryptedPassword.isBlank()) {
      throw new IllegalArgumentException("Хэш пароля не должен быть пустым");
    }

    EmployeeEntity entity =
        employeeRepository
            .findById(employeeId)
            .orElseThrow(
                () -> new NoSuchElementException("Сотрудник с id=" + employeeId + " не найден"));
    entity.setEncryptedPassword(encryptedPassword);
    return EmployeeEntityMapper.toDomain(employeeRepository.save(entity));
  }

  private IllegalStateException toEmailConflict(DataIntegrityViolationException exception) {
    logger.debug("Проверка причины нарушения ограничения при сохранении сотрудника");

    Throwable cause = exception;
    while (cause != null) {
      if (cause instanceof ConstraintViolationException violation
          && "uk_employee_email".equalsIgnoreCase(violation.getConstraintName())) {
        return new IllegalStateException("Email уже используется", exception);
      }
      cause = cause.getCause();
    }
    throw exception;
  }

  /** Загружает сотрудника по стабильному идентификатору. */
  @Transactional(readOnly = true)
  public Employee findById(Long id) {
    logger.debug("Поиск сотрудника: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("Сотрудник с id=" + id + " не найден");
    }

    EmployeeEntity entity =
        employeeRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("Сотрудник с id=" + id + " не найден"));

    return EmployeeEntityMapper.toDomain(entity);
  }

  /**
   * Обновление существующего сотрудника.
   *
   * <p>Пароль здесь не изменяется.
   */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional
  public Employee save(Employee employee) {

    if (employee == null || employee.getId() == null || employee.getId() <= 0) {
      throw new IllegalArgumentException("Для обновления сотрудника требуется корректный ID");
    }

    logger.info("Обновление учётной записи сотрудника: id={}", employee.getId());

    EmployeeEntity entity =
        employeeRepository
            .findById(employee.getId())
            .orElseThrow(
                () ->
                    new NoSuchElementException(
                        "Сотрудник с id=" + employee.getId() + " не найден"));
    return updateExistingEmployee(employee, entity);
  }

  /** Обновляет профиль сотрудника по данным формы, сохраняя неизменяемые поля записи. */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional
  public Employee updateProfile(
      Long employeeId,
      String firstName,
      String lastName,
      String email,
      Role role) {
    logger.info("Обновление профиля сотрудника: id={}", employeeId);
    if (employeeId == null || employeeId <= 0) {
      throw new IllegalArgumentException("Для обновления сотрудника требуется корректный ID");
    }

    EmployeeEntity entity =
        employeeRepository
            .findById(employeeId)
            .orElseThrow(
                () -> new NoSuchElementException("Сотрудник с id=" + employeeId + " не найден"));
    Employee domain = EmployeeEntityMapper.toDomain(entity);
    domain.changePersonalData(firstName, lastName, email);
    domain.changeRole(role);
    return updateExistingEmployee(domain, entity);
  }

  /** Применяет доменные изменения к существующей записи сотрудника. */
  private Employee updateExistingEmployee(Employee employee, EmployeeEntity entity) {
    Objects.requireNonNull(employee, "Сотрудник не должен быть null");
    Objects.requireNonNull(entity, "Сущность сотрудника не должна быть null");
    logger.debug(
        "Применение изменений профиля сотрудника: id={}",
        employee.getId());
    if (!entity.getEmail().equals(employee.getEmail())
        && employeeRepository.existsByEmail(employee.getEmail())) {
      throw new IllegalStateException("Пользователь с таким email уже существует");
    }
    EmployeeEntityMapper.updateEntity(employee, entity);
    return EmployeeEntityMapper.toDomain(employeeRepository.save(entity));
  }

  /**
   * Деактивирует учётную запись без удаления сотрудника из БД.
   *
   * <p>Запись сохраняется, чтобы не нарушать ссылки проектов на создателя и последнего редактора.
   *
   * @param id идентификатор сотрудника
   */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional
  public void deactivateById(Long id) {
    logger.debug("Деактивация учётной записи сотрудника: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("Сотрудник с id=" + id + " не найден");
    }
    EmployeeEntity entity =
        employeeRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("Сотрудник с id=" + id + " не найден"));

    if (entity.isActive()) {
      entity.setActive(false);
      employeeRepository.save(entity);
    }

    logger.info("Учётная запись сотрудника деактивирована: id={}", id);
  }

  /**
   * Повторно активирует ранее деактивированную учётную запись.
   *
   * @param id идентификатор сотрудника
   */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional
  public void activateById(Long id) {
    logger.debug("Активация учётной записи сотрудника: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("Сотрудник с id=" + id + " не найден");
    }
    EmployeeEntity entity =
        employeeRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("Сотрудник с id=" + id + " не найден"));

    if (!entity.isActive()) {
      entity.setActive(true);
      employeeRepository.save(entity);
    }

    logger.info("Учётная запись сотрудника активирована: id={}", id);
  }

  /**
   * Возвращает состояние активности учётной записи.
   *
   * @param id идентификатор сотрудника
   * @return {@code true}, если учётная запись активна
   */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional(readOnly = true)
  public boolean isActive(Long id) {
    logger.debug("Проверка активности сотрудника: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("Сотрудник с id=" + id + " не найден");
    }

    return employeeRepository
        .findById(id)
        .orElseThrow(
            () -> new NoSuchElementException("Сотрудник с id=" + id + " не найден"))
        .isActive();
  }

  /**
   * Возвращает состояния активности сотрудников по их ID.
   *
   * @return соответствие ID сотрудника признаку активности
   */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional(readOnly = true)
  public Map<Long, Boolean> getActiveStatuses() {
    logger.debug("Получение статусов активности сотрудников");

    return employeeRepository.findAll().stream()
        .collect(
            Collectors.toMap(EmployeeEntity::getId, EmployeeEntity::isActive));
  }

  /**
   * Возвращает страницу сотрудников или профилей с фильтрами по столбцам. Фильтрация выполняется в
   * БД до сортировки и пагинации.
   */
  @Transactional(readOnly = true)
  public Page<Employee> findProfilesPage(EmployeeCatalogFilter filter, Pageable pageable) {
    Objects.requireNonNull(filter, "Фильтр не должен быть null");
    Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

    logger.debug(
        "Поиск страницы сотрудников: page={}, size={}",
        pageable.getPageNumber(),
        pageable.getPageSize());

    List<Specification<EmployeeEntity>> specifications =
        Arrays.asList(
            CatalogSpecifications.id(filter.id()),
            CatalogSpecifications.containsIgnoreCase("firstName", filter.firstName()),
            CatalogSpecifications.containsIgnoreCase("lastName", filter.lastName()),
            CatalogSpecifications.containsIgnoreCase("email", filter.email()),
            CatalogSpecifications.equal("role", filter.role()),
            CatalogSpecifications.equal("active", filter.active()),
            CatalogSpecifications.range(
                "registrationDate", filter.registrationDateFrom(), filter.registrationDateTo()));
    Specification<EmployeeEntity> specification = CatalogSpecifications.all(specifications);
    return employeeRepository
        .findAll(specification, pageable)
        .map(EmployeeEntityMapper::toDomain);
  }

  /**
   * Возвращает профили сотрудников для аутентифицированных пользователей. Метод не открывает
   * административные операции и не возвращает данные учётных записей.
   */
  @Transactional(readOnly = true)
  public List<Employee> findAllProfiles() {
    logger.debug("Получение списка профилей сотрудников");

    return employeeRepository.findAll().stream().map(EmployeeEntityMapper::toDomain).toList();
  }

  /** Возвращает список сотрудников для административного управления. */
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @Transactional(readOnly = true)
  public List<Employee> findAll() {
    logger.debug("Получение списка сотрудников для администрирования");

    List<EmployeeEntity> entities = employeeRepository.findAll();

    entities.sort(Comparator.comparing(EmployeeEntity::getId));

    return entities.stream().map(EmployeeEntityMapper::toDomain).toList();
  }
}
