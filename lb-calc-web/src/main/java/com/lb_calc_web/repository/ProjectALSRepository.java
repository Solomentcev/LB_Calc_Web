package com.lb_calc_web.repository;

import com.lb_calc_web.entity.ProjectALSEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Репозиторий связей между проектами и конфигурациями ALS. */
@Repository
public interface ProjectALSRepository extends JpaRepository<ProjectALSEntity, Long> {

  /** Находит связь ALS с проектом по идентификаторам проекта и конфигурации. */
  Optional<ProjectALSEntity> findByProject_IdAndAls_Id(Long projectId, Long alsId);

  /** Проверяет, используется ли конфигурация ALS хотя бы в одном проекте. */
  boolean existsByAlsId(Long alsId);
}
