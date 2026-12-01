package com.lb_calc_web.service;

import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Управляет каталогом физических моделей оборудования. */
@Service
public class EquipmentService {

    private static final Logger logger = LoggerFactory.getLogger(EquipmentService.class);

    private final EquipmentRepository equipmentRepository;
    public EquipmentService(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = Objects.requireNonNull(equipmentRepository);
    }

    /**
     * Возвращает страницу оборудования с независимыми фильтрами по столбцам.
     * Все условия применяются в БД до сортировки и пагинации.
     *
     * @param filter параметры фильтрации
     * @param pageable сортировка и параметры страницы
     * @return отфильтрованная страница оборудования
     */
    @Transactional(readOnly = true)
    public Page<Equipment> findPage(EquipmentCatalogFilter filter, Pageable pageable) {
        logger.debug("Поиск страницы оборудования: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        Objects.requireNonNull(filter, "Фильтры каталога оборудования не должны быть null");
        Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

        List<org.springframework.data.jpa.domain.Specification<EquipmentEntity>> specifications = java.util.Arrays.asList(
                com.lb_calc_web.repository.specification.CatalogSpecifications.id(filter.id()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "name", filter.name()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "purpose", filter.purpose()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase(
                        "description", filter.description()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.equal(
                        "functionalType", filter.functionalType()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.equal(
                        "category", filter.category()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.range(
                        "width", filter.widthMin(), filter.widthMax()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.range(
                        "height", filter.heightMin(), filter.heightMax()),
                com.lb_calc_web.repository.specification.CatalogSpecifications.range(
                        "depth", filter.depthMin(), filter.depthMax())
        );
        var specification =
                com.lb_calc_web.repository.specification.CatalogSpecifications.all(specifications);
        return equipmentRepository.findAll(specification, pageable)
                .map(EquipmentEntityMapper::toDomain);
    }

    /** Возвращает все модели оборудования из каталога. */
    @Transactional(readOnly = true)
    public List<Equipment> findAll() {
        logger.debug("Получение списка моделей оборудования");

        return equipmentRepository.findAll().stream()
                .map(EquipmentEntityMapper::toDomain)
                .sorted(Comparator.comparing(Equipment::getFunctionalType)
                        .thenComparing(Equipment::getCategory)
                        .thenComparing(Equipment::getName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Equipment::getId))
                .toList();
    }

    /** Возвращает модели оборудования, отмеченные в каталоге как используемые по умолчанию. */
    @Transactional(readOnly = true)
    public Set<Equipment> findDefaultModels() {
        logger.debug("Получение моделей оборудования по умолчанию");

        return equipmentRepository.findAll().stream()
                .filter(EquipmentEntity::isDefaultModel)
                .map(EquipmentEntityMapper::toDomain)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Находит модель оборудования по идентификатору. */
    @Transactional(readOnly = true)
    public Equipment findById(Long id) {
        logger.debug("Поиск модели оборудования: id={}", id);

        return EquipmentEntityMapper.toDomain(equipmentRepository.findEntityById(id));
    }

    /** Сохраняет модель оборудования после проверки её параметров. */
    @Transactional
    public Equipment save(Equipment equipment) {
        Objects.requireNonNull(equipment, "Модель оборудования не должна быть null");

        EquipmentEntity entity;
        EquipmentFunctionalType previousType = null;
        String previousPurpose = null;
        boolean wasDefault = false;
        if (equipment.getId() == null) {
            entity = EquipmentEntity.create();
            entity.setDefaultModel(!equipmentRepository
                    .existsByFunctionalTypeAndPurposeAndDefaultModelTrue(
                            equipment.getFunctionalType(), equipment.getPurpose().toString()));
        } else {
            entity = equipmentRepository.findEntityById(equipment.getId());
            if (equipmentRepository.countModuleReferencesByEquipmentId(equipment.getId()) > 0
                    && hasChanged(equipment, entity)) {
                throw new IllegalStateException(
                        "Нельзя изменить модель оборудования, пока она установлена в LC/LBC. "
                                + "Создайте новую модель и замените оборудование в конфигурациях");
            }
            previousType = entity.getFunctionalType();
            previousPurpose = entity.getPurpose();
            wasDefault = entity.isDefaultModel();
            if (previousType != equipment.getFunctionalType()
                    || !previousPurpose.equals(equipment.getPurpose().toString())) {
                entity.setDefaultModel(false);
            }
        }

        EquipmentEntityMapper.updateEntity(equipment, entity);
        if (wasDefault && (previousType != entity.getFunctionalType()
                || !previousPurpose.equals(entity.getPurpose()))) {
            equipmentRepository.findFirstByFunctionalTypeAndPurposeOrderByIdAsc(
                    previousType, previousPurpose
            ).ifPresent(replacement -> {
                replacement.setDefaultModel(true);
                equipmentRepository.saveAndFlush(replacement);
            });
        }
        if (!entity.isDefaultModel()
                && !equipmentRepository.existsByFunctionalTypeAndPurposeAndDefaultModelTrue(
                        entity.getFunctionalType(), entity.getPurpose())) {
            entity.setDefaultModel(true);
        }
        EquipmentEntity saved = equipmentRepository.saveAndFlush(entity);
        logger.info("Модель оборудования сохранена: id={}, functionalType={}, purpose={}",
                saved.getId(), saved.getFunctionalType(), saved.getPurpose());
        return EquipmentEntityMapper.toDomain(saved);
    }

    /** Удаляет модель оборудования по идентификатору. */
    @Transactional
    public void delete(Long id) {
        EquipmentEntity entity = equipmentRepository.findEntityById(id);
        if (equipmentRepository.countModuleReferencesByEquipmentId(id) > 0) {
            throw new IllegalStateException(
                    "Нельзя удалить модель оборудования: она установлена в одном или нескольких модулях");
        }
        boolean wasDefault = entity.isDefaultModel();
        var functionalType = entity.getFunctionalType();
        String purpose = entity.getPurpose();
        equipmentRepository.delete(entity);
        equipmentRepository.flush();

        if (wasDefault) {
            equipmentRepository.findFirstByFunctionalTypeAndPurposeOrderByIdAsc(
                    functionalType, purpose
            ).ifPresent(replacement -> {
                replacement.setDefaultModel(true);
                equipmentRepository.saveAndFlush(replacement);
            });
        }
        logger.info("Модель оборудования удалена: id={}, functionalType={}, purpose={}",
                id, functionalType, purpose);
    }

    /** Проверяет, изменились ли характеристики модели, используемой в модулях. */
    private boolean hasChanged(Equipment equipment, EquipmentEntity entity) {
        return equipment.getFunctionalType() != entity.getFunctionalType()
                || !equipment.getPurpose().toString().equals(entity.getPurpose())
                || equipment.getCategory() != entity.getCategory()
                || !equipment.getName().equals(entity.getName())
                || !equipment.getDescription().equals(entity.getDescription())
                || equipment.getWidth() != entity.getWidth()
                || equipment.getHeight() != entity.getHeight()
                || equipment.getDepth() != entity.getDepth();
    }

}
