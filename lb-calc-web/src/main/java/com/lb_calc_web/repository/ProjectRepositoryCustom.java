package com.lb_calc_web.repository;

import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.repository.ProjectRepository.ProjectCatalogFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Пользовательские операции репозитория проектов. */
public interface ProjectRepositoryCustom {

  /**
   * Возвращает страницу проектов без загрузки состава ALS.
   *
   * @param filter параметры фильтрации
   * @param pageable параметры сортировки и страницы
   * @return страница доменных проектов
   */
  Page<Project> findPage(ProjectCatalogFilter filter, Pageable pageable);
}
