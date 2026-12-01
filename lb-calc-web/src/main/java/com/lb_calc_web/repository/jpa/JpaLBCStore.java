package com.lb_calc_web.repository.jpa;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.mapper.entity.LBCEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.repository.domain.LBCStore;
import com.lb_calc_web.service.ModuleCatalogFilter;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/** JPA-реализация порта хранения доменных конфигураций LBC. */
@Repository
@Transactional(readOnly = true)
public class JpaLBCStore implements LBCStore {
    private final LBCRepository repository;
    private final EquipmentRepository equipmentRepository;
    private final SizeBounds sizeBounds;

    public JpaLBCStore(LBCRepository repository, EquipmentRepository equipmentRepository, SizeBounds sizeBounds) {
        this.repository = Objects.requireNonNull(repository);
        this.equipmentRepository = Objects.requireNonNull(equipmentRepository);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
    }

    @Override
    public Page<LBC> findPage(ModuleCatalogFilter filter, Pageable pageable) {
        List<Specification<LBCEntity>> specifications = new ArrayList<>();
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.id(filter.id()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase("name", filter.name()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal(
                "type", filter.type() == null || filter.type().isBlank()
                        ? null : com.lb_calc_web.domain.attributes.TypeLb.valueOf(filter.type())));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("height", filter.heightMin(), filter.heightMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("width", filter.widthMin(), filter.widthMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("depth", filter.depthMin(), filter.depthMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("countCells", filter.countCellsMin(), filter.countCellsMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("displayPurpose", filter.displayPurpose()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.accessPurpose(filter.accessPurpose()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("paymentPurpose", filter.paymentPurpose()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("printerPurpose", filter.printerPurpose()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("colorBody", filter.colorBody()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("colorDoor", filter.colorDoor()));
        Specification<LBCEntity> specification = com.lb_calc_web.repository.specification.CatalogSpecifications.all(specifications);
        return repository.findAll(specification, pageable).map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds));
    }

    @Override
    public List<LBC> findAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(LBCEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds)).toList();
    }

    @Override
    public Optional<LBC> findById(Long id) {
        validateId(id);
        return repository.findById(id).map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds));
    }

    @Override
    @Transactional
    public LBC save(LBC domain) {
        Objects.requireNonNull(domain, "LBC не должен быть null");
        Optional<LBCEntity> existing = domain.getId() == null ? Optional.empty() : repository.findById(domain.getId());
        if (domain.getId() != null && existing.isEmpty()) throw notFound(domain.getId());
        var functional = domain.getControlConfiguration().getFunctionalConfiguration();
        Optional<LBC> duplicate = repository.findCandidates(domain.getHeight(), domain.getWidth(), domain.getDepth(),
                        domain.getUpperFrame(), domain.getBottomFrame(), domain.getColorBody(), domain.getColorDoor(),
                        domain.getTypeLb(), domain.getDoorThickness(), domain.getDirectionDoorOpening(), domain.getCountCells(),
                        functional.getDisplay(), functional.getAccess().contains(AccessPurpose.PIN),
                        functional.getAccess().contains(AccessPurpose.RFID), functional.getAccess().contains(AccessPurpose.BAR_CODE),
                        functional.getAccess().contains(AccessPurpose.QR_CODE), functional.getPayment(), functional.getPrinter())
                .stream().filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
                .map(entity -> LBCEntityMapper.toDomain(entity, sizeBounds)).filter(domain::equals).findFirst();
        if (duplicate.isPresent()) return duplicate.get();
        LBCEntity entity = existing.orElseGet(LBCEntity::create);
        if (existing.isPresent()) repository.flush();
        LBCEntityMapper.updateEntity(domain, entity, this::findEquipmentEntity);
        LBCEntity saved = repository.save(entity);
        domain.setId(saved.getId());
        return domain;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        validateId(id);
        LBCEntity entity = repository.findById(id).orElseThrow(() -> notFound(id));
        if (repository.existsInALS(id)) throw new IllegalStateException(
                "Нельзя удалить LBC с id=" + id + ": модуль используется в конфигурациях ALS");
        repository.delete(entity);
    }

    private EquipmentEntity findEquipmentEntity(Equipment equipment) {
        Objects.requireNonNull(equipment, "Оборудование не должно быть null");
        Long id = equipment.getId();
        if (id == null || id <= 0) throw new IllegalArgumentException(
                "Модель оборудования должна иметь положительный идентификатор");
        return equipmentRepository.findById(id).orElseThrow(() ->
                new NoSuchElementException("Модель оборудования с id=" + id + " не найдена"));
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) throw notFound(id);
    }

    private NoSuchElementException notFound(Long id) {
        return new NoSuchElementException("LBC с id=" + id + " не найден");
    }
}