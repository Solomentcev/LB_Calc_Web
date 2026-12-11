package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.mapper.entity.LBEntityMapper;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.ALSModuleRepository;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.validation.size.SizeValidator;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;



/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LB. */
@Service
public class LBService {

  private static final Logger logger = LoggerFactory.getLogger(LBService.class);

  private final FindOrCreateLockService findOrCreateLockService;
  private final LBRepository lbRepository;
  private final ALSModuleRepository alsModuleRepository;
  private final SizeValidator sizeValidator;
  private final SizeBounds sizeBounds;

  /** Создаёт сервис управления доменными конфигурациями LB.
   *
   * @param lbRepository репозиторий модулей LB
   * @param findOrCreateLockService сервис синхронизации операций создания
   * @param sizeValidator валидатор геометрии и комплектации
   * @param sizeBounds общие геометрические ограничения
   */
  public LBService(
      LBRepository lbRepository,
      ALSModuleRepository alsModuleRepository,
      FindOrCreateLockService findOrCreateLockService,
      SizeValidator sizeValidator,
      SizeBounds sizeBounds) {
    this.lbRepository = Objects.requireNonNull(lbRepository);
    this.alsModuleRepository = Objects.requireNonNull(alsModuleRepository);
    this.findOrCreateLockService = Objects.requireNonNull(findOrCreateLockService);
    this.sizeValidator = Objects.requireNonNull(sizeValidator);
    this.sizeBounds = Objects.requireNonNull(sizeBounds);
  }

  /** Создаёт новую доменную модель LB с параметрами по умолчанию без сохранения. */
  public LB createLB() {
    logger.debug("Создание LB с параметрами по умолчанию");

    return createLB(
        sizeBounds.getHeightDefault(),
        sizeBounds.getDepthDefault(),
        sizeBounds.getUpperFrameDefault(),
        sizeBounds.getBottomFrameDefault(),
        sizeBounds.getLbDefaultBodyColor(),
        sizeBounds.getLbDefaultDoorColor());
  }

  /** Создаёт новую доменную модель LB с заданными базовыми параметрами без сохранения. */
  public LB createLB(
      int height, int depth, int upperFrame, int bottomFrame, Colors colorBody, Colors colorDoor) {
    logger.debug(
        "Создание LB: height={}, depth={}, upperFrame={}, bottomFrame={}",
        height,
        depth,
        upperFrame,
        bottomFrame);

    TypeLb typeLb = sizeBounds.getLbDefaultType();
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
        sizeBounds);
  }

  /** Возвращает страницу LB с фильтрами по столбцам до пагинации. */
  @Transactional(readOnly = true)
  public Page<LB> findPage(ModuleCatalogFilter filter, Pageable pageable) {
    Objects.requireNonNull(filter, "Фильтр не должен быть null");
    Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

    logger.debug(
        "Поиск страницы LB: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

    List<Specification<LBEntity>> specifications =
        Arrays.asList(
            CatalogSpecifications.id(filter.id()),
            CatalogSpecifications.containsIgnoreCase("name", filter.name()),
            CatalogSpecifications.equal(
                "type",
                filter.type() == null || filter.type().isBlank()
                    ? null
                    : TypeLb.valueOf(filter.type())),
            CatalogSpecifications.range("height", filter.heightMin(), filter.heightMax()),
            CatalogSpecifications.range("width", filter.widthMin(), filter.widthMax()),
            CatalogSpecifications.range("depth", filter.depthMin(), filter.depthMax()),
            CatalogSpecifications.range(
                "upperFrame", filter.upperFrameMin(), filter.upperFrameMax()),
            CatalogSpecifications.range(
                "bottomFrame", filter.bottomFrameMin(), filter.bottomFrameMax()),
            CatalogSpecifications.range(
                "countCells", filter.countCellsMin(), filter.countCellsMax()),
            CatalogSpecifications.equal("directionDoorOpening", filter.directionDoorOpening()),
            CatalogSpecifications.equal("colorBody", filter.colorBody()),
            CatalogSpecifications.equal("colorDoor", filter.colorDoor()));
    Specification<LBEntity> specification = CatalogSpecifications.all(specifications);
    return lbRepository
        .findAll(specification, pageable)
        .map(entity -> LBEntityMapper.toDomain(entity, sizeBounds));
  }

  /** Возвращает все сохранённые модули хранения LB. */
  @Transactional(readOnly = true)
  public List<LB> findAll() {
    logger.debug("Получение списка LB");
    return lbRepository.findAll().stream()
        .sorted(
            Comparator.comparing(LBEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())))
        .map(entity -> LBEntityMapper.toDomain(entity, sizeBounds))
        .toList();
  }

  /** Возвращает LB по идентификатору. */
  @Transactional(readOnly = true)
  public LB findById(Long id) {
    logger.debug("Поиск LB по id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("LB с id=" + id + " не найден");
    }
    LBEntity entity =
        lbRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("LB с id=" + id + " не найден"));
    return LBEntityMapper.toDomain(entity, sizeBounds);
  }

  /**
   * Валидирует и сохраняет доменную модель LB. При наличии идентичной конфигурации возвращает уже
   * сохранённый объект.
   */
  @Transactional
  public LB saveLB(LB domain) {
    Objects.requireNonNull(domain, "LB не должен быть null");
    logger.debug("Сохранение LB с блокировкой: id={}", domain.getId());
    validateForSave(domain);
    findOrCreateLockService.acquire();
    return saveLBWithinLockedTransaction(domain);
  }

  /** Проверяет геометрию LB до получения блокировки Find-or-Create. */
  public void validateForSave(LB domain) {
    logger.debug("Проверка LB перед сохранением: id={}", domain.getId());
    Objects.requireNonNull(domain, "LB не должен быть null");
    ValidationResult validationResult = sizeValidator.validateLB(domain);
    validationResult.setObjectId(domain.getId());
    if (!validationResult.isValid()) {
      logger.warn("LB не прошёл валидацию: {}", validationResult.getErrors());
      throw new ValidationSizeException(validationResult);
    }
  }

  /** Сохраняет модуль в транзакции, в которой уже получена общая блокировка Find-or-Create. */
  @Transactional(propagation = Propagation.MANDATORY)
  LB saveLBWithinLockedTransaction(LB domain) {
    Objects.requireNonNull(domain, "LB не должен быть null");
    logger.info("Сохранение LB: id={}, type={}", domain.getId(), domain.getTypeLb().getType());

    Optional<LBEntity> existing =
        domain.getId() == null ? Optional.empty() : lbRepository.findById(domain.getId());
    if (domain.getId() != null && existing.isEmpty()) {
      throw new NoSuchElementException("LB с id=" + domain.getId() + " не найден");
    }

    TypeLb typeLb = domain.getTypeLb();
    Optional<LBEntity> duplicate =
        lbRepository
            .findCandidates(
                domain.getHeight(),
                domain.getWidth(),
                domain.getDepth(),
                domain.getUpperFrame(),
                domain.getBottomFrame(),
                typeLb,
                domain.getDoorThickness(),
                domain.getDirectionDoorOpening(),
                domain.getCountCells(),
                domain.getColorBody(),
                domain.getColorDoor())
            .stream()
            .filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
            .filter(entity -> LBEntityMapper.toDomain(entity, sizeBounds).equals(domain))
            .findFirst();

    if (duplicate.isPresent()) {
      domain.setId(duplicate.get().getId());
      logger.info("Аналогичный LB уже существует, id={}", domain.getId());
      return LBEntityMapper.toDomain(duplicate.get(), sizeBounds);
    }

    LBEntity entity;
    if (existing.isPresent()) {
      entity = existing.get();
      LBEntityMapper.updateEntity(domain, entity);
    } else {
      entity = LBEntityMapper.toEntity(domain);
    }
    LBEntity saved = lbRepository.save(entity);
    domain.setId(saved.getId());
    logger.info("LB сохранён, id={}", saved.getId());
    return LBEntityMapper.toDomain(saved, sizeBounds);
  }

  /** Удаляет LB, если он не используется ни в одной конфигурации ALS. */
  @Transactional
  public void deleteLB(Long id) {
    logger.debug("Удаление LB: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("LB с id=" + id + " не найден");
    }
    if (alsModuleRepository.existsByLbId(id)) {
      throw new IllegalStateException(
          "Нельзя удалить LB с id=" + id + ": модуль используется в конфигурациях ALS");
    }
    LBEntity entity =
        lbRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("LB с id=" + id + " не найден"));
    lbRepository.delete(entity);
    logger.info("LB удалён: id={}", id);
  }
}
