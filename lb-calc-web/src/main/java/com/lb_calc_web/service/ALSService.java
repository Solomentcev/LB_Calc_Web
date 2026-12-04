package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.ControlModule;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;
import com.lb_calc_web.mapper.entity.ALSEntityMapper;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.repository.ProjectALSRepository;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.validation.size.SizeValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/** Сервис координации доменных операций с конфигурациями ALS и вложенными модулями. */
@Service
public class ALSService {

    private static final Logger logger = LoggerFactory.getLogger(ALSService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final ALSRepository alsRepository;
    private final LBRepository lbRepository;
    private final LCRepository lcRepository;
    private final LBCRepository lbcRepository;
    private final ProjectALSRepository projectALSRepository;
    private final LBService lbService;
    private final LCService lcService;
    private final LBCService lbcService;
    private final SizeValidator sizeValidator;
    private final EquipmentService equipmentService;
    private final SizeBounds sizeBounds;

    public ALSService(
            ALSRepository alsRepository,
            LBRepository lbRepository,
            LCRepository lcRepository,
            LBCRepository lbcRepository,
            ProjectALSRepository projectALSRepository,
            LBService lbService,
            LCService lcService,
            LBCService lbcService,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            EquipmentService equipmentService,
            SizeBounds sizeBounds
    ) {
        this.alsRepository = Objects.requireNonNull(alsRepository);
        this.lbRepository = Objects.requireNonNull(lbRepository);
        this.lcRepository = Objects.requireNonNull(lcRepository);
        this.lbcRepository = Objects.requireNonNull(lbcRepository);
        this.projectALSRepository = Objects.requireNonNull(projectALSRepository);
        this.lbService = Objects.requireNonNull(lbService);
        this.lcService = Objects.requireNonNull(lcService);
        this.lbcService = Objects.requireNonNull(lbcService);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.equipmentService = Objects.requireNonNull(equipmentService);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
    }

    /**
     * Возвращает страницу ALS с фильтрами по информационным столбцам.
     * Access проверяется через EXISTS, чтобы не размножать строки из ElementCollection.
     */
    @Transactional(readOnly = true)
    public Page<ALS> findPage(
            ModuleCatalogFilter filter, Pageable pageable
    ) {
        Objects.requireNonNull(filter, "Фильтр не должен быть null");
        Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

        logger.debug("Поиск АКХ: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        List<Specification<ALSEntity>> specifications = Arrays.asList(
                CatalogSpecifications.id(filter.id()),
                CatalogSpecifications.containsIgnoreCase("name", filter.name()),
                CatalogSpecifications.range("height", filter.heightMin(), filter.heightMax()),
                CatalogSpecifications.range("width", filter.widthMin(), filter.widthMax()),
                CatalogSpecifications.range("depth", filter.depthMin(), filter.depthMax()),
                CatalogSpecifications.range("upperFrame", filter.upperFrameMin(), filter.upperFrameMax()),
                CatalogSpecifications.range("bottomFrame", filter.bottomFrameMin(), filter.bottomFrameMax()),
                CatalogSpecifications.range("countCells", filter.countCellsMin(), filter.countCellsMax()),
                CatalogSpecifications.equal("positionControlModule", filter.positionControlModule() == null
                        ? null : filter.positionControlModule().name()),
                CatalogSpecifications.equal("displayPurpose", filter.displayPurpose()),
                CatalogSpecifications.accessPurpose(filter.accessPurpose()),
                CatalogSpecifications.equal("paymentPurpose", filter.paymentPurpose()),
                CatalogSpecifications.equal("printerPurpose", filter.printerPurpose()),
                CatalogSpecifications.equal("colorBody", filter.colorBody()),
                CatalogSpecifications.equal("colorDoor", filter.colorDoor())
        );
        Specification<ALSEntity> specification = CatalogSpecifications.all(specifications);
        return alsRepository.findAll(specification, pageable)
                .map(entity -> ALSEntityMapper.toDomain(entity, sizeBounds));
    }

    /** Возвращает все сохранённые конфигурации ALS. */
    @Transactional(readOnly = true)
    public List<ALS> findAll() {
        logger.debug("Получение списка АКХ");
        return alsRepository.findAll().stream()
                .sorted(Comparator.comparing(ALSEntity::getId))
                .map(entity -> ALSEntityMapper.toDomain(entity, sizeBounds))
                .toList();
    }

    /** Находит конфигурацию ALS по идентификатору. */
    @Transactional(readOnly = true)
    public ALS findById(Long id) {
        logger.debug("Загрузка АКХ: id={}", id);
        if (id == null || id <= 0) {
            throw new NoSuchElementException("ALS с id=" + id + " не найден");
        }
        return ALSEntityMapper.toDomain(alsRepository.findEntityById(id), sizeBounds);
    }

    /** Пакетно загружает конфигурации ALS по идентификаторам. */
    @Transactional(readOnly = true)
    public List<ALS> findByIds(Collection<Long> ids) {
        Objects.requireNonNull(ids, "Список идентификаторов ALS не должен быть null");
        logger.debug("Пакетная загрузка ALS: count={}", ids.size());
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Список должен содержать только положительные идентификаторы ALS");
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        return alsRepository.findAllById(ids).stream()
                .map(entity -> ALSEntityMapper.toDomain(entity, sizeBounds))
                .toList();
    }

    /** Создаёт доменную конфигурацию ALS с параметрами по умолчанию. */
    @Transactional
    public ALS createALS() {
        int height = sizeBounds.getHeightDefault();
        int depth = sizeBounds.getDepthDefault();
        int upperFrame = sizeBounds.getUpperFrameDefault();
        int bottomFrame = sizeBounds.getBottomFrameDefault();
        Colors colorBody = sizeBounds.getAlsDefaultBodyColor();
        Colors colorDoor = sizeBounds.getAlsDefaultDoorColor();

        LC lc = lcService.createLC(height, depth, upperFrame, bottomFrame, colorBody);
        LB lb = lbService.createLB(height, depth, upperFrame, bottomFrame, colorBody, colorDoor);

        PositionControlModule position = sizeBounds.getAlsDefaultControlPosition();

        List<Module> modules = new ArrayList<>();
        switch (position) {
            case LEFT -> {
                modules.add(lc);
                modules.add(lb);
            }
            case RIGHT -> {
                modules.add(lb);
                modules.add(lc);
            }
            case CENTER -> throw new IllegalStateException(
                    "Положение CENTER недопустимо для ALS с одним LB");
        }

        ALS als = new ALS(height, depth, upperFrame, bottomFrame, colorBody, colorDoor, modules);
        logger.info("Создана АКХ: {}", als.getName());
        return als;
    }

    /** Сохраняет доменную конфигурацию ALS, подготавливая её перед записью. */
    @Transactional
    public ALS saveALS(ALS domain) {
        logger.debug("Сохранение ALS: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "ALS не должен быть null");
        findOrCreateLockService.acquire();
        Optional<ALSEntity> existing = domain.getId() == null
                ? Optional.empty()
                : Optional.of(alsRepository.findEntityById(domain.getId()));
        ALS existingDomain = existing
                .map(entity -> ALSEntityMapper.toDomain(entity, sizeBounds))
                .orElse(null);
        ALS prepared = prepareConfiguration(existingDomain, domain);
        validatePreparedForSave(prepared);
        return persistALS(domain, prepared, existing, new ArrayList<>(), new ArrayList<>());
    }

    /**
     * Сохраняет уже подготовленную конфигурацию без повторного разрешения оборудования.
     * Используется только внутри application-сценариев, которые выполнили prepareConfiguration.
     */
    ALS savePreparedALS(ALS domain) {
        Objects.requireNonNull(domain, "ALS не должен быть null");
        findOrCreateLockService.acquire();
        return savePreparedALSWithinLockedTransaction(domain, new ArrayList<>(), new ArrayList<>());
    }

    /**
     * Сохраняет несколько подготовленных конфигураций ALS под одной общей блокировкой.
     * Используется при сохранении проекта с несколькими новыми конфигурациями.
     * Кэш модулей общий для всего пакета, поэтому одинаковые модули разрешаются один раз.
     */
    List<ALS> savePreparedALSBatch(Collection<ALS> domains) {
        Objects.requireNonNull(domains, "Список конфигураций ALS не должен быть null");
        List<ALS> requested = List.copyOf(domains);
        if (requested.isEmpty()) {
            return List.of();
        }

        logger.debug("Пакетное сохранение подготовленных ALS: count={}", requested.size());
        findOrCreateLockService.acquire();

        List<Module> resolvedDomains = new ArrayList<>();
        List<ModuleEntity> resolvedEntities = new ArrayList<>();
        return requested.stream()
                .map(domain -> savePreparedALSWithinLockedTransaction(
                        domain, resolvedDomains, resolvedEntities))
                .toList();
    }

    /** Сохраняет одну подготовленную ALS при уже полученной блокировке Find-or-Create. */
    private ALS savePreparedALSWithinLockedTransaction(
            ALS domain,
            List<Module> resolvedDomains,
            List<ModuleEntity> resolvedEntities
    ) {
        logger.debug("Сохранение подготовленной ALS: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "ALS не должен быть null");
        validatePreparedForSave(domain);
        Optional<ALSEntity> existing = domain.getId() == null
                ? Optional.empty()
                : Optional.of(alsRepository.findEntityById(domain.getId()));
        return persistALS(domain, domain, existing, resolvedDomains, resolvedEntities);
    }

    /** Выполняет persistence-сценарий для уже проверенной доменной конфигурации. */
    private ALS persistALS(
            ALS requested,
            ALS domain,
            Optional<ALSEntity> existing,
            List<Module> resolvedDomains,
            List<ModuleEntity> resolvedEntities
    ) {
        logger.debug("Сохранение ALS в хранилище: requestedId={}, domainId={}, existing={}",
                requested == null ? null : requested.getId(),
                domain == null ? null : domain.getId(),
                existing != null && existing.isPresent());
        Optional<ALSEntity> duplicate = findDuplicate(domain);
        if (duplicate.isPresent()) {
            domain.setId(duplicate.get().getId());
            ALSEntityMapper.restoreModuleIdentities(domain, duplicate.get());
            if (requested != domain) {
                ALSEntityMapper.restoreModuleIdentities(requested, duplicate.get());
            }
            requested.setId(domain.getId());
            logger.info("Такая ALS уже существует: id={}", domain.getId());
            return domain;
        }

        List<ModuleEntity> moduleEntities = domain.getModules().stream()
                .map(module -> resolveModule(module, resolvedDomains, resolvedEntities))
                .toList();
        ALSEntity entity;
        if (existing.isPresent()) {
            entity = existing.get();
            List<Long> existingInstanceIds = entity.getModules().stream()
                    .map(com.lb_calc_web.entity.ALSModuleEntity::getId)
                    .toList();
            List<Long> requestedInstanceIds = domain.getModules().stream()
                    .map(Module::getInstanceId)
                    .toList();
            if (!existingInstanceIds.equals(requestedInstanceIds)) {
                entity.moveModuleOrdersToTemporary();
                alsRepository.flush();
            }
            ALSEntityMapper.updateEntity(domain, entity, moduleEntities);
        } else {
            entity = ALSEntityMapper.toEntity(domain, moduleEntities);
        }
        ALSEntity saved = alsRepository.save(entity);
        domain.setId(saved.getId());
        ALSEntityMapper.restoreModuleIdentities(domain, saved);
        if (requested != domain) {
            ALSEntityMapper.restoreModuleIdentities(requested, saved);
        }
        requested.setId(saved.getId());
        logger.info("АКХ сохранена: id={}", saved.getId());
        return domain;
    }

    /** Удаляет сохранённую конфигурацию ALS. */
    @Transactional
    public void deleteALS(Long id) {
        logger.debug("Удаление АКХ: id={}", id);
        if (id == null || id <= 0) {
            throw new NoSuchElementException("ALS с id=" + id + " не найден");
        }

        if (projectALSRepository.existsByAls_Id(id)) {
            throw new IllegalStateException(
                    "Нельзя удалить ALS с id=" + id + ": конфигурация используется в проектах");
        }
        ALSEntity entity = alsRepository.findEntityById(id);
        alsRepository.delete(entity);
    }

    /** Добавляет в ALS новый модуль хранения LB. */
    public ALS addNewLB(ALS als) {
        logger.debug("Добавление LB в АКХ: alsId={}", als == null ? null : als.getId());

        Objects.requireNonNull(als, "ALS не должен быть null");
        als.addStorageModule(lbService.createLB(
                als.getHeight(), als.getDepth(), als.getUpperFrame(), als.getBottomFrame(),
                als.getColorBody(), als.getColorDoor()));
        return als;
    }

    /** Удаляет из ALS выбранный экземпляр LB. */
    public ALS deleteLB(ALS als, Long lbInstanceId) {
        logger.debug("Удаление LB из АКХ: alsId={}, instanceId={}", als == null ? null : als.getId(), lbInstanceId);
        Objects.requireNonNull(als, "ALS не должен быть null");
        als.removeModuleAt(als.findLBIndexByInstanceId(lbInstanceId));
        return als;
    }

    /** Заменяет только выбранный экземпляр LB в конфигурации ALS. */
    public ALS replaceLB(ALS als, Long lbInstanceId, LB replacement) {
        logger.debug("Замена LB в АКХ: alsId={}, instanceId={}, replacementId={}",
                als == null ? null : als.getId(), lbInstanceId, replacement == null ? null : replacement.getId());
        Objects.requireNonNull(als, "ALS не должен быть null");
        Objects.requireNonNull(replacement, "Новый LB не должен быть null");
        als.replaceModuleAt(als.findLBIndexByInstanceId(lbInstanceId), replacement);
        return als;
    }

    /** Находит модуль указанного типа внутри конфигурации ALS. */
    public <T extends Module> T findModuleInALS(ALS als, Long moduleId, Class<T> moduleType) {
        logger.debug("Поиск модуля в АКХ: alsId={}, moduleId={}, type={}", als == null ? null : als.getId(), moduleId, moduleType == null ? null : moduleType.getSimpleName());

        Objects.requireNonNull(als, "ALS не должен быть null");
        Objects.requireNonNull(moduleId, "Идентификатор модуля не должен быть null");
        Objects.requireNonNull(moduleType, "Тип модуля не должен быть null");

        if (moduleType == LB.class) {
            return moduleType.cast(als.getModules().get(als.findLBIndexByInstanceId(moduleId)));
        }

        return als.getModules().stream()
                .filter(moduleType::isInstance)
                .map(moduleType::cast)
                .filter(module -> Objects.equals(module.getId(), moduleId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        moduleType.getSimpleName() + " с id " + moduleId
                                + " не найден в ALS " + als.getId()
                ));
    }

    /** Заменяет модуль управления ALS, проверяя его тип и идентификатор. */
    public ALS replaceControlModule(ALS als, ControlModule replacement) {
        logger.debug("Замена модуля управления АКХ: alsId={}, replacementType={}", als.getId(), replacement == null ? null : replacement.getClass().getSimpleName());

        Objects.requireNonNull(als, "ALS не должен быть null");
        Objects.requireNonNull(replacement, "Новый модуль управления не должен быть null");
        if (!(replacement instanceof Module replacementModule)) {
            throw new IllegalArgumentException("Управляющий модуль должен быть модулем ALS");
        }
        ControlModule current = als.getControlModule();
        if (!(current instanceof Module currentModule)
                || current.getClass() != replacement.getClass()
                || !Objects.equals(currentModule.getId(), replacementModule.getId())) {
            throw new NoSuchElementException(
                    "Модуль управления с id " + replacementModule.getId()
                            + " не найден в ALS " + als.getId());
        }
        prepareForReplacement(als, replacement);
        als.replaceControlModule(replacement);
        return als;
    }

    /**
     * Заменяет LBC модулем LC. Встроенная часть хранения LBC удаляется.
     */
    public ALS replaceWithNewLC(ALS als) {
        logger.debug("Преобразование LBC в LC: alsId={}", als == null ? null : als.getId());

        Objects.requireNonNull(als, "ALS не должен быть null");
        LBC current = als.getLBC();
        if (current == null) {
            throw new NoSuchElementException(
                    "В ALS " + als.getId() + " отсутствует модуль LBC");
        }

        LC replacement = new LC(
                current.getHeight(),
                current.getWidth(),
                current.getDepth(),
                current.getUpperFrame(),
                current.getBottomFrame(),
                current.getColorBody(),
                current.getColorDoor(),
                current.getControlConfiguration(),
                sizeBounds
        );

        als.replaceLBCWithLC(replacement);
        return als;
    }

    /** Заменяет LBC на LC и сохраняет обновлённую ALS. */
    @Transactional
    public ALS replaceWithNewLCAndSaveALS(Long alsId) {
        logger.debug("Преобразование LBC в LC с сохранением АКХ: alsId={}", alsId);

        return updateExistingALS(alsId, this::replaceWithNewLC);
    }

    /** Заменяет управляющий модуль ALS новым модулем LBC. */
    public ALS replaceWithNewLBC(ALS als) {
        logger.debug("Замена модуля управления на LBC: alsId={}", als == null ? null : als.getId());

        Objects.requireNonNull(als, "ALS не должен быть null");
        LBC replacement = lbcService.createLBC(
                als.getHeight(), als.getDepth(), als.getUpperFrame(), als.getBottomFrame(),
                als.getColorBody(), als.getColorDoor());
        ControlModule current = als.getControlModule();
        if (current != null) {
            replacement.setControlConfiguration(current.getControlConfiguration());
        }
        // Новый LBC получает новую идентичность, поэтому не проходит проверку замены по старому ID.
        als.replaceControlModule(replacement);
        return als;
    }

    /** Добавляет LB в сохранённую ALS и сохраняет обновлённую конфигурацию. */
    @Transactional
    public ALS addNewLBAndSaveALS(Long alsId) {
        logger.debug("Добавление LB с сохранением АКХ: alsId={}", alsId);

        return updateExistingALS(alsId, this::addNewLB);
    }

    /** Удаляет выбранный LB из сохранённой ALS и сохраняет результат. */
    @Transactional
    public ALS deleteLBAndSaveALS(Long alsId, Long lbId) {
        logger.debug("Удаление LB с сохранением АКХ: alsId={}, lbId={}", alsId, lbId);

        return updateExistingALS(alsId, als -> deleteLB(als, lbId));
    }

    /** Заменяет выбранный LB в сохранённой ALS и сохраняет результат. */
    @Transactional
    public ALS replaceLBAndSaveALS(Long alsId, Long lbId, LB replacement) {
        logger.debug("Замена LB с сохранением АКХ: alsId={}, lbId={}", alsId, lbId);

        Objects.requireNonNull(replacement, "Новый LB не должен быть null");
        return updateExistingALS(alsId, als -> replaceLB(als, lbId, replacement));
    }

    /**
     * Загружает существующую ALS один раз, изменяет агрегат и сохраняет его.
     * Блокировка берётся до чтения, чтобы сценарий целиком выполнялся
     * относительно актуального состояния конфигурации.
     */
    private ALS updateExistingALS(Long alsId, UnaryOperator<ALS> operation) {
        logger.debug("Обновление существующей ALS: id={}", alsId);
        if (alsId == null || alsId <= 0) {
            throw new NoSuchElementException("ALS с id=" + alsId + " не найден");
        }
        Objects.requireNonNull(operation, "Операция изменения ALS не должна быть null");

        findOrCreateLockService.acquire();
        ALSEntity existingEntity = alsRepository.findEntityById(alsId);
        ALS original = ALSEntityMapper.toDomain(existingEntity, sizeBounds);
        ALS updated = Objects.requireNonNull(
                operation.apply(original),
                "Операция изменения ALS не должна возвращать null");
        validatePreparedForSave(updated);
        return persistALS(updated, updated, Optional.of(existingEntity), new ArrayList<>(), new ArrayList<>());
    }

    /** Заменяет модуль управления в ALS и сохраняет обновлённую конфигурацию. */
    @Transactional
    public ALS replaceControlModuleAndSaveALS(Long alsId, ControlModule replacement) {
        logger.debug("Замена модуля управления с сохранением АКХ: alsId={}, replacementType={}",
                alsId, replacement == null ? null : replacement.getClass().getSimpleName());
        Objects.requireNonNull(replacement, "Новый модуль управления не должен быть null");

        return updateExistingALS(alsId, als -> replaceControlModule(als, replacement));
    }

    /** Заменяет управляющий модуль на новый LBC и сохраняет ALS. */
    @Transactional
    public ALS replaceWithNewLBCAndSaveALS(Long alsId) {
        logger.debug("Замена модуля управления на LBC с сохранением АКХ: alsId={}", alsId);

        return updateExistingALS(alsId, this::replaceWithNewLBC);
    }

    /**
     * Подготавливает восстановленную конфигурацию ALS к использованию.
     * Подбирает недостающую физическую комплектацию и сохраняет идентичность
     * неизменённых модулей относительно исходной конфигурации.
     */
    public ALS prepareConfiguration(ALS existing, ALS restored) {
        logger.debug("Подготовка конфигурации АКХ: existingId={}, restoredId={}",
                existing == null ? null : existing.getId(), restored == null ? null : restored.getId());
        return prepareConfiguration(existing, restored, null);
    }

    /**
     * Пакетно подготавливает конфигурации ALS, используя один снимок каталога оборудования.
     * Порядок результатов соответствует порядку входных списков.
     */
    List<ALS> prepareConfigurations(List<ALS> existingConfigurations, List<ALS> restoredConfigurations) {
        logger.debug("Пакетная подготовка конфигураций ALS: count={}",
                restoredConfigurations == null ? null : restoredConfigurations.size());
        Objects.requireNonNull(existingConfigurations, "Список исходных ALS не должен быть null");
        Objects.requireNonNull(restoredConfigurations, "Список восстанавливаемых ALS не должен быть null");
        if (existingConfigurations.size() != restoredConfigurations.size()) {
            throw new IllegalArgumentException("Списки исходных и восстанавливаемых ALS должны иметь одинаковый размер");
        }
        if (restoredConfigurations.isEmpty()) {
            return List.of();
        }

        boolean needsCatalog = false;
        for (int index = 0; index < restoredConfigurations.size(); index++) {
            ALS existing = existingConfigurations.get(index);
            ALS restored = Objects.requireNonNull(
                    restoredConfigurations.get(index), "Восстанавливаемая ALS не должна быть null");
            if (!canReuseFallback(existing, restored)) {
                needsCatalog = true;
                break;
            }
        }
        List<Equipment> catalog = needsCatalog ? equipmentService.findAll() : List.of();
        List<ALS> prepared = new ArrayList<>(restoredConfigurations.size());
        for (int index = 0; index < restoredConfigurations.size(); index++) {
            prepared.add(prepareConfiguration(
                    existingConfigurations.get(index), restoredConfigurations.get(index), catalog));
        }
        return List.copyOf(prepared);
    }

    private ALS prepareConfiguration(ALS existing, ALS restored, Collection<Equipment> catalog) {
        logger.debug("Подготовка ALS с каталогом: existingId={}, restoredId={}, catalogLoaded={}",
                existing == null ? null : existing.getId(),
                restored == null ? null : restored.getId(),
                catalog != null);
        Objects.requireNonNull(restored, "Восстановленная ALS не должна быть null");
        ControlConfiguration fallback = existing == null ? null
                : existing.getControlModule().getControlConfiguration();
        ControlConfiguration configuration = restored.getControlModule().getControlConfiguration();
        if (canReuseFallback(existing, restored)) {
            restored.setControlConfiguration(fallback.copy());
        } else {
            Collection<Equipment> availableEquipment = catalog == null
                    ? equipmentService.findAll() : catalog;
            configuration.prepareFunctionalEquipment(fallback, availableEquipment);
            restored.setControlConfiguration(configuration);
        }
        return preserveExistingModules(existing, restored);
    }

    private boolean canReuseFallback(ALS existing, ALS restored) {
        logger.debug("Проверка возможности повторного использования комплектации: existingId={}, restoredId={}",
                existing == null ? null : existing.getId(), restored == null ? null : restored.getId());
        if (existing == null) {
            return false;
        }
        ControlConfiguration fallback = existing.getControlModule().getControlConfiguration();
        ControlConfiguration configuration = restored.getControlModule().getControlConfiguration();
        return configuration.equals(fallback)
                || (configuration.getEquipment().isEmpty()
                && configuration.getFunctionalConfiguration().equals(fallback.getFunctionalConfiguration()));
    }

    /**
     * Подготавливает модуль управления к замене в ALS: согласует физическую
     * комплектацию и проверяет требования конкретного типа модуля.
     */
    private void prepareForReplacement(ALS existing, ControlModule domain) {
        logger.debug("Подготовка замены модуля управления: alsId={}, replacementType={}",
                existing == null ? null : existing.getId(),
                domain == null ? null : domain.getClass().getSimpleName());

        Objects.requireNonNull(existing, "Исходная ALS не должна быть null");
        Objects.requireNonNull(domain, "Новый модуль управления не должен быть null");

        if (!(domain instanceof LC) && !(domain instanceof LBC)) {
            throw new IllegalArgumentException("Неподдерживаемый тип модуля управления");
        }

        ALS candidate = existing.copy();
        candidate.replaceControlModule(domain);
        ALS prepared = prepareConfiguration(existing, candidate);
        domain.setControlConfiguration(prepared.getControlModule().getControlConfiguration());

        try {
            domain.getControlConfiguration().validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            ValidationResult result = new ValidationResult(
                    domain instanceof LC ? "LC" : "LBC",
                    domain instanceof Module module ? module.getId() : null
            );
            result.addError("domainModel", exception.getMessage(), null, null, null);
            throw new ValidationSizeException(result);
        }
    }

    /**
     * Сохраняет идентичность и пользовательские тексты неизменённых модулей
     * при обновлении агрегата из представленной конфигурации.
     */
    private ALS preserveExistingModules(ALS existingALS, ALS restored) {
        logger.debug("Выполнение preserveExistingModules: existingALSId={}, restoredId={}", existingALS == null ? null : existingALS.getId(), restored == null ? null : restored.getId());

        Objects.requireNonNull(restored, "Восстановленная ALS не должна быть null");
        if (existingALS == null) {
            return restored;
        }

        List<Module> previousModules = existingALS.getModules();
        List<Module> restoredModules = restored.getModules();
        List<Module> mergedModules = new ArrayList<>(restoredModules.size());
        boolean[] matchedPreviousModules = new boolean[previousModules.size()];
        for (Module currentModule : restoredModules) {
            int previousIndex = -1;
            if (currentModule.getInstanceId() != null) {
                for (int index = 0; index < previousModules.size(); index++) {
                    Module previousModule = previousModules.get(index);
                    if (!matchedPreviousModules[index]
                            && previousModule.getClass() == currentModule.getClass()
                            && Objects.equals(previousModule.getInstanceId(), currentModule.getInstanceId())) {
                        previousIndex = index;
                        break;
                    }
                }
            } else if (currentModule.getId() != null) {
                for (int index = 0; index < previousModules.size(); index++) {
                    Module previousModule = previousModules.get(index);
                    if (!matchedPreviousModules[index]
                            && previousModule.getClass() == currentModule.getClass()
                            && previousModule.getInstanceId() == null
                            && Objects.equals(previousModule.getId(), currentModule.getId())) {
                        previousIndex = index;
                        break;
                    }
                }
            }
            if (previousIndex < 0 && currentModule.getInstanceId() == null) {
                for (int index = 0; index < previousModules.size(); index++) {
                    if (!matchedPreviousModules[index]
                            && previousModules.get(index).equals(currentModule)) {
                        previousIndex = index;
                        break;
                    }
                }
            }

            if (previousIndex >= 0) {
                matchedPreviousModules[previousIndex] = true;
                Module previousModule = previousModules.get(previousIndex);
                mergedModules.add(previousModule.equals(currentModule) ? previousModule : currentModule);
            } else {
                mergedModules.add(currentModule);
            }
        }

        boolean unchangedConfiguration = existingALS.equals(restored);
        return ALS.restoreText(
                restored,
                unchangedConfiguration ? existingALS.getName() : restored.getName(),
                unchangedConfiguration ? existingALS.getDescription() : restored.getDescription(),
                mergedModules
        );
    }

    private Optional<ALSEntity> findDuplicate(ALS domain) {
        logger.debug("Выполнение findDuplicate: domainId={}", domain == null ? null : domain.getId());

        return alsRepository.findCandidates(
                        domain.getHeight(), domain.getWidth(), domain.getDepth(), domain.getUpperFrame(),
                        domain.getBottomFrame(), domain.getColorBody(), domain.getColorDoor(),
                        domain.getFunctionalConfiguration().getDisplay(),
                        domain.getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.PIN),
                        domain.getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.RFID),
                        domain.getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.BAR_CODE),
                        domain.getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.QR_CODE),
                        domain.getFunctionalConfiguration().getPayment(),
                        domain.getFunctionalConfiguration().getPrinter())
                .stream()
                .filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
                .filter(entity -> domain.equals(ALSEntityMapper.toDomain(entity, sizeBounds)))
                .findFirst();
    }

    /**
     * Разрешает каталожные конфигурации модулей и переиспользует уже разрешённые
     * доменные модели, не загружая повторно JPA-сущности для сравнения.
     */
    private ModuleEntity resolveModule(
            Module domain,
            List<Module> resolvedDomains,
            List<ModuleEntity> resolvedEntities
    ) {
        logger.debug("Выполнение resolveModule: domainId={}", domain == null ? null : domain.getId());

        Objects.requireNonNull(domain, "Доменный модуль не должен быть null");
        Objects.requireNonNull(resolvedDomains, "Кэш доменных модулей не должен быть null");
        Objects.requireNonNull(resolvedEntities, "Кэш JPA-модулей не должен быть null");
        logger.debug("Поиск модуля в кэше: type={}, id={}, cacheSize={}",
                domain.getClass().getSimpleName(), domain.getId(), resolvedDomains.size());
        if (resolvedDomains.size() != resolvedEntities.size()) {
            throw new IllegalArgumentException("Кэши доменных и JPA-модулей должны иметь одинаковый размер");
        }

        for (int index = 0; index < resolvedDomains.size(); index++) {
            Module resolvedDomain = resolvedDomains.get(index);
            if (domain.getClass() == resolvedDomain.getClass() && domain.equals(resolvedDomain)) {
                logger.debug("Повторное использование модуля из кэша: type={}, cachedId={}",
                        domain.getClass().getSimpleName(), resolvedDomain.getId());
                return resolvedEntities.get(index);
            }
        }

        Module savedDomain;
        ModuleEntity resolved;
        if (domain instanceof LB lb) {
            LB candidate = lb.copy();
            candidate.setId(null);
            lbService.validateForSave(candidate);
            savedDomain = lbService.saveLBWithinLockedTransaction(candidate);
            resolved = lbRepository.getReferenceById(savedDomain.getId());
        } else if (domain instanceof LC lc) {
            LC candidate = lc.copy();
            candidate.setId(null);
            savedDomain = lcService.saveLCWithinLockedTransaction(candidate);
            resolved = lcRepository.getReferenceById(savedDomain.getId());
        } else if (domain instanceof LBC lbc) {
            LBC candidate = lbc.copy();
            candidate.setId(null);
            savedDomain = lbcService.saveLBCWithinLockedTransaction(candidate);
            resolved = lbcRepository.getReferenceById(savedDomain.getId());
        } else {
            throw new IllegalArgumentException(
                    "Неподдерживаемый тип доменного модуля: " + domain.getClass().getName());
        }

        resolvedDomains.add(savedDomain);
        resolvedEntities.add(resolved);
        return resolved;
    }

    /** Восстанавливает комплектацию ALS и проверяет геометрию агрегата и вложенных модулей. */
    public ALS validateForSave(ALS domain) {
        Objects.requireNonNull(domain, "ALS не должен быть null");
        logger.debug("Подготовка и проверка конфигурации АКХ перед сохранением: alsId={}", domain.getId());

        ALS existing = domain.getId() == null ? null : findById(domain.getId());
        ALS prepared = prepareConfiguration(existing, domain);

        validatePreparedForSave(prepared);
        return prepared;
    }

    /** Проверяет геометрию уже подготовленной конфигурации без повторного разрешения оборудования. */
    private void validatePreparedForSave(ALS prepared) {
        logger.debug("Проверка подготовленной ALS: id={}", prepared == null ? null : prepared.getId());
        var errors = sizeValidator.deepValidateALS(prepared).stream()
                .filter(result -> !result.isValid())
                .flatMap(result -> result.getErrors().stream())
                .toList();
        if (!errors.isEmpty()) {
            var result = new com.lb_calc_web.service.validation.ValidationResult("ALS", null);
            errors.forEach(result::addError);
            throw new ValidationSizeException(result);
        }
    }


}
