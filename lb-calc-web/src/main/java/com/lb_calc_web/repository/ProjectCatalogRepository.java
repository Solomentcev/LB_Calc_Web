package com.lb_calc_web.repository;

import com.lb_calc_web.domain.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Репозиторий каталога проектов, возвращающий доменные модели. */
public interface ProjectCatalogRepository {

  /**
   * Возвращает страницу проектов без загрузки состава ALS.
   *
   * @param filter параметры фильтрации
   * @param pageable параметры сортировки и страницы
   * @return страница доменных проектов
   */
  Page<Project> findPage(ProjectCatalogFilter filter, Pageable pageable);
}
