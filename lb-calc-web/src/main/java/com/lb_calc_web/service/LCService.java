package com.lb_calc_web.service;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.mapper.entity.LCEntityMapper;
import com.lb_calc_web.repository.ALSModuleRepository;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.validation.size.SizeValidator;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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



/** Сервис создания, восстановления, поиска, проверки и сохранения доменных конфигураций LC. */
@Service
public class LCService {

  private static final Logger logger = LoggerFactory.getLogger(LCService.class);

  private final FindOrCreateLockService findOrCreateLockService;
  private final LCRepository lcRepository;
  private final ALSModuleRepository alsModuleRepository;
  private final SizeValidator sizeValidator;
  private final SizeBounds sizeBounds;
  private final EquipmentService equipmentService;
  private final EquipmentRepository equipmentRepository;

  /** Создаёт сервис управления доменными конфигурациями LC.
   *
   * @param lcRepository репозиторий модулей LC
   * @param findOrCreateLockService сервис синхронизации операций создания
   * @param sizeValidator валидатор геометрии и комплектации
   * @param sizeBounds общие геометрические ограничения
   * @param equipmentService сервис каталога оборудования
   * @param equipmentRepository репозиторий оборудования
   */
  public LCService(
      LCRepository lcRepository,
      ALSModuleRepository alsModuleRepository,
      FindOrCreateLockService findOrCreateLockService,
      SizeValidator sizeValidator,
      SizeBounds sizeBounds,
      EquipmentService equipmentService,
      EquipmentRepository equipmentRepository) {
    this.lcRepository = Objects.requireNonNull(lcRepository);
    this.alsModuleRepository = Objects.requireNonNull(alsModuleRepository);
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
        sizeBounds.getLcDefaultBodyColor());
  }

  /** Создаёт несохранённый LC с заданными базовыми параметрами. */
  public LC createLC(int height, int depth, int upperFrame, int bottomFrame, Colors colorBody) {
    logger.debug(
        "Создание LC: height={}, depth={}, upperFrame={}, bottomFrame={}",
        height,
        depth,
        upperFrame,
        bottomFrame);

    return createLC(height, depth, upperFrame, bottomFrame, colorBody, equipmentService.findAll());
  }

  /** Создаёт LC, используя уже загруженный каталог оборудования. */
  public LC createLC(Collection<Equipment> catalog) {
    logger.debug(
        "Создание LC по загруженному каталогу оборудования: count={}",
        catalog == null ? null : catalog.size());
    Objects.requireNonNull(catalog, "Каталог оборудования не должен быть null");
    return createLC(
        sizeBounds.getHeightDefault(),
        sizeBounds.getDepthDefault(),
        sizeBounds.getUpperFrameDefault(),
        sizeBounds.getBottomFrameDefault(),
        sizeBounds.getLcDefaultBodyColor(),
        catalog);
  }

  private LC createLC(
      int height,
      int depth,
      int upperFrame,
      int bottomFrame,
      Colors colorBody,
      Collection<Equipment> catalog) {
    logger.debug("Формирование LC с подготовленным каталогом: height={}, depth={}", height, depth);
    FunctionalConfiguration functional = sizeBounds.getLcDefaultFunctionalConfiguration();
    ControlConfiguration controlConfiguration = new ControlConfiguration(functional, Map.of());
    controlConfiguration.prepareFunctionalEquipment(null, catalog);

    return new LC(
        height,
        sizeBounds.getWidthDefault(),
        depth,
        upperFrame,
        bottomFrame,
        Objects.requireNonNull(colorBody, "Цвет корпуса не должен быть null"),
        sizeBounds.getLcDefaultDoorColor(),
        controlConfiguration,
        sizeBounds);
  }

  /**
   * Возвращает страницу LC с фильтрами по информационным столбцам. Access проверяется через EXISTS,
   * чтобы не размножать строки из-за ElementCollection.
   */
  @Transactional(readOnly = true)
  public Page<LC> findPage(LCCatalogFilter filter, Pageable pageable) {
    Objects.requireNonNull(filter, "Фильтр не должен быть null");
    Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

    logger.debug(
        "Поиск страницы LC: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

    List<Specification<LCEntity>> specifications =
        Arrays.asList(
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
            CatalogSpecifications.equal("colorDoor", filter.colorDoor()));
    Specification<LCEntity> specification = CatalogSpecifications.all(specifications);
    return lcRepository
        .findAll(specification, pageable)
        .map(entity -> LCEntityMapper.toDomain(entity, sizeBounds));
  }

  /** Возвращает все сохранённые управляющие модули LC. */
  @Transactional(readOnly = true)
  public List<LC> findAll() {
    logger.debug("Получение списка LC");
    return lcRepository.findAll().stream()
        .sorted(
            Comparator.comparing(LCEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())))
        .map(entity -> LCEntityMapper.toDomain(entity, sizeBounds))
        .toList();
  }

  /** Находит доменную модель управляющего модуля LC по идентификатору. */
  @Transactional(readOnly = true)
  public LC findById(Long id) {
    logger.debug("Поиск LC: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("LC с id=" + id + " не найден");
    }
    return LCEntityMapper.toDomain(
        lcRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("LC с id=" + id + " не найден")),
        sizeBounds);
  }

  /** Проверяет комплектацию и геометрию LC перед сохранением в каталоге или составе ALS. */
  @Transactional(readOnly = true)
  public void validateForSave(LC domain) {
    logger.debug("Проверка LC перед сохранением: id={}", domain.getId());
    Objects.requireNonNull(domain, "LC не должен быть null");
    prepareForSave(domain);
    validatePreparedForSave(domain);
  }

  /** Подготавливает комплектацию модуля с учётом ранее сохранённой конфигурации. */
  private Optional<LCEntity> prepareForSave(LC domain) {
    logger.debug("Подготовка LC перед сохранением: id={}", domain.getId());
    Objects.requireNonNull(domain, "LC не должен быть null");
    Optional<LCEntity> existingEntity = Optional.empty();
    LC existingDomain = null;
    if (domain.getId() != null) {
      if (domain.getId() <= 0) {
        throw new NoSuchElementException("LC с id=" + domain.getId() + " не найден");
      }
      existingEntity =
          lcRepository
              .findById(domain.getId());
      LCEntity entity =
          existingEntity.orElseThrow(
              () -> new NoSuchElementException("LC с id=" + domain.getId() + " не найден"));
      existingDomain = LCEntityMapper.toDomain(entity, sizeBounds);
    }
    ControlConfiguration configuration = domain.getControlConfiguration();
    ControlConfiguration fallback =
        existingDomain == null ? null : existingDomain.getControlConfiguration();
    if (configuration.canReuseEquipmentFrom(fallback)) {
      domain.setControlConfiguration(fallback.copy());
    } else {
      configuration.prepareFunctionalEquipment(fallback, equipmentService.findAll());
      domain.setControlConfiguration(configuration);
    }
    return existingEntity;
  }

  /** Проверяет геометрию и уже подготовленную комплектацию без повторной загрузки каталога. */
  private void validatePreparedForSave(LC domain) {
    Objects.requireNonNull(domain, "LC не должен быть null");
    logger.debug("Проверка подготовленного LC: id={}", domain.getId());
    try {
      domain.getControlConfiguration().validateEquipmentRequirements();
    } catch (IllegalStateException exception) {
      ValidationResult result = new ValidationResult("LC", domain.getId());
      result.addError("domainModel", exception.getMessage(), null, null, null);
      throw new ValidationSizeException(result, exception);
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
    logger.debug("Сохранение LC с блокировкой: id={}", domain.getId());
    Objects.requireNonNull(domain, "LC не должен быть null");
    findOrCreateLockService.acquire();
    Optional<LCEntity> existing = prepareForSave(domain);
    return saveLCWithinLockedTransaction(domain, existing.orElse(null));
  }

  /** Сохраняет уже подготовленный модуль в транзакции с общей блокировкой Find-or-Create. */
  @Transactional(propagation = Propagation.MANDATORY)
  LC saveLCWithinLockedTransaction(LC domain, LCEntity existing) {
    Objects.requireNonNull(domain, "LC не должен быть null");
    if (domain.getId() != null && existing == null) {
      throw new NoSuchElementException("LC с id=" + domain.getId() + " не найден");
    }
    validatePreparedForSave(domain);
    logger.info("Сохранение LC: id={}, name={}", domain.getId(), domain.getName());

    Optional<LCEntity> duplicate =
        lcRepository
            .findCandidates(
                domain.getHeight(),
                domain.getWidth(),
                domain.getDepth(),
                domain.getUpperFrame(),
                domain.getBottomFrame(),
                domain.getColorBody(),
                domain.getColorDoor(),
                domain.getControlConfiguration().getFunctionalConfiguration().getDisplay(),
                domain
                    .getControlConfiguration()
                    .getFunctionalConfiguration()
                    .getAccess()
                    .contains(AccessPurpose.PIN),
                domain
                    .getControlConfiguration()
                    .getFunctionalConfiguration()
                    .getAccess()
                    .contains(AccessPurpose.RFID),
                domain
                    .getControlConfiguration()
                    .getFunctionalConfiguration()
                    .getAccess()
                    .contains(AccessPurpose.BAR_CODE),
                domain
                    .getControlConfiguration()
                    .getFunctionalConfiguration()
                    .getAccess()
                    .contains(AccessPurpose.QR_CODE),
                domain.getControlConfiguration().getFunctionalConfiguration().getPayment(),
                domain.getControlConfiguration().getFunctionalConfiguration().getPrinter())
            .stream()
            .filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
            .filter(entity -> LCEntityMapper.toDomain(entity, sizeBounds).equals(domain))
            .findFirst();

    if (duplicate.isPresent()) {
      return LCEntityMapper.toDomain(duplicate.get(), sizeBounds);
    }

    Map<Long, EquipmentEntity> equipmentEntities =
        EquipmentEntityMapper.toEntityReferences(
            domain.getControlConfiguration().getEquipment().keySet(),
            equipmentRepository::getReferenceById);
    LCEntity entity;
    if (existing != null) {
      entity = existing;
      LCEntityMapper.updateEntity(domain, entity, equipmentEntities);
    } else {
      entity = LCEntityMapper.toEntity(domain, equipmentEntities);
    }
    LCEntity saved = lcRepository.save(entity);
    domain.setId(saved.getId());
    logger.info("LC сохранён, id={}", saved.getId());
    return domain;
  }

  /** Удаляет LC, если он не используется ни в одной конфигурации ALS. */
  @Transactional
  public void deleteLC(Long id) {
    logger.debug("Удаление LC: id={}", id);
    if (id == null || id <= 0) {
      throw new NoSuchElementException("LC с id=" + id + " не найден");
    }
    if (alsModuleRepository.existsByLcId(id)) {
      throw new IllegalStateException(
          "Нельзя удалить LC с id=" + id + ": модуль используется в конфигурациях ALS");
    }
    LCEntity entity =
        lcRepository
            .findById(id)
            .orElseThrow(
                () -> new NoSuchElementException("LC с id=" + id + " не найден"));
    lcRepository.delete(entity);
    logger.info("LC удалён: id={}", id);
  }
}
