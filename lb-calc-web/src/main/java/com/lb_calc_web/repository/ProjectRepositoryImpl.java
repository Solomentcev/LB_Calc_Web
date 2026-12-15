package com.lb_calc_web.repository;

import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.entity.ProjectEntity;
import com.lb_calc_web.mapper.entity.ProjectEntityMapper;
import com.lb_calc_web.repository.ProjectRepository.ProjectCatalogFilter;
import com.lb_calc_web.repository.specification.CatalogSpecifications;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** Реализация постраничного запроса каталога проектов на стороне JPA. */
@Repository
public class ProjectRepositoryImpl {

  @PersistenceContext
  private EntityManager entityManager;

  @Override
  public Page<Project> findPage(ProjectCatalogFilter filter, Pageable pageable) {
    Objects.requireNonNull(filter, "Фильтр не должен быть null");
    Objects.requireNonNull(pageable, "Параметры страницы не должны быть null");

    Specification<ProjectEntity> specification = createSpecification(filter);
    CriteriaBuilder builder = entityManager.getCriteriaBuilder();

    CriteriaQuery<ProjectEntity> query = builder.createQuery(ProjectEntity.class);
    Root<ProjectEntity> root = query.from(ProjectEntity.class);
    root.fetch("createdBy", JoinType.LEFT);
    root.fetch("updatedBy", JoinType.LEFT);

    Predicate predicate = specification.toPredicate(root, query, builder);
    query.select(root).where(predicate);
    applySort(query, root, builder, pageable.getSort());

    List<Project> projects =
        entityManager
            .createQuery(query)
            .setFirstResult(Math.toIntExact(pageable.getOffset()))
            .setMaxResults(pageable.getPageSize())
            .getResultList()
            .stream()
            .map(ProjectEntityMapper::toDomainWithoutALS)
            .toList();

    long total = count(specification, builder);
    return new PageImpl<>(projects, pageable, total);
  }

  private Specification<ProjectEntity> createSpecification(ProjectCatalogFilter filter) {
    return CatalogSpecifications.all(
        Arrays.asList(
            CatalogSpecifications.id(filter.id()),
            CatalogSpecifications.containsIgnoreCase("name", filter.name()),
            CatalogSpecifications.containsIgnoreCase("company", filter.company()),
            CatalogSpecifications.containsIgnoreCase("description", filter.description()),
            CatalogSpecifications.containsIgnoreCase(
                "createdBy.firstName", filter.createdByFirstName()),
            CatalogSpecifications.containsIgnoreCase(
                "createdBy.lastName", filter.createdByLastName()),
            CatalogSpecifications.containsIgnoreCase(
                "updatedBy.firstName", filter.updatedByFirstName()),
            CatalogSpecifications.containsIgnoreCase(
                "updatedBy.lastName", filter.updatedByLastName()),
            CatalogSpecifications.range("createdAt", filter.createdAtFrom(), filter.createdAtTo()),
            CatalogSpecifications.range(
                "updatedAt", filter.updatedAtFrom(), filter.updatedAtTo())));
  }

  private long count(Specification<ProjectEntity> specification, CriteriaBuilder builder) {
    CriteriaQuery<Long> countQuery = builder.createQuery(Long.class);
    Root<ProjectEntity> root = countQuery.from(ProjectEntity.class);
    Predicate predicate = specification.toPredicate(root, countQuery, builder);
    countQuery.select(builder.countDistinct(root)).where(predicate);
    return entityManager.createQuery(countQuery).getSingleResult();
  }

  private void applySort(
      CriteriaQuery<ProjectEntity> query,
      Root<ProjectEntity> root,
      CriteriaBuilder builder,
      Sort sort) {
    List<Order> orders =
        sort.stream()
            .map(
                order -> {
                  Path<?> path = resolvePath(root, order.getProperty());
                  return order.isAscending() ? builder.asc(path) : builder.desc(path);
                })
            .toList();
    if (!orders.isEmpty()) {
      query.orderBy(orders);
    }
  }

  private Path<?> resolvePath(Root<ProjectEntity> root, String property) {
    Path<?> path = root;
    for (String part : property.split("\\.")) {
      path = path.get(part);
    }
    return path;
  }
}