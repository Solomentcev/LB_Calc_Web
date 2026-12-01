package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;

import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.repository.domain.LCStore;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.validation.size.SizeValidator;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LC. */
@Service
public class LCService {

    private static final Logger logger = LoggerFactory.getLogger(LCService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final LCStore lcStore;
    private final LCRepository lcRepository;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;
    private final EquipmentService equipmentService;

    public LCService(
            LCStore lcStore,
            LCRepository lcRepository,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds,
            EquipmentService equipmentService
    ) {
        this.lcStore = Objects.requireNonNull(lcStore);
        this.lcRepository = Objects.requireNonNull(lcRepository);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
        this.equipmentService = Objects.requireNonNull(equipmentService);
    }

    /** Создаёт несохранённый LC с параметрами по умолчанию. */
    public LC createLC() {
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
        FunctionalConfiguration functional = sizeBounds.getLcDefaultFunctionalConfiguration();

        ControlConfiguration controlConfiguration = new ControlConfiguration(functional, Map.of());
        controlConfiguration.prepareFunctionalEquipment(
                null, false, equipmentService.findAll(), equipmentService.findDefaultModels());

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

    /** Возвращает страницу доменных конфигураций LC с серверной фильтрацией. */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<LC> findPage(
            LCCatalogFilter filter, org.springframework.data.domain.Pageable pageable
    ) {
        return lcStore.findPage(filter, pageable);
    }

    /** Возвращает все сохранённые управляющие модули LC. */
    @Transactional(readOnly = true)
    public List<LC> findAll() {
        logger.debug("Получение списка LC");
        return lcStore.findAll();
    }

    /** Временная операция связывания LC с ALS; будет перенесена в persistence-адаптер ALS. */
    @Transactional(readOnly = true)
    public LCEntity findEntityById(Long id) {
        return lcRepository.findEntityById(id);
    }

    /** Находит доменную модель управляющего модуля LC по идентификатору. */
    @Transactional(readOnly = true)
    public LC findById(Long id) {
        return lcStore.findById(id).orElseThrow(() ->
                new java.util.NoSuchElementException("LC с id=" + id + " не найден"));
    }

    /** Проверяет комплектацию и геометрию LC перед сохранением в каталоге или составе ALS. */
    public void validateForSave(LC domain) {
        Objects.requireNonNull(domain, "LC не должен быть null");
        try {
            domain.getControlConfiguration().validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            throw createMappingValidationException("LC", domain.getId(), exception);
        }

        ValidationResult validationResult = sizeValidator.validateLC(domain);
        validationResult.setObjectId(domain.getId());
        if (!validationResult.isValid()) {
            throw new ValidationSizeException(validationResult);
        }
    }

    /** Проверяет и сохраняет доменную конфигурацию LC через порт хранилища. */
    @Transactional
    public LC saveLC(LC domain) {
        validateForSave(domain);
        logger.info("Сохранение LC: id={}, name={}", domain.getId(), domain.getName());
        findOrCreateLockService.acquire();
        LC saved = lcStore.save(domain);
        logger.info("LC сохранён, id={}", saved.getId());
        return saved;
    }

    private ValidationSizeException createMappingValidationException(
            String objectType,
            Long objectId,
            RuntimeException exception
    ) {
        ValidationResult result = new ValidationResult(objectType, objectId);
        result.addError("domainModel", exception.getMessage(), null, null, null);
        return new ValidationSizeException(result);
    }
    /** Удаляет LC, если он не используется ни в одной конфигурации ALS. */
    @Transactional
    public void deleteLC(Long id) {
        lcStore.delete(id);
        logger.info("LC удалён: id={}", id);
    }

}
