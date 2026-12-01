package com.lb_calc_web.mapper.entity;

import com.lb_calc_web.service.validation.size.SizeBounds;

import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;


/** Преобразует конкретные типы модулей между доменной и persistence-моделями. */
public final class ModuleEntityMapper {

    private ModuleEntityMapper() {
    }

    /** Восстанавливает модуль с настройками геометрии LC и LBC. */
    public static Module toDomain(ModuleEntity entity, SizeBounds bounds) {
        if (entity == null) {
            return null;
        }

        ModuleEntity concreteEntity = entity;
        if (concreteEntity instanceof LBCEntity lbcEntity) {
            return LBCEntityMapper.toDomain(lbcEntity, bounds);
        }
        if (concreteEntity instanceof LBEntity lbEntity) {
            return LBEntityMapper.toDomain(lbEntity, bounds);
        }
        if (concreteEntity instanceof LCEntity lcEntity) {
            return LCEntityMapper.toDomain(lcEntity, bounds);
        }

        throw new IllegalArgumentException(
                "Неподдерживаемый тип ModuleEntity: " + concreteEntity.getClass().getName()
        );
    }

}
