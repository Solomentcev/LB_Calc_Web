package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;

import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.repository.domain.LBCStore;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.validation.size.SizeValidator;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LBC. */
@Service
public class LBCService {

    private static final Logger logger = LoggerFactory.getLogger(LBCService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final LBCRepository lbcRepository;
    private final LBCStore lbcStore;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;
    private final EquipmentService equipmentService;

    public LBCService(
            LBCRepository lbcRepository,
            LBCStore lbcStore,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds,
            EquipmentService equipmentService
    ) {
        this.lbcRepository = Objects.requireNonNull(lbcRepository);
        this.lbcStore = Objects.requireNonNull(lbcStore);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
        this.equipmentService = Objects.requireNonNull(equipmentService);
    }

    /** Создаёт несохранённый LBC с параметрами по умолчанию. */
    public LBC createLBC() {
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
        TypeLb typeLb = TypeLb.TYPE1;
        FunctionalConfiguration functional = sizeBounds.getLbcDefaultFunctionalConfiguration();

        ControlConfiguration controlConfiguration = new ControlConfiguration(functional, Map.of());
        controlConfiguration.prepareFunctionalEquipment(
                null, false, equipmentService.findAll(), equipmentService.findDefaultModels());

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

    /** Возвращает страницу доменных моделей LBC с фильтрацией в хранилище. */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<LBC> findPage(
            ModuleCatalogFilter filter, org.springframework.data.domain.Pageable pageable
    ) {
        return lbcStore.findPage(filter, pageable);
    }

    /** Возвращает все сохранённые комбинированные модули LBC. */
    @Transactional(readOnly = true)
    public List<LBC> findAll() {
        logger.debug("Получение списка LBC");
        return lbcStore.findAll();
    }

    /** Возвращает JPA-сущность модуля по идентификатору для связывания с ALS. */
    @Transactional(readOnly = true)
    public LBCEntity findEntityById(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException("LBC с id=" + id + " не найден");
        }
        return lbcRepository.findById(id).orElseThrow(() ->
                new NoSuchElementException("LBC с id=" + id + " не найден"));
    }

    /** Находит комбинированный модуль LBC по идентификатору. */
    @Transactional(readOnly = true)
    public LBC findById(Long id) {
        return lbcStore.findById(id).orElseThrow(() ->
                new NoSuchElementException("LBC с id=" + id + " не найден"));
    }

    /** Проверяет комплектацию и геометрию LBC перед сохранением в каталоге или составе ALS. */
    public void validateForSave(LBC domain) {
        Objects.requireNonNull(domain, "LBC не должен быть null");
        try {
            domain.getControlConfiguration().validateEquipmentRequirements();
        } catch (IllegalStateException exception) {
            throw createMappingValidationException("LBC", domain.getId(), exception);
        }

        ValidationResult validationResult = sizeValidator.validateLBC(domain);
        validationResult.setObjectId(domain.getId());
        if (!validationResult.isValid()) {
            throw new ValidationSizeException(validationResult);
        }
    }

    /** Проверяет и сохраняет доменную конфигурацию LBC через порт хранилища. */
    @Transactional
    public LBC saveLBC(LBC domain) {
        validateForSave(domain);
        logger.info("Сохранение LBC: id={}, type={}", domain.getId(), domain.getTypeLb().getType());
        findOrCreateLockService.acquire();
        return lbcStore.save(domain);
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
    /** Удаляет LBC, если он не используется ни в одной конфигурации ALS. */
    @Transactional
    public void deleteLBC(Long id) {
        lbcStore.delete(id);
        logger.info("LBC удалён: id={}", id);
    }

}
