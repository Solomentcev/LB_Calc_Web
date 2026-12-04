package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.ControlModule;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.ProjectEntity;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.mapper.entity.ALSEntityMapper;
import com.lb_calc_web.mapper.entity.ProjectEntityMapper;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.EmployeeRepository;
import com.lb_calc_web.repository.ProjectRepository;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import com.lb_calc_web.service.validation.ValidationError;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.validation.size.SizeValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;

/** Сервис координации жизненного цикла проектов и изменения их конфигураций ALS. */
@Service
public class ProjectService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProjectService.class);


    private final ProjectRepository projectRepository;
    private final ALSRepository alsRepository;
    private final EmployeeRepository employeeRepository;
    private final ALSService alsService;
    private final EmployeeService employeeService;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;
    private final String projectDefaultCompany;

    public ProjectService(
            ProjectRepository projectRepository,
            ALSRepository alsRepository,
            EmployeeRepository employeeRepository,
            ALSService alsService,
            EmployeeService employeeService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds,
            @Value("${project.company.default:Заказчик}") String projectDefaultCompany
    ) {
        this.projectRepository = projectRepository;
        this.alsRepository = alsRepository;
        this.employeeRepository = employeeRepository;
        this.alsService = alsService;
        this.employeeService = employeeService;
        this.sizeValidator = sizeValidator;
        this.sizeBounds = sizeBounds;
        this.projectDefaultCompany = projectDefaultCompany;
    }

    /**
     * Возвращает страницу полноценных доменных проектов с независимыми фильтрами.
     * Сотрудники загружаются запросом страницы, а состав ALS восстанавливается
     * маппером при преобразовании каждой сущности в доменную модель.
     * Пакетная загрузка связей ограничивается настройками {@code @BatchSize}.
     */
    @Transactional(readOnly = true)
    public Page<Project> findPage(
            ProjectCatalogFilter filter, Pageable pageable
    ) {
        Objects.requireNonNull(filter, "Фильтр не должен быть null");
        Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

        logger.debug("Поиск страницы проектов: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        List<Specification<ProjectEntity>> specifications = Arrays.asList(
                CatalogSpecifications.id(filter.id()),
                CatalogSpecifications.containsIgnoreCase("name", filter.name()),
                CatalogSpecifications.containsIgnoreCase("company", filter.company()),
                CatalogSpecifications.containsIgnoreCase("description", filter.description()),
                CatalogSpecifications.containsIgnoreCase("createdBy.firstName", filter.createdByFirstName()),
                CatalogSpecifications.containsIgnoreCase("createdBy.lastName", filter.createdByLastName()),
                CatalogSpecifications.containsIgnoreCase("updatedBy.firstName", filter.updatedByFirstName()),
                CatalogSpecifications.containsIgnoreCase("updatedBy.lastName", filter.updatedByLastName()),
                CatalogSpecifications.range("createdAt", filter.createdAtFrom(), filter.createdAtTo()),
                CatalogSpecifications.range("updatedAt", filter.updatedAtFrom(), filter.updatedAtTo())
        );
        Specification<ProjectEntity> specification = CatalogSpecifications.all(specifications);
        return projectRepository.findAll(specification, pageable)
                .map(entity -> ProjectEntityMapper.toDomain(entity, sizeBounds));
    }

    /** Возвращает все сохранённые проекты. */
    @Transactional(readOnly = true)
    public List<Project> findAll() {
        logger.debug("Получение списка проектов");
return projectRepository.findAllWithUsers()
                .stream()
                .map(entity -> ProjectEntityMapper.toDomain(entity, sizeBounds))
                .toList();
    }

    /** Находит проект по идентификатору. */
    @Transactional(readOnly = true)
    public Project findById(Long id) {
        logger.debug("Поиск проекта: id={}", id);
        ProjectEntity entity = projectRepository.findById(id).orElseThrow(() ->
                new NoSuchElementException("Проект с id " + id + " не найден"));

        return ProjectEntityMapper.toDomain(entity, sizeBounds);
    }

    /**
     * Создаёт доменный проект с начальной конфигурацией ALS.
     * Сохранение выполняется только после отправки формы.
     */
    @Transactional
    public Project createProject(Long employeeId) {
        logger.info("Создание проекта...");

        String company = getDefaultCompany();
        Project project = initProject(company, employeeId);
        project.addALS(alsService.createALS());
        return project;
    }

    /**
     * Инициализирует новый доменный проект.
     */
    public Project initProject(String company, Long employeeId) {
        logger.debug("Инициализация проекта: company={}", company);

        Employee currentEmployee = employeeService.findById(employeeId);
        LocalDate today = LocalDate.now();

        Project project = new Project(
                company,
                company,
                today,
                currentEmployee
        );
        project.setName(company + "_" + today);
        return project;
    }

    /**
     * Сохраняет доменный проект. Серверные metadata формируются
     * на основании сохранённой записи и текущего сотрудника.
     */
    @Transactional
    public Project saveProject(Project requested, Long employeeId) {
        logger.debug("Сохранение проекта: id={}, alsCount={}", requested == null ? null : requested.getId(), requested == null ? 0 : requested.getQuantityALS().size());

        Objects.requireNonNull(requested, "Проект не должен быть null");

        ProjectEntity existing = requested.getId() == null || requested.getId() <= 0 ? null
                : projectRepository.findById(requested.getId()).orElseThrow(() ->
                new NoSuchElementException("Проект с id " + requested.getId() + " не найден"));
        Employee currentEmployee = employeeService.findById(employeeId);
        assertCanModifyProject(
                existing != null,
                existing == null || existing.getCreatedBy() == null
                        ? null
                        : existing.getCreatedBy().getId(),
                currentEmployee
        );
        LocalDate today = LocalDate.now();

        String company = requested.getCompany();
        if (company == null || company.isBlank()) {
            company = existing == null
                    ? getDefaultCompany()
                    : existing.getCompany();
        }
        if (company == null || company.isBlank()) {
            company = getDefaultCompany();
        }

        String name = requested.getName();
        if (name == null || name.isBlank()) {
            name = existing == null
                    ? company + "_" + today
                    : existing.getName();
        }

        LocalDate createdAt = existing == null
                ? today
                : existing.getCreatedAt();
        Employee createdBy = existing == null
                ? currentEmployee
                : com.lb_calc_web.mapper.entity.EmployeeEntityMapper.toDomain(
                        existing.getCreatedBy()
                );

        Map<ALS, Integer> requestedConfigurations = requested.getQuantityALS();
        Project existingDomain = null;
        if (requestedConfigurations.isEmpty()) {
            if (existing == null) {
                requestedConfigurations = Map.of(alsService.createALS(), 1);
            } else {
                existingDomain = ProjectEntityMapper.toDomain(existing, sizeBounds);
                requestedConfigurations = existingDomain.getQuantityALS();
            }
        }

        Map<Long, ALS> alreadyLoadedConfigurations = existingDomain == null
                ? Map.of()
                : existingDomain.getQuantityALS().keySet().stream()
                        .filter(als -> als.getId() != null)
                        .collect(java.util.stream.Collectors.toMap(
                                ALS::getId,
                                als -> als,
                                (first, second) -> first,
                                LinkedHashMap::new
                        ));
        Map<ALS, Integer> savedConfigurations = persistProjectConfigurations(
                resolveProjectConfigurations(requestedConfigurations, alreadyLoadedConfigurations));
        Project domain = Project.restore(
                name,
                company,
                createdAt,
                createdBy,
                today,
                currentEmployee,
                savedConfigurations
        );
        domain.setId(existing == null ? null : existing.getId());

        persistProjectEntity(domain, existing);
        return domain;
    }

    /**
     * Не допускает перезаписи общей конфигурации ALS при сохранении проекта.
     * Если содержимое конфигурации изменилось относительно каталожной записи,
     * она сохраняется как новая конфигурация с отдельной идентичностью.
     */
    private Map<ALS, Integer> resolveProjectConfigurations(
            Map<ALS, Integer> requested,
            Map<Long, ALS> alreadyLoadedConfigurations
    ) {
        logger.debug("Выполнение resolveProjectConfigurations: requested={}, alreadyLoaded={}",
                requested, alreadyLoadedConfigurations == null ? 0 : alreadyLoadedConfigurations.size());

        Objects.requireNonNull(requested, "Состав проекта не должен быть null");
        Objects.requireNonNull(alreadyLoadedConfigurations, "Кэш загруженных ALS не должен быть null");

        List<Long> persistedIds = requested.keySet().stream()
                .map(ALS::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, ALS> persistedById = new LinkedHashMap<>(alreadyLoadedConfigurations);
        List<Long> idsToLoad = persistedIds.stream()
                .filter(id -> !persistedById.containsKey(id))
                .toList();
        if (!idsToLoad.isEmpty()) {
            alsService.findByIds(idsToLoad)
                    .forEach(als -> persistedById.put(als.getId(), als));
        }

        List<ALS> existingConfigurations = new ArrayList<>(requested.size());
        List<ALS> restoredConfigurations = new ArrayList<>(requested.size());
        List<Integer> quantities = new ArrayList<>(requested.size());
        requested.forEach((configuration, quantity) -> {
            ALS candidate = configuration.copy();
            ALS persisted = candidate.getId() == null
                    ? null : persistedById.get(candidate.getId());
            if (candidate.getId() != null && persisted == null) {
                throw new java.util.NoSuchElementException(
                        "ALS с id=" + candidate.getId() + " не найдена");
            }
            if (persisted == null) {
                candidate.clearModuleInstanceIds();
            }
            existingConfigurations.add(persisted);
            restoredConfigurations.add(candidate);
            quantities.add(quantity);
        });

        List<ALS> preparedConfigurations = alsService.prepareConfigurations(
                existingConfigurations, restoredConfigurations);
        Map<ALS, Integer> configurations = new LinkedHashMap<>();
        for (int index = 0; index < preparedConfigurations.size(); index++) {
            ALS candidate = preparedConfigurations.get(index);
            ALS persisted = existingConfigurations.get(index);
            if (persisted != null && !persisted.equals(candidate)) {
                candidate.setId(null);
                candidate.clearModuleInstanceIds();
            }
            configurations.merge(candidate, quantities.get(index), Math::addExact);
        }
        return configurations;
    }

    /** Сохраняет только новые или изменённые, уже подготовленные конфигурации проекта. */
    private Map<ALS, Integer> persistProjectConfigurations(Map<ALS, Integer> configurations) {
        logger.debug("Сохранение конфигураций ALS проекта: count={}", configurations == null ? null : configurations.size());

        List<Map.Entry<ALS, Integer>> entries = configurations.entrySet().stream().toList();
        List<Boolean> requiresSave = entries.stream()
                .map(entry -> entry.getKey().getId() == null)
                .toList();
        List<ALS> newConfigurations = entries.stream()
                .filter(entry -> entry.getKey().getId() == null)
                .map(Map.Entry::getKey)
                .toList();
        List<ALS> savedNewConfigurations = newConfigurations.isEmpty()
                ? List.of()
                : alsService.savePreparedALSBatch(newConfigurations);

        Map<ALS, Integer> savedConfigurations = new java.util.LinkedHashMap<>();
        int savedIndex = 0;
        for (int index = 0; index < entries.size(); index++) {
            Map.Entry<ALS, Integer> entry = entries.get(index);
            ALS saved = requiresSave.get(index)
                    ? savedNewConfigurations.get(savedIndex++)
                    : entry.getKey();
            savedConfigurations.merge(saved, entry.getValue(), Math::addExact);
        }
        return savedConfigurations;
    }

    /** Удаляет проект по идентификатору. */
    @Transactional
    public void deleteById(
            Long id,
            Long employeeId
    ) {
        logger.info(
                "Удаление проекта(id={})...",
                id
        );
        ProjectEntity entity = projectRepository.findById(id).orElseThrow(() ->
                new NoSuchElementException("Проект с id " + id + " не найден"));

        assertCanModifyProject(
                true,
                entity.getCreatedBy() == null ? null : entity.getCreatedBy().getId(),
                employeeService.findById(employeeId)
        );

        projectRepository.delete(entity);
    }

    /**
     * Добавляет одну единицу новой конфигурации ALS в проект.
     */
    @Transactional
    public Project addNewALSAndSaveProject(Long projectId, Long employeeId) {
        logger.debug("Добавление АКХ в проект: projectId={}", projectId);

        Project domain = findById(projectId);
        ALS initialALS = alsService.prepareConfiguration(null, alsService.createALS());
        domain.addALS(alsService.savePreparedALS(initialALS));
        return saveDomainProject(domain, employeeId);
    }

    /**
     * Удаляет одну единицу выбранной конфигурации ALS из проекта.
     */
    @Transactional
    public Project deleteALSAndSaveProject(
            Long projectId,
            Long alsId,
            Long employeeId
    ) {
        logger.debug("Удаление АКХ из проекта: projectId={}, alsId={}", projectId, alsId);

        Project domain = findById(projectId);
        ALS selectedDomain = domain.findALSById(alsId);

        if (domain.getQuantity(selectedDomain) == 0) {
            throw new NoSuchElementException(
                    "ALS с id " + alsId
                            + " не найден в проекте " + projectId
            );
        }

        domain.removeALS(selectedDomain);

        return saveDomainProject(domain, employeeId);
    }

    /**
     * Находит ALS внутри конкретного проекта.
     */
    @Transactional(readOnly = true)
    public ALS findALSInProject(Long projectId, Long alsId) {
        logger.debug("Поиск АКХ в проекте: projectId={}, alsId={}", projectId, alsId);

        return findById(projectId).findALSById(alsId);
    }

    /**
     * Находит LC внутри конкретного ALS конкретного проекта.
     */
    @Transactional(readOnly = true)
    public LC findLCInProject(Long projectId, Long alsId, Long lcId) {
        logger.debug("Поиск LC в проекте: projectId={}, alsId={}, lcId={}", projectId, alsId, lcId);

        return alsService.findModuleInALS(findALSInProject(projectId, alsId), lcId, LC.class);
    }

    /**
     * Находит LBC внутри конкретного ALS конкретного проекта.
     */
    @Transactional(readOnly = true)
    public LBC findLBCInProject(Long projectId, Long alsId, Long lbcId) {
        logger.debug("Поиск LBC в проекте: projectId={}, alsId={}, lbcId={}", projectId, alsId, lbcId);

        return alsService.findModuleInALS(findALSInProject(projectId, alsId), lbcId, LBC.class);
    }

    /**
     * Находит LB внутри конкретного ALS конкретного проекта.
     */
    @Transactional(readOnly = true)
    public LB findLBInProject(Long projectId, Long alsId, Long lbId) {
        logger.debug("Поиск LB в проекте: projectId={}, alsId={}, lbId={}", projectId, alsId, lbId);

        return alsService.findModuleInALS(findALSInProject(projectId, alsId), lbId, LB.class);
    }

    /**
     * Заменяет одну единицу ALS в доменном составе проекта.
     *
     * <p>Состав изменяется через доменную модель Project.
     * Сохранение проекта выполняется одной транзакцией.</p>
     */
    @Transactional
    public ALS replaceALSAndSaveProject(
            Long projectId,
            Long alsId,
            ALS replacement,
            Long employeeId
    ) {
        logger.debug("Замена АКХ в проекте: projectId={}, alsId={}", projectId, alsId);

        Objects.requireNonNull(replacement, "ALS не должен быть null");

        Project domain = findById(projectId);
        ALS oldConfiguration = domain.findALSById(alsId);

        /*
         * ID из URL определяет исходную конфигурацию.
         * Новая конфигурация получает отдельную идентичность, чтобы не менять
         * ALS, которая может использоваться в других проектах.
         */
        // Физическая модель управления берётся из сохранённой ALS, функции — из входной конфигурации.
        ControlModule controlModule = oldConfiguration.getControlModule();
        controlModule.setFunctionalConfiguration(replacement.getFunctionalConfiguration());
        replacement.replaceControlModule(controlModule);
        replacement = alsService.prepareConfiguration(oldConfiguration, replacement);
        replacement = replaceProjectConfiguration(domain, oldConfiguration, replacement);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, replacement);
    }

    /**
     * Сохраняет модуль управления конкретного ALS конкретного проекта.
     */
    @Transactional
    public ALS saveControlModuleAtProject(
            Long projectId,
            Long alsId,
            Long controlModuleId,
            ControlModule replacement,
            Long employeeId) {
        logger.debug("Сохранение модуля управления проекта: projectId={}, alsId={}, controlModuleId={}", projectId, alsId, controlModuleId);

        Objects.requireNonNull(replacement, "Модуль управления не должен быть null");
        if (!(replacement instanceof com.lb_calc_web.domain.model.Module replacementModule)) {
            throw new IllegalArgumentException("Управляющий модуль должен быть модулем ALS");
        }

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        replacementModule.setId(controlModuleId);

        ALS updated = alsService.replaceControlModule(original.copy(), replacement);
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, updated);
    }

    /**
     * Заменяет текущий control-модуль проекта на новый LBC.
     */
    @Transactional
    public ALS replaceWithNewLBCAtProject(
            Long projectId,
            Long alsId,
            Long employeeId
    ) {
        logger.debug("Замена модуля управления на LBC в проекте: projectId={}, alsId={}", projectId, alsId);

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        ALS updated = alsService.replaceWithNewLBC(original.copy());
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, updated);
    }

    /**
     * Преобразует LBC в LC и LB только в выбранном экземпляре ALS проекта.
     */
    @Transactional
    public ALS replaceWithNewLCAtProject(Long projectId, Long alsId, Long employeeId) {
        logger.debug("Преобразование LBC в LC в проекте: projectId={}, alsId={}", projectId, alsId);

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        ALS updated = alsService.replaceWithNewLC(original.copy());
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, updated);
    }

    /**
     * Добавляет LB в конкретный ALS конкретного проекта.
     */
    @Transactional
    public ALS addLBAtProject(
            Long projectId,
            Long alsId,
            Long employeeId
    ) {
        logger.debug("Добавление LB в проект: projectId={}, alsId={}", projectId, alsId);

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        ALS updated = alsService.addNewLB(original.copy());
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, updated);
    }

    /**
     * Сохраняет выбранный LB конкретного ALS проекта и возвращает сохранённую ALS.
     *
     * <p>Переданной модели LB присваиваются идентификаторы физического
     * вхождения из сохранённой конфигурации, в том числе при дедупликации ALS.</p>
     */
    @Transactional
    public ALS saveLBAtProject(
            Long projectId,
            Long alsId,
            Long lbInstanceId,
            LB replacement,
            Long employeeId
    ) {
        logger.debug("Сохранение LB в проекте: projectId={}, alsId={}, instanceId={}", projectId, alsId, lbInstanceId);

        Objects.requireNonNull(replacement, "LB не должен быть null");

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        int lbIndex = original.findLBIndexByInstanceId(lbInstanceId);
        long originalLBCount = original.getStorageModules().stream()
                .filter(LB.class::isInstance)
                .count();

        ALS updated = alsService.replaceLB(original.copy(), lbInstanceId, replacement);
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        ALS savedALS = findALSByConfiguration(savedProject, updated);
        long savedLBCount = savedALS.getStorageModules().stream()
                .filter(LB.class::isInstance)
                .count();

        if (savedLBCount != originalLBCount) {
            throw new IllegalStateException(
                    "После сохранения изменился состав LB в ALS"
            );
        }

        Module savedModule = savedALS.getModules().get(lbIndex);
        if (!(savedModule instanceof LB savedLB)) {
            throw new IllegalStateException(
                    "После сохранения на позиции LB оказался модуль другого типа"
            );
        }
        replacement.setId(savedLB.getId());
        replacement.setInstanceId(savedLB.getInstanceId());

        return savedALS;
    }

    /**
     * Удаляет LB из конкретного ALS конкретного проекта.
     */
    @Transactional
    public ALS deleteLBAtProject(
            Long projectId,
            Long alsId,
            Long lbInstanceId,
            Long employeeId
    ) {
        logger.debug("Удаление LB из проекта: projectId={}, alsId={}, instanceId={}", projectId, alsId, lbInstanceId);

        Project domain = findById(projectId);
        ALS original = domain.findALSById(alsId);
        ALS updated = alsService.deleteLB(original.copy(), lbInstanceId);
        updated = replaceProjectConfiguration(domain, original, updated);

        Project savedProject = saveDomainProject(domain, employeeId);
        return findALSByConfiguration(savedProject, updated);
    }


    /**
     * Заменяет конфигурацию ALS в проекте, создавая новую глобальную конфигурацию.
     * Существующая ALS может использоваться другими проектами, поэтому её запись
     * нельзя изменять при редактировании состава только одного проекта.
     */
    private ALS replaceProjectConfiguration(Project project, ALS current, ALS replacement) {
        logger.debug("Выполнение replaceProjectConfiguration: projectId={}, currentId={}, replacementId={}", project == null ? null : project.getId(), current == null ? null : current.getId(), replacement == null ? null : replacement.getId());

        replacement.setId(null);
        replacement.clearModuleInstanceIds();
        ALS saved = alsService.savePreparedALS(replacement);
        project.replaceALS(current, saved);
        return saved;
    }

    /**
     * Проверяет доменный проект после полного восстановления его конфигураций,
     * не сохраняя изменения в базе данных.
     *
     * @param requested восстановленный проект
     * @return проверенный доменный проект
     */
    @Transactional(readOnly = true)
    public Project previewProject(Project requested, Long employeeId) {
        logger.debug("Проверка проекта без сохранения: projectId={}", requested == null ? null : requested.getId());

        Objects.requireNonNull(requested, "Проект не должен быть null");

        Employee currentEmployee = employeeService.findById(employeeId);
        if (requested.getId() == null
                && requested.getName() != null && !requested.getName().isBlank()
                && requested.getCompany() != null && !requested.getCompany().isBlank()
                && requested.getCreatedAt() != null
                && !requested.getQuantityALS().isEmpty()) {
            requested.getQuantityALS().forEach((als, quantity) -> {
                ALS prepared = alsService.prepareConfiguration(null, als);
                for (int index = 0; index < quantity; index++) {
                    requested.replaceALS(als, prepared);
                }
            });
            Project preview = Project.restore(
                    requested.getName(),
                    requested.getCompany(),
                    requested.getCreatedAt(),
                    currentEmployee,
                    LocalDate.now(),
                    currentEmployee,
                    requested.getQuantityALS()
            );
            validateProject(preview);
            return preview;
        }

        ProjectEntity existing = requested.getId() == null || requested.getId() <= 0
                ? null
                : projectRepository.findById(requested.getId()).orElseThrow(() ->
                new NoSuchElementException("Проект с id " + requested.getId() + " не найден"));
        assertCanModifyProject(
                existing != null,
                existing == null || existing.getCreatedBy() == null
                        ? null
                        : existing.getCreatedBy().getId(),
                currentEmployee
        );
        LocalDate today = LocalDate.now();

        String company = requested.getCompany();
        if (company == null || company.isBlank()) {
            company = existing == null ? getDefaultCompany() : existing.getCompany();
        }
        String name = requested.getName();
        if (name == null || name.isBlank()) {
            name = existing == null ? company + "_" + today : existing.getName();
        }

        Map<ALS, Integer> configurations = requested.getQuantityALS();
        Project existingDomain = null;
        if (configurations.isEmpty()) {
            if (existing == null) {
                configurations = Map.of(alsService.createALS(), 1);
            } else {
                existingDomain = ProjectEntityMapper.toDomain(existing, sizeBounds);
                configurations = existingDomain.getQuantityALS();
            }
        }

        Map<Long, ALS> alreadyLoadedConfigurations = existingDomain == null
                ? Map.of()
                : existingDomain.getQuantityALS().keySet().stream()
                        .filter(als -> als.getId() != null)
                        .collect(java.util.stream.Collectors.toMap(
                                ALS::getId,
                                als -> als,
                                (first, second) -> first,
                                LinkedHashMap::new
                        ));
        configurations = resolveProjectConfigurations(configurations, alreadyLoadedConfigurations);

        Project restored = Project.restore(
                name,
                company,
                existing == null ? today : existing.getCreatedAt(),
                existing == null
                        ? currentEmployee
                        : com.lb_calc_web.mapper.entity.EmployeeEntityMapper.toDomain(existing.getCreatedBy()),
                today,
                currentEmployee,
                configurations
        );
        restored.setId(existing == null ? null : existing.getId());
        validateProject(restored);
        return restored;
    }

    /**
     * Заменяет модуль выбранной ALS и проверяет проект без сохранения.
     * Подготовка комплектации выполняется один раз внутри сценария проекта.
     */
    @Transactional(readOnly = true)
    public Project previewModuleReplacement(Long projectId, Long alsId, Long moduleInstanceId,
                                            com.lb_calc_web.domain.model.Module replacement) {
        logger.debug("Проверка замены модуля без сохранения: projectId={}, alsId={}, instanceId={}",
                projectId, alsId, moduleInstanceId);

        Objects.requireNonNull(replacement, "Новый модуль не должен быть null");
        Project project = findById(projectId);
        ALS current = project.findALSById(alsId);
        ALS updated;
        if (replacement instanceof ControlModule controlModule) {
            updated = alsService.replaceControlModule(current.copy(), controlModule);
        } else if (replacement instanceof LB lb) {
            Objects.requireNonNull(moduleInstanceId, "ID вхождения LB не должен быть null");
            updated = alsService.replaceLB(current.copy(), moduleInstanceId, lb);
        } else {
            throw new IllegalArgumentException("Неподдерживаемый тип заменяемого модуля");
        }

        updated.setId(alsId);
        project.replaceALS(current, updated);
        validateProject(project);
        return project;
    }

    /**
     * Заменяет одну выбранную конфигурацию ALS в копии состава проекта
     * и проверяет результат без сохранения в базе данных.
     *
     * @param projectId идентификатор проекта
     * @param alsId идентификатор выбранной конфигурации ALS
     * @param replacement полностью восстановленная конфигурация ALS
     * @return пересчитанный доменный проект
     */
    @Transactional(readOnly = true)
    public Project previewALSReplacement(Long projectId, Long alsId, ALS replacement) {
        logger.debug("Проверка замены АКХ без сохранения: projectId={}, alsId={}", projectId, alsId);

        Objects.requireNonNull(replacement, "Новая ALS не должна быть null");
        Project project = findById(projectId);
        ALS current = project.findALSById(alsId);
        // Физическая модель управляющего модуля берётся из агрегата, а функции — из формы ALS.
        ControlModule controlModule = current.getControlModule();
        controlModule.setFunctionalConfiguration(replacement.getFunctionalConfiguration());
        replacement.replaceControlModule(controlModule);
        replacement = alsService.prepareConfiguration(current, replacement);
        replacement.setId(alsId);
        project.replaceALS(current, replacement);
        validateProject(project);
        return project;
    }

    /**
     * Находит сохранённую конфигурацию ALS по её доменному содержимому.
     *
     * <p>Project возвращает независимые копии ключей Map, поэтому ID,
     * назначенный при сохранении копии, нельзя читать из исходного объекта.</p>
     */
    private ALS findALSByConfiguration(Project project, ALS configuration) {
        logger.debug("Поиск ALS по конфигурации: projectId={}, configurationId={}", project == null ? null : project.getId(), configuration == null ? null : configuration.getId());

        return project.getQuantityALS().keySet().stream()
                .filter(als -> als.equals(configuration))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "После сохранения изменённая ALS отсутствует в проекте"
                ));
    }

    /**
     * Сохраняет уже изменённый доменный проект.
     */
    private Project saveDomainProject(Project domain, Long employeeId) {
        logger.debug("Выполнение saveDomainProject: domainId={}", domain == null ? null : domain.getId());

        ProjectEntity existing = projectRepository.findById(domain.getId()).orElseThrow(() ->
                new NoSuchElementException("Проект с id " + domain.getId() + " не найден"));
        Employee currentEmployee = employeeService.findById(employeeId);
        assertCanModifyProject(
                existing != null,
                existing == null || existing.getCreatedBy() == null
                        ? null
                        : existing.getCreatedBy().getId(),
                currentEmployee
        );

        domain.setUpdatedBy(currentEmployee);

        persistProjectEntity(domain, existing);
        return domain;
    }

    /**
     * Сохраняет доменный проект и все уникальные конфигурации ALS.
     */
    private ProjectEntity persistProjectEntity(Project domain, ProjectEntity existing) {
        logger.debug("Сохранение проекта в хранилище: projectId={}, existing={}",
                domain == null ? null : domain.getId(), existing != null);
        /*
         * Project агрегирует одинаковые ALS, поэтому каждая уникальная
         * конфигурация сохраняется ровно один раз независимо от количества.
         */
        List<ALS> savedALS = new ArrayList<>(domain.getQuantityALS().keySet());
        if (savedALS.stream().anyMatch(als -> als.getId() == null)) {
            throw new IllegalStateException(
                    "Перед сохранением проекта все конфигурации ALS должны быть сохранены");
        }
        Map<ALS, ALSEntity> alsEntities = resolveALSEntities(savedALS);
        EmployeeEntity createdBy = employeeRepository.findEntityById(domain.getCreatedBy().getId());
        EmployeeEntity updatedBy = Objects.equals(domain.getCreatedBy().getId(), domain.getUpdatedBy().getId())
                ? createdBy
                : employeeRepository.findEntityById(domain.getUpdatedBy().getId());
        ProjectEntity entity;

        if (existing == null) {
            entity = ProjectEntityMapper.toEntity(domain, createdBy, updatedBy, alsEntities);
        } else {
            entity = existing;
            ProjectEntityMapper.updateEntity(domain, entity, createdBy, updatedBy, alsEntities);
        }

        ProjectEntity saved = projectRepository.save(entity);
        domain.setId(saved.getId());
        logger.info("Проект сохранён: id={}", saved.getId());
        return saved;
    }



    /**
     * Проверяет право текущего сотрудника изменять проект.
     *
     * <p>Администратор может изменять любой проект.
     * Менеджер может изменять только проекты, которые он создал.</p>
     *
     * @param projectExists {@code true}, если проект уже сохранён
     * @param ownerId идентификатор владельца проекта
     * @param currentEmployee текущий сотрудник
     * @throws AccessDeniedException если изменение запрещено
     */
    private void assertCanModifyProject(
            boolean projectExists,
            Long ownerId,
            Employee currentEmployee
    ) {
        logger.debug("Проверка прав изменения проекта: projectExists={}, ownerId={}, currentEmployeeId={}",
                projectExists, ownerId, currentEmployee == null ? null : currentEmployee.getId());

        if (!projectExists) {
            return;
        }

        if (currentEmployee == null
                || currentEmployee.getRole() == null) {
            throw new AccessDeniedException(
                    "Недостаточно прав для изменения проекта"
            );
        }

        if (currentEmployee.getRole() == Role.ROLE_ADMIN) {
            return;
        }

        boolean isOwner = currentEmployee.getRole() == Role.ROLE_MANAGER
                && Objects.equals(currentEmployee.getId(), ownerId);

        if (!isOwner) {
            throw new AccessDeniedException(
                    "Менеджер может изменять только собственные проекты"
            );
        }
    }

    /**
     * Получает JPA-ссылки на сохранённые конфигурации ALS для связей проекта.
     *
     * <p>Существование исходных конфигураций уже проверено при подготовке
     * проекта, а новые конфигурации сохранены сервисом ALS. Для установки
     * внешних ключей достаточно ссылок по ID без повторного чтения сущностей.</p>
     */
    private Map<ALS, ALSEntity> resolveALSEntities(
            List<ALS> savedALS
    ) {
        logger.debug("Выполнение метода resolveALSEntities");

        if (savedALS == null || savedALS.isEmpty()) {
            return Map.of();
        }

        Set<Long> ids = new LinkedHashSet<>();

        for (ALS als : savedALS) {
            if (als == null) {
                throw new IllegalArgumentException(
                        "ALS проекта не должен быть null"
                );
            }

            Long id = als.getId();
            if (id == null || id <= 0) {
                throw new IllegalStateException(
                        "После сохранения ALS не получил корректный id"
                );
            }
            ids.add(id);
        }

        /*
         * Существование конфигураций уже подтверждено при загрузке в
         * resolveProjectConfigurations(), а новые ALS только что сохранены.
         * Для связи проекта нужен только идентификатор, поэтому используем
         * JPA-ссылки без повторного SELECT полного графа ALS.
         */
        Map<Long, ALSEntity> entitiesById = new LinkedHashMap<>();
        for (Long id : ids) {
            entitiesById.put(id, alsRepository.getReferenceById(id));
        }

        Map<ALS, ALSEntity> resolved = new LinkedHashMap<>();
        for (ALS als : savedALS) {
            resolved.put(als, entitiesById.get(als.getId()));
        }
        return resolved;
    }

    private void validateProject(Project domain) {
        logger.debug("Выполнение validateProject: domainId={}", domain == null ? null : domain.getId());

        List<ValidationResult> results =
                sizeValidator.validateProject(domain);

        List<ValidationError> errors =
                results.stream()
                        .filter(
                                result ->
                                        !result.isValid()
                        )
                        .flatMap(
                                result ->
                                        result.getErrors()
                                                .stream()
                        )
                        .toList();

        if (errors.isEmpty()) {
            return;
        }

        ValidationResult combined =
                new ValidationResult(
                        "Project",
                        null
                );

        errors.forEach(
                combined::addError
        );

        throw new ValidationSizeException(
                combined
        );
    }

    /**
     * Возвращает значение компании по умолчанию.
     *
     * <p>Если внешняя настройка содержит строку с типичными признаками
     * неверно декодированной кириллицы, используется безопасное значение
     * по умолчанию. Это предотвращает сохранение новых проектов с кракозябрами.</p>
     *
     * @return название компании по умолчанию
     */
    private String getDefaultCompany() {
        String configured = projectDefaultCompany;

        if (configured.contains("Ð")
                || configured.contains("Ñ")
                || configured.contains("Ã")
                || configured.contains("Â")) {
            logger.warn(
                    "Настройка project.company.default содержит некорректно декодированный текст; "
                            + "используется значение по умолчанию"
            );
            return "Заказчик";
        }

        return configured;
    }
}