package com.lb_calc_web.repository.domain;

import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.service.ModuleCatalogFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

/** Порт хранения доменных конфигураций LB. */
public interface LBStore {
    Page<LB> findPage(ModuleCatalogFilter filter, Pageable pageable);
    List<LB> findAll();
    Optional<LB> findById(Long id);
    LB save(LB domain);
    void delete(Long id);
}