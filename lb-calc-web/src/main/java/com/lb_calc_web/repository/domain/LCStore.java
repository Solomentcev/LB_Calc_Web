package com.lb_calc_web.repository.domain;

import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.service.LCCatalogFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/** Порт хранения доменных конфигураций LC. */
public interface LCStore {

    Page<LC> findPage(LCCatalogFilter filter, Pageable pageable);

    List<LC> findAll();

    Optional<LC> findById(Long id);

    LC save(LC domain);

    void delete(Long id);
}
