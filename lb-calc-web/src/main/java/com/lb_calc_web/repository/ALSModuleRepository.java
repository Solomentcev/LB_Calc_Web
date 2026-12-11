package com.lb_calc_web.repository;

import com.lb_calc_web.entity.ALSModuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий связей модулей с конфигурациями ALS. */
public interface ALSModuleRepository extends JpaRepository<ALSModuleEntity, Long> {

  /** Проверяет наличие ссылки на модуль LB. */
  boolean existsByLbId(Long moduleId);

  /** Проверяет наличие ссылки на модуль LC. */
  boolean existsByLcId(Long moduleId);

  /** Проверяет наличие ссылки на модуль LBC. */
  boolean existsByLbcId(Long moduleId);
}
