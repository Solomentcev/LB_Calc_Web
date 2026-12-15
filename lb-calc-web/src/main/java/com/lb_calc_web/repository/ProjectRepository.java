package com.lb_calc_web.repository;

import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.entity.ProjectEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Репозиторий для работы с проектами. */
@Repository
public interface ProjectRepository extends JpaRepository<ProjectEntity, Long> {

  /** Параметры фильтрации списка проектов. */
  record ProjectCatalogFilter(
      Long id,
      String name,
      String company,
      String description,
      String createdByFirstName,
      String createdByLastName,
      LocalDate createdAtFrom,
      LocalDate createdAtTo,
      String updatedByFirstName,
      String updatedByLastName,
      LocalDate updatedAtFrom,
      LocalDate updatedAtTo) {}

  /**
   * Возвращает страницу проектов без загрузки состава ALS.
   *
   * @param filter параметры фильтрации
   * @param pageable параметры сортировки и страницы
   * @return страница доменных проектов
   */
  Page<Project> findPage(ProjectCatalogFilter filter, Pageable pageable);

  /** Загружает сотрудников проекта при получении полного списка. */
  @Override
  @EntityGraph(attributePaths = {"createdBy", "updatedBy"})
  List<ProjectEntity> findAll(Sort sort);
}