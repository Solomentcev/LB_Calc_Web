package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.mapper.entity.LBCEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LBCRepository;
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

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LBC. */
@Service
public class LBCService {

    private static final Logger logger = LoggerFactory.getLogger(LBCService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final LBCRepository lbcRepository;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;
    private final EquipmentService equipmentService;
    private final EquipmentRepository equipmentRepository;

    public LBCService(
            LBCRepository lbcRepository,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds,
            EquipmentService equipmentService,
            EquipmentRepository equipmentRepository
    ) {
        this.lbcRepository = Objects.requireNonNull(lbcRepository);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
        this.equipmentService = Objects.requireNonNull(equipmentService);
        this.equipmentRepository = Objects.requireNonNull(equipmentRepository);
    }

    /** Создаёт несохранённый LBC с параметрами по умолчанию. */
    public LBC createLBC() {
        logger.debug("Создание LBC с параметрами по умолчанию");

        return createLBC(
                sizeBounds.getHeightDefault(),
                sizeBounds.getDepthDefault(),
                sizeBounds.getUpperFrameDefault(),
                sizeBounds.getBottomFrameDefault(),
                sizeBounds.getLbcDefaultBodyColor(),
                sizeBounds.getLbcDefaultDoorColor()
        );
    }

    /** Создаёт несохранённый LBC с заданными базовыми параметрами. */
    public LBC createLBC(
            int height,
            int depth,
            int upperFrame,
            int bottomFrame,
            Colors colorBody,
            Colors colorDoor
    ) {
        logger.debug("Создание LBC: height={}, depth={}, upperFrame={}, bottomFrame={}", height, depth, upperFrame, bottomFrame);

        return createLBC(
                height, depth, upperFrame, bottomFrame, colorBody, colorDoor, equipmentService.findAll());
    }

    /** Создаёт LBC, используя уже загруженный каталог оборудования. */
    public LBC createLBC(java.util.Collection<com.lb_calc_web.domain.equipment.Equipment> catalog) {
        logger.debug("Создание LBC по загруженному каталогу оборудования: count={}", catalog == null ? null : catalog.size());
        Objects.requireNonNull(catalog, "Каталог оборудования не должен быть null");
        return createLBC(
                sizeBounds.getHeightDefault(),
                sizeBounds.getDepthDefault(),
                sizeBounds.getUpperFrameDefault(),
                sizeBounds.getBottomFrameDefault(),
                sizeBounds.getLbcDefaultBodyColor(),
                sizeBounds.getLbcDefaultDoorColor(),
                catalog
        );
    }

    private LBC createLBC(
            int height, int depth, int upperFrame, int bottomFrame, Colors colorBody, Colors colorDoor,
            java.util.Collection<com.lb_calc_web.domain.equipment.Equipment> catalog
    ) {
        logger.debug("Формирование LBC с подготовленным каталогом: height={}, depth={}", height, depth);
        TypeLb typeLb = TypeLb.TYPE1;
        FunctionalConfiguration functional = sizeBounds.getLbcDefaultFunctionalConfiguration();
        ControlConfiguration controlConfiguration = new ControlConfiguration(functional, Map.of());
        controlConfiguration.prepareFunctionalEquipment(null, catalog);

        return new LBC(
                height,
                sizeBounds.getWidthDefault(),
                depth,
                upperFrame,
                bottomFrame,
                Objects.requireNonNull(colorBody, "Цвет корпуса не должен быть null"),
                Objects.requireNonNull(colorDoor, "Цвет дверей не должен быть null"),
                typeLb,
                sizeBounds.getCountCellsDefault(),
                sizeBounds.getLbcDefaultDoorDirection(),
                sizeBounds.getDoorThicknessDefault(),
                controlConfiguration,
                sizeBounds
        );
    }

    /** Возвращает страницу LBC с фильтрами по столбцам до пагинации. */
    @Transactional(readOnly = true)
    public Page<LBC> findPage(
            ModuleCatalogFilter filter, Pageable pageable
    ) {
        Objects.requireNonNull(filter, "Фильтр не должен быть null");
        Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

        logger.debug("Поиск страницы LBC: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        List<Specification<LBCEntity>> specifications = Arrays.asList(
                CatalogSpecifications.id(filter.id()),
                CatalogSpecifications.containsIgnoreCase("name", filter.name()),
                CatalogSpecifications.equal("type", filter.type() == null || filter.type().isBlank()
                        ? null : TypeLb.valueOf(filter.type())),
                CatalogSpecifications.range("height", filter.heightMin(), filter.heightMax()),
                CatalogSpecifications.range("width", filter.widthMin(), filter.widthMax()),
                CatalogSpecifications.range("depth", filter.depthMin(), filter.depthMax()),
                CatalogSpecifications.range("countCells", filter.countCellsMin(), filter.countCellsMax()),
                CatalogSpecifications.equal("displayPurpose", filter.displayPurpose()),
                CatalogSpecifications.accessPurpose(filter.accessPurpose()),
                CatalogSpecifications.equal("paymentPurpose", filter.paymentPurpose()),
                CatalogSpecifications.equal("printerPurpose", filter.printerPurpose()),
                CatalogSpecifications.equal("colorBody", filter.colorBody()),
                CatalogSpecifications.equal("colorDoor", filter.colorDoor())
        );
        Specification<LBCEntity> specification = CatalogSpecifications.all(specifications);
        return lbcRepository.findAll(specification, pageable)
                .map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds));
    }

    /** Возвращает все сохранённые комбинированные модули LBC. */
    @Transactional(readOnly = true)
    public List<LBC> findAll() {
        logger.debug("Получение списка LBC");
        return lbcRepository.findAll().stream()
                .sorted(Comparator.comparing(LBCEntity::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds))
                .toList();
    }

    /** Находит комбинированный модуль LBC по идентификатору. */
    @Transactional(readOnly = true)
    public LBC findById(Long id) {
        logger.debug("Поиск LBC: id={}", id);

        if (id == null || id <= 0) {
            throw new NoSuchElementException("LBC с id=" + id + " не найден");
        }
        LBCEntity entity = lbcRepository.findEntityById(id);
        return LBCEntityMapper.toDomain(entity, sizeBounds);
    }

    /** Проверяет комплектацию и геометрию LBC перед сохранением в каталоге или составе ALS. */
    @Transactional(readOnly = true)
    public void validateForSave(LBC domain) {
        logger.debug("Проверка LBC перед сохранением: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "LBC не должен быть null");
        prepareForSave(domain);
        validatePreparedForSave(domain);
    }

    /** Подготавливает комплектацию модуля с учётом ранее сохранённой конфигурации. */
    private void prepareForSave(LBC domain) {
        logger.debug("Подготовка LBC перед сохранением: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "LBC не должен быть null");
        LBC existing = domain.getId() == null ? null : findById(domain.getId());
        ControlConfiguration configuration = domain.getControlConfiguration();
        ControlConfiguration fallback = existing == null
                ? null : existing.getControlConfiguration();
        if (configuration.canReuseEquipmentFrom(fallback)) {
            domain.setControlConfiguration(fallback.copy());
        } else {
            configuration.prepareFunctionalEquipment(fallback, equipmentService.findAll());
            domain.setControlConfiguration(configuration);
        }
    }


    /** Проверяет геометрию и уже подготовленную комплектацию без повторной загрузки каталога. */
    private void validatePreparedForSave(LBC domain) {
        logger.debug("Проверка подготовленного LBC: id={}", domain == null ? null : domain.getId());
        try {
            domain.getControlConfiguration().validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            ValidationResult result = new ValidationResult("LBC", domain.getId());
            result.addError("domainModel", exception.getMessage(), null, null, null);
            throw new ValidationSizeException(result);
        }

        ValidationResult validationResult = sizeValidator.validateLBC(domain);
        validationResult.setObjectId(domain.getId());
        if (!validationResult.isValid()) {
            throw new ValidationSizeException(validationResult);
        }
    }

    /** Проверяет и сохраняет доменную конфигурацию LBC. */
    @Transactional
    public LBC saveLBC(LBC domain) {
        logger.debug("Сохранение LBC с блокировкой: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "LBC не должен быть null");
        findOrCreateLockService.acquire();
        prepareForSave(domain);
        return saveLBCWithinLockedTransaction(domain);
    }

    /**
     * Сохраняет уже подготовленный модуль в транзакции с общей блокировкой Find-or-Create.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    LBC saveLBCWithinLockedTransaction(LBC domain) {
        Objects.requireNonNull(domain, "LBC не должен быть null");
        Optional<LBCEntity> existing = domain.getId() == null
                ? Optional.empty()
                : lbcRepository.findById(domain.getId());
        if (domain.getId() != null && existing.isEmpty()) {
            throw new NoSuchElementException("LBC с id=" + domain.getId() + " не найден");
        }
        validatePreparedForSave(domain);
        logger.info("Сохранение LBC: id={}, type={}", domain.getId(), domain.getTypeLb().getType());

        TypeLb typeLb = domain.getTypeLb();
        Optional<LBCEntity> duplicate = lbcRepository.findCandidates(
                        domain.getHeight(), domain.getWidth(), domain.getDepth(),
                        domain.getUpperFrame(), domain.getBottomFrame(),
                        domain.getColorBody(), domain.getColorDoor(),
                        typeLb, domain.getDoorThickness(),
                        domain.getDirectionDoorOpening(), domain.getCountCells(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getDisplay(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.PIN),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.RFID),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.BAR_CODE),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.QR_CODE),
                        domain.getControlConfiguration().getFunctionalConfiguration().getPayment(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getPrinter())
                .stream()
                .filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
                .filter(entity -> LBCEntityMapper.toDomain(entity, sizeBounds).equals(domain))
                .findFirst();

        if (duplicate.isPresent()) {
            return LBCEntityMapper.toDomain(duplicate.get(), sizeBounds);
        }

        Map<Long, EquipmentEntity> equipmentEntities = resolveEquipmentEntities(domain);
        LBCEntity entity;
        if (existing.isPresent()) {
            entity = existing.get();
            LBCEntityMapper.updateEntity(domain, entity, equipmentEntities);
        } else {
            entity = LBCEntityMapper.toEntity(domain, equipmentEntities);
        }
        LBCEntity saved = lbcRepository.save(entity);
        domain.setId(saved.getId());
        logger.info("LBC сохранён, id={}", saved.getId());
        return domain;
    
    }


    /** Возвращает ссылки на выбранные модели оборудования без повторной загрузки каталога. */
    private Map<Long, EquipmentEntity> resolveEquipmentEntities(LBC domain) {
        logger.debug("Разрешение моделей оборудования LBC: id={}", domain == null ? null : domain.getId());
        java.util.Set<Long> equipmentIds = domain.getControlConfiguration().getEquipment().keySet().stream()
                .map(com.lb_calc_web.domain.equipment.Equipment::getId)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        if (equipmentIds.contains(null)) {
            throw new IllegalStateException("У выбранной модели оборудования отсутствует идентификатор");
        }

        Map<Long, EquipmentEntity> resolved = new java.util.LinkedHashMap<>();
        equipmentIds.forEach(id -> resolved.put(id, equipmentRepository.getReferenceById(id)));
        return resolved;
    }

    /** Удаляет LBC, если он не используется ни в одной конфигурации ALS. */
    @Transactional
    public void deleteLBC(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException("LBC с id=" + id + " не найден");
        }
        if (lbcRepository.existsInALS(id)) {
            throw new IllegalStateException(
                    "Нельзя удалить LBC с id=" + id + ": модуль используется в конфигурациях ALS");
        }
        LBCEntity entity = lbcRepository.findEntityById(id);
        lbcRepository.delete(entity);
        logger.info("LBC удалён: id={}", id);
    }

}
