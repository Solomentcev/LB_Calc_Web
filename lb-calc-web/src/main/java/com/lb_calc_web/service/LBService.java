package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.repository.domain.LBStore;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.service.validation.size.SizeValidator;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LB. */
@Service
public class LBService {

    private static final Logger logger = LoggerFactory.getLogger(LBService.class);

    private final FindOrCreateLockService findOrCreateLockService;
    private final LBRepository lbRepository;
    private final LBStore lbStore;
    private final SizeValidator sizeValidator;
    private final SizeBounds sizeBounds;

    public LBService(
            LBRepository lbRepository,
            LBStore lbStore,
            FindOrCreateLockService findOrCreateLockService,
            SizeValidator sizeValidator,
            SizeBounds sizeBounds
    ) {
        this.lbRepository = Objects.requireNonNull(lbRepository);
        this.lbStore = Objects.requireNonNull(lbStore);
        this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
        this.sizeValidator = Objects.requireNonNull(sizeValidator);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
    }

    /** Создаёт новую доменную модель LB с параметрами по умолчанию без сохранения. */
    public LB createLB() {
        return createLB(
                sizeBounds.getHeightDefault(),
                sizeBounds.getDepthDefault(),
                sizeBounds.getUpperFrameDefault(),
                sizeBounds.getBottomFrameDefault(),
                sizeBounds.getLbDefaultBodyColor(),
                sizeBounds.getLbDefaultDoorColor()
        );
    }

    /** Создаёт новую доменную модель LB с заданными базовыми параметрами без сохранения. */
    public LB createLB(
            int height,
            int depth,
            int upperFrame,
            int bottomFrame,
            Colors colorBody,
            Colors colorDoor
    ) {
        TypeLb typeLb = TypeLb.TYPE1;
        return new LB(
                height,
                sizeBounds.getWidthDefault(),
                depth,
                upperFrame,
                bottomFrame,
                colorBody,
                colorDoor,
                typeLb,
                sizeBounds.getCountCellsDefault(),
                sizeBounds.getLbDefaultDoorDirection(),
                sizeBounds.getDoorThicknessDefault(),
                sizeBounds
        );
    }

    /** Возвращает страницу доменных моделей LB с фильтрацией в хранилище. */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<LB> findPage(
            ModuleCatalogFilter filter, org.springframework.data.domain.Pageable pageable
    ) {
        return lbStore.findPage(filter, pageable);
    }

    /** Возвращает все сохранённые модули хранения LB. */
    @Transactional(readOnly = true)
    public List<LB> findAll() {
        logger.debug("Получение списка LB");
        return lbStore.findAll();
    }

    /** Возвращает JPA-сущность модуля по идентификатору для связывания с ALS. */
    @Transactional(readOnly = true)
    public LBEntity findEntityById(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException("LB с id=" + id + " не найден");
        }
        return lbRepository.findById(id).orElseThrow(() ->
                new NoSuchElementException("LB с id=" + id + " не найден"));
    }

    /** Возвращает LB по идентификатору. */
    @Transactional(readOnly = true)
    public LB findById(Long id) {
        logger.debug("Поиск LB по id={}", id);
        return lbStore.findById(id).orElseThrow(() ->
                new NoSuchElementException("LB с id=" + id + " не найден"));
    }

    /** Валидирует доменную модель LB и сохраняет её через порт хранилища. */
    @Transactional
    public LB saveLB(LB domain) {
        Objects.requireNonNull(domain, "LB не должен быть null");
        ValidationResult validationResult = sizeValidator.validateLB(domain);
        validationResult.setObjectId(domain.getId());
        if (!validationResult.isValid()) {
            logger.warn("LB не прошёл валидацию: {}", validationResult.getErrors());
            throw new ValidationSizeException(validationResult);
        }
        logger.info("Сохранение LB: id={}, type={}", domain.getId(), domain.getTypeLb().getType());
        findOrCreateLockService.acquire();
        return lbStore.save(domain);
    }

    /** Удаляет LB, если он не используется ни в одной конфигурации ALS. */
    @Transactional
    public void deleteLB(Long id) {
        lbStore.delete(id);
        logger.info("LB удалён: id={}", id);
    }

}
