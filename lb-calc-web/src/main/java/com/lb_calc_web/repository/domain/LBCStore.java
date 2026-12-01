package com.lb_calc_web.repository.domain;

import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.service.ModuleCatalogFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

/** Порт хранения доменных конфигураций LBC. */
public interface LBCStore {
    Page<LBC> findPage(ModuleCatalogFilter filter, Pageable pageable);
    List<LBC> findAll();
    Optional<LBC> findById(Long id);
    LBC save(LBC domain);
    void delete(Long id);
}