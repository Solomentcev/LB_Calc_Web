package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.mapper.entity.LCEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LCRepository;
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

/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LC. */
@Service
public class LCService {

    private static final Logger logger = LoggerFactory.getLogger(LCService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final LCRepository lcRepository;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;
    private final EquipmentService equipmentService;
    private final EquipmentRepository equipmentRepository;

    public LCService(
            LCRepository lcRepository,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds,
            EquipmentService equipmentService,
            EquipmentRepository equipmentRepository
    ) {
        this.lcRepository = Objects.requireNonNull(lcRepository);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
        this.equipmentService = Objects.requireNonNull(equipmentService);
        this.equipmentRepository = Objects.requireNonNull(equipmentRepository);
    }

    /** Создаёт несохранённый LC с параметрами по умолчанию. */
    public LC createLC() {
        logger.debug("Создание LC с параметрами по умолчанию");

        return createLC(
                sizeBounds.getHeightDefault(),
                sizeBounds.getDepthDefault(),
                sizeBounds.getUpperFrameDefault(),
                sizeBounds.getBottomFrameDefault(),
                sizeBounds.getLcDefaultBodyColor()
        );
    }

    /** Создаёт несохранённый LC с заданными базовыми параметрами. */
    public LC createLC(
            int height,
            int depth,
            int upperFrame,
            int bottomFrame,
            Colors colorBody
    ) {
        logger.debug("Создание LC: height={}, depth={}, upperFrame={}, bottomFrame={}", height, depth, upperFrame, bottomFrame);

        FunctionalConfiguration functional = sizeBounds.getLcDefaultFunctionalConfiguration();

        ControlConfiguration controlConfiguration = new ControlConfiguration(functional, Map.of());
        controlConfiguration.prepareFunctionalEquipment(null, equipmentService.findAll());

        return new LC(
                height,
                sizeBounds.getWidthDefault(),
                depth,
                upperFrame,
                bottomFrame,
                Objects.requireNonNull(colorBody, "Цвет корпуса не должен быть null"),
                sizeBounds.getLcDefaultDoorColor(),
                controlConfiguration,
                sizeBounds
        );
    }

    /**
     * Возвращает страницу LC с фильтрами по информационным столбцам.
     * Access проверяется через EXISTS, чтобы не размножать строки из-за ElementCollection.
     */
    @Transactional(readOnly = true)
    public Page<LC> findPage(
            LCCatalogFilter filter, Pageable pageable
    ) {
        Objects.requireNonNull(filter, "Фильтр не должен быть null");
        Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

        logger.debug("Поиск страницы LC: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        List<Specification<LCEntity>> specifications = Arrays.asList(
                CatalogSpecifications.id(filter.id()),
                CatalogSpecifications.containsIgnoreCase("name", filter.name()),
                CatalogSpecifications.range("height", filter.heightMin(), filter.heightMax()),
                CatalogSpecifications.range("width", filter.widthMin(), filter.widthMax()),
                CatalogSpecifications.range("depth", filter.depthMin(), filter.depthMax()),
                CatalogSpecifications.equal("displayPurpose", filter.displayPurpose()),
                CatalogSpecifications.accessPurpose(filter.accessPurpose()),
                CatalogSpecifications.equal("paymentPurpose", filter.paymentPurpose()),
                CatalogSpecifications.equal("printerPurpose", filter.printerPurpose()),
                CatalogSpecifications.equal("colorBody", filter.colorBody()),
                CatalogSpecifications.equal("colorDoor", filter.colorDoor())
        );
        Specification<LCEntity> specification = CatalogSpecifications.all(specifications);
        return lcRepository.findAll(specification, pageable)
                .map(entity -> LCEntityMapper.toDomain(entity, sizeBounds));
    }

    /** Возвращает все сохранённые управляющие модули LC. */
    @Transactional(readOnly = true)
    public List<LC> findAll() {
        logger.debug("Получение списка LC");
        return lcRepository.findAll().stream()
                .sorted(Comparator.comparing(LCEntity::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(entity -> LCEntityMapper.toDomain(entity, sizeBounds))
                .toList();
    }

    /** Находит доменную модель управляющего модуля LC по идентификатору. */
    @Transactional(readOnly = true)
    public LC findById(Long id) {
        logger.debug("Поиск LC: id={}", id);

        return LCEntityMapper.toDomain(lcRepository.findEntityById(id), sizeBounds);
    }

    /** Проверяет комплектацию и геометрию LC перед сохранением в каталоге или составе ALS. */
    public void validateForSave(LC domain) {
        logger.debug("Проверка LC перед сохранением: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "LC не должен быть null");
        LC existing = domain.getId() == null ? null : findById(domain.getId());
        validateForSave(domain, existing);
    }

    /** Проверяет конфигурацию, используя уже загруженную исходную модель. */
    private void validateForSave(LC domain, LC existing) {
        logger.debug("Проверка LC перед сохранением: id={}", domain == null ? null : domain.getId());

        Objects.requireNonNull(domain, "LC не должен быть null");
        ControlConfiguration configuration = domain.getControlConfiguration();
        ControlConfiguration fallback = existing == null
                ? null : existing.getControlConfiguration();
        boolean canReuseFallback = fallback != null
                && (configuration.equals(fallback)
                || (configuration.getEquipment().isEmpty()
                && configuration.getFunctionalConfiguration().equals(fallback.getFunctionalConfiguration())));
        if (canReuseFallback) {
            configuration = fallback.copy();
            domain.setControlConfiguration(configuration);
        } else {
            configuration.prepareFunctionalEquipment(fallback, equipmentService.findAll());
            domain.setControlConfiguration(configuration);
        }
        try {
            configuration.validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            ValidationResult result = new ValidationResult("LC", domain.getId());
            result.addError("domainModel", exception.getMessage(), null, null, null);
            throw new ValidationSizeException(result);
        }

        validatePreparedForSave(domain);
    }


    /** Проверяет геометрию и уже подготовленную комплектацию без повторной загрузки каталога. */
    private void validatePreparedForSave(LC domain) {
        logger.debug("Проверка подготовленного LC: id={}", domain == null ? null : domain.getId());
        try {
            domain.getControlConfiguration().validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            ValidationResult result = new ValidationResult("LC", domain.getId());
            result.addError("domainModel", exception.getMessage(), null, null, null);
            throw new ValidationSizeException(result);
        }

        ValidationResult validationResult = sizeValidator.validateLC(domain);
        validationResult.setObjectId(domain.getId());
        if (!validationResult.isValid()) {
            throw new ValidationSizeException(validationResult);
        }
    }

    /** Проверяет и сохраняет доменную конфигурацию LC. */
    @Transactional
    public LC saveLC(LC domain) {
        logger.debug("Сохранение LC с блокировкой: id={}", domain == null ? null : domain.getId());
        Objects.requireNonNull(domain, "LC не должен быть null");
        findOrCreateLockService.acquire();
        validateForSave(domain);
        return saveLCWithinLockedTransaction(domain);
    }

    /**
     * Сохраняет модуль в транзакции, в которой уже получена общая блокировка Find-or-Create.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    LC saveLCWithinLockedTransaction(LC domain) {
        Objects.requireNonNull(domain, "LC не должен быть null");
        Optional<LCEntity> existing = domain.getId() == null
                ? Optional.empty()
                : lcRepository.findById(domain.getId());
        if (domain.getId() != null && existing.isEmpty()) {
            throw new NoSuchElementException("LC с id=" + domain.getId() + " не найден");
        }
        validatePreparedForSave(domain);
        logger.info("Сохранение LC: id={}, name={}", domain.getId(), domain.getName());

        Optional<LCEntity> duplicate = lcRepository.findCandidates(
                        domain.getHeight(), domain.getWidth(), domain.getDepth(),
                        domain.getUpperFrame(), domain.getBottomFrame(),
                        domain.getColorBody(), domain.getColorDoor(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getDisplay(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.PIN),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.RFID),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.BAR_CODE),
                        domain.getControlConfiguration().getFunctionalConfiguration().getAccess().contains(com.lb_calc_web.domain.equipment.AccessPurpose.QR_CODE),
                        domain.getControlConfiguration().getFunctionalConfiguration().getPayment(),
                        domain.getControlConfiguration().getFunctionalConfiguration().getPrinter())
                .stream()
                .filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
                .filter(entity -> LCEntityMapper.toDomain(entity, sizeBounds).equals(domain))
                .findFirst();

        if (duplicate.isPresent()) {
            return LCEntityMapper.toDomain(duplicate.get(), sizeBounds);
        }

        Map<Long, EquipmentEntity> equipmentEntities = resolveEquipmentEntities(domain);
        LCEntity entity;
        if (existing.isPresent()) {
            entity = existing.get();
            LCEntityMapper.updateEntity(domain, entity, equipmentEntities);
        } else {
            entity = LCEntityMapper.toEntity(domain, equipmentEntities);
        }
        LCEntity saved = lcRepository.save(entity);
        domain.setId(saved.getId());
        logger.info("LC сохранён, id={}", saved.getId());
        return domain;
    
    }


    /** Разрешает выбранные модели оборудования одним запросом к каталогу. */
    private Map<Long, EquipmentEntity> resolveEquipmentEntities(LC domain) {
        logger.debug("Разрешение моделей оборудования LC: id={}", domain == null ? null : domain.getId());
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

    /** Удаляет LC, если он не используется ни в одной конфигурации ALS. */
    @Transactional
    public void deleteLC(Long id) {
        if (lcRepository.existsInALS(id)) {
            throw new IllegalStateException(
                    "Нельзя удалить LC с id=" + id + ": модуль используется в конфигурациях ALS");
        }
        LCEntity entity = lcRepository.findEntityById(id);
        lcRepository.delete(entity);
        logger.info("LC удалён: id={}", id);
    }

}
