package com.lb_calc_web.repository;

import com.lb_calc_web.entity.ProjectEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/** Репозиторий для работы с проектами. */
@Repository
public interface ProjectRepository
    extends JpaRepository<ProjectEntity, Long>, JpaSpecificationExecutor<ProjectEntity> {

  /** Загружает авторов проекта одним запросом при постраничной выборке. */
  @Override
  @EntityGraph(attributePaths = {"createdBy", "updatedBy"})
  Page<ProjectEntity> findAll(Specification<ProjectEntity> specification, Pageable pageable);

  /** Загружает сотрудников проекта при получении полного списка. */
  @Override
  @EntityGraph(attributePaths = {"createdBy", "updatedBy"})
  List<ProjectEntity> findAll(Sort sort);
}
