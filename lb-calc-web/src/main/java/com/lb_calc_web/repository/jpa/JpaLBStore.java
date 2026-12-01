package com.lb_calc_web.repository.jpa;

import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.mapper.entity.LBEntityMapper;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.domain.LBStore;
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

/** JPA-реализация порта хранения доменных конфигураций LB. */
@Repository
@Transactional(readOnly = true)
public class JpaLBStore implements LBStore {
    private final LBRepository repository;
    private final SizeBounds sizeBounds;

    public JpaLBStore(LBRepository repository, SizeBounds sizeBounds) {
        this.repository = Objects.requireNonNull(repository);
        this.sizeBounds = Objects.requireNonNull(sizeBounds);
    }

    @Override
    public Page<LB> findPage(ModuleCatalogFilter filter, Pageable pageable) {
        List<Specification<LBEntity>> specifications = new ArrayList<>();
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.id(filter.id()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.containsIgnoreCase("name", filter.name()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal(
                "type", filter.type() == null || filter.type().isBlank()
                        ? null : com.lb_calc_web.domain.attributes.TypeLb.valueOf(filter.type())));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("height", filter.heightMin(), filter.heightMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("width", filter.widthMin(), filter.widthMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("depth", filter.depthMin(), filter.depthMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("upperFrame", filter.upperFrameMin(), filter.upperFrameMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("bottomFrame", filter.bottomFrameMin(), filter.bottomFrameMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.integerRange("countCells", filter.countCellsMin(), filter.countCellsMax()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("directionDoorOpening", filter.directionDoorOpening()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("colorBody", filter.colorBody()));
        specifications.add(com.lb_calc_web.repository.specification.CatalogSpecifications.equal("colorDoor", filter.colorDoor()));
        Specification<LBEntity> specification = com.lb_calc_web.repository.specification.CatalogSpecifications.all(specifications);
        return repository.findAll(specification, pageable).map(entity -> LBEntityMapper.toDomain(entity, sizeBounds));
    }

    @Override
    public List<LB> findAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(LBEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(entity -> LBEntityMapper.toDomain(entity, sizeBounds)).toList();
    }

    @Override
    public Optional<LB> findById(Long id) {
        validateId(id);
        return repository.findById(id).map(entity -> LBEntityMapper.toDomain(entity, sizeBounds));
    }

    @Override
    @Transactional
    public LB save(LB domain) {
        Objects.requireNonNull(domain, "LB не должен быть null");
        Optional<LBEntity> existing = domain.getId() == null ? Optional.empty() : repository.findById(domain.getId());
        if (domain.getId() != null && existing.isEmpty()) throw notFound(domain.getId());
        Optional<LB> duplicate = repository.findCandidates(domain.getHeight(), domain.getWidth(), domain.getDepth(),
                        domain.getUpperFrame(), domain.getBottomFrame(), domain.getTypeLb(), domain.getDoorThickness(),
                        domain.getDirectionDoorOpening(), domain.getCountCells(), domain.getColorBody(), domain.getColorDoor())
                .stream().filter(entity -> !Objects.equals(entity.getId(), domain.getId()))
                .map(entity -> LBEntityMapper.toDomain(entity, sizeBounds)).filter(domain::equals).findFirst();
        if (duplicate.isPresent()) {
            domain.setId(duplicate.get().getId());
            return duplicate.get();
        }
        LBEntity entity = existing.orElseGet(LBEntity::new);
        LBEntityMapper.updateEntity(domain, entity);
        LBEntity saved = repository.save(entity);
        domain.setId(saved.getId());
        return LBEntityMapper.toDomain(saved, sizeBounds);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        validateId(id);
        LBEntity entity = repository.findById(id).orElseThrow(() -> notFound(id));
        if (repository.existsInALS(id)) throw new IllegalStateException(
                "Нельзя удалить LB с id=" + id + ": модуль используется в конфигурациях ALS");
        repository.delete(entity);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) throw notFound(id);
    }

    private NoSuchElementException notFound(Long id) {
        return new NoSuchElementException("LB с id=" + id + " не найден");
    }
}