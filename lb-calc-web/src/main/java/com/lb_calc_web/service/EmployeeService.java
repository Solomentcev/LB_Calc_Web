package com.lb_calc_web.service;

import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.mapper.entity.EmployeeEntityMapper;
import com.lb_calc_web.repository.EmployeeRepository;
import com.lb_calc_web.security.EmployeePrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/** Сервис загрузки, изменения и поиска учётных записей и профилей сотрудников. */
@Service
public class EmployeeService implements UserDetailsService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository
    ) {
        this.employeeRepository = employeeRepository;
    }

    /**
     * Используется Spring Security.
     *
     * Здесь возвращается именно EmployeePrincipal,
     * а не EmployeeDTO.
     */
    @Override
    @Transactional(readOnly = true)
    public EmployeePrincipal loadUserByUsername(String email) {
        logger.debug("Загрузка учётной записи для аутентификации");


        EmployeeEntity entity = employeeRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Пользователь " + email + " не найден"
                        )
                );

        return new EmployeePrincipal(
                entity.getId(),
                entity.getEmail(),
                entity.getEncryptedPassword(),
                entity.getRole(),
                entity.isActive()
        );
    }

    /**
     * Загружает сотрудника по стабильному идентификатору.
     */
    @Transactional(readOnly = true)
    public Employee findById(Long id) {
        logger.debug("Поиск сотрудника: id={}", id);

        EmployeeEntity entity = employeeRepository.findEntityById(id);

        return EmployeeEntityMapper.toDomain(entity);
    }

    /**
     * Обновление существующего сотрудника.
     *
     * Пароль здесь не изменяется.
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Transactional
    public Employee save(Employee employee) {

        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new IllegalArgumentException(
                    "Для обновления сотрудника требуется корректный ID"
            );
        }

        logger.info("Обновление учётной записи сотрудника: id={}", employee.getId());

        EmployeeEntity entity = employeeRepository.findEntityById(employee.getId());

        EmployeeEntityMapper.updateEntity(employee, entity);

        EmployeeEntity saved =
                employeeRepository.save(entity);

        return EmployeeEntityMapper.toDomain(saved);
    }

    /**
     * Деактивирует учётную запись без удаления сотрудника из БД.
     *
     * <p>Запись сохраняется, чтобы не нарушать ссылки проектов
     * на создателя и последнего редактора.</p>
     *
     * @param id идентификатор сотрудника
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Transactional
    public void deactivateById(Long id) {
        EmployeeEntity entity = employeeRepository.findEntityById(id);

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
        EmployeeEntity entity = employeeRepository.findEntityById(id);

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

        return employeeRepository.findEntityById(id).isActive();
    }

    /**
     * Возвращает состояния активности сотрудников по их ID.
     *
     * @return соответствие ID сотрудника признаку активности
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Transactional(readOnly = true)
    public java.util.Map<Long, Boolean> getActiveStatuses() {
        logger.debug("Получение статусов активности сотрудников");

        return employeeRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(
                        EmployeeEntity::getId,
                        EmployeeEntity::isActive
                ));
    }

    /**
     * Возвращает страницу сотрудников или профилей с фильтрами по столбцам.
     * Фильтрация выполняется в БД до сортировки и пагинации.
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<Employee> findProfilesPage(
            EmployeeCatalogFilter filter, org.springframework.data.domain.Pageable pageable
    ) {
        logger.debug("Поиск страницы профилей сотрудников: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        List<org.springframework.data.jpa.domain.Specification<EmployeeEntity>> specifications = java.util.Arrays.asList(
                com.lb_calc_web.repository.specification.CatalogSpecifications.id(filter.id()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "firstName", filter.firstName()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "lastName", filter.lastName()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "email", filter.email()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.equal("role", filter.role()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.equal("active", filter.active()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.range(
                        "registrationDate", filter.registrationDateFrom(), filter.registrationDateTo())
        );
        var specification =
                com.lb_calc_web.repository.specification.CatalogSpecifications.all(specifications);
        return employeeRepository.findAll(specification, pageable)
                .map(EmployeeEntityMapper::toDomain);
    }

    /** Возвращает статусы только для сотрудников текущей страницы каталога. */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Transactional(readOnly = true)
    public java.util.Map<Long, Boolean> getActiveStatuses(Iterable<Long> ids) {
        logger.debug("Получение статусов активности сотрудников");

        return employeeRepository.findAllById(ids).stream()
                .collect(java.util.stream.Collectors.toMap(
                        EmployeeEntity::getId, EmployeeEntity::isActive));
    }

    /**
     * Возвращает профили сотрудников для аутентифицированных пользователей.
     * Метод не открывает административные операции и не возвращает данные учётных записей.
     */
    @Transactional(readOnly = true)
    public List<Employee> findAllProfiles() {
        logger.debug("Получение списка профилей сотрудников");

        return employeeRepository.findAll().stream()
                .map(EmployeeEntityMapper::toDomain)
                .toList();
    }

    /** Возвращает список сотрудников для административного управления. */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Transactional(readOnly = true)
    public List<Employee> findAll() {
        logger.debug("Получение списка сотрудников для администрирования");


        List<EmployeeEntity> entities =
                employeeRepository.findAll();

        entities.sort(
                Comparator.comparing(EmployeeEntity::getId)
        );

        return entities.stream()
                .map(EmployeeEntityMapper::toDomain)
                .toList();
    }

    /** Проверяет наличие учётной записи с указанным email. */
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        logger.debug("Проверка наличия учётной записи по email");


        return employeeRepository.existsByEmail(email);
    }

    /**
     * Возвращает доменную модель текущего сотрудника.
     */
    @Transactional(readOnly = true)
    public Employee getCurrentEmployee() {
        logger.debug("Получение текущего сотрудника");

        return EmployeeEntityMapper.toDomain(getCurrentEmployeeEntity());
    }


    private EmployeeEntity getCurrentEmployeeEntity() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new NoSuchElementException(
                    "Пользователь не аутентифицирован"
            );
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof EmployeePrincipal employeePrincipal) {
            return employeeRepository.findEntityById(employeePrincipal.getId());
        }

        return employeeRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new NoSuchElementException(
                        "Пользователь " + authentication.getName() + " не найден"
                ));
    }


}