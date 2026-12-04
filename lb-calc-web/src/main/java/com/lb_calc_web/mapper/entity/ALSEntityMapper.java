package com.lb_calc_web.mapper.entity;

import com.lb_calc_web.domain.configuration.SizeBounds;

import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.ALSModuleEntity;
import com.lb_calc_web.entity.ModuleEntity;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Преобразует агрегат ALS между доменной и persistence-моделями. */
public final class ALSEntityMapper {

    private ALSEntityMapper() {
    }

    /** Восстанавливает ALS с настройками геометрии LC и LBC. */
    public static ALS toDomain(ALSEntity entity, SizeBounds bounds) {
        Objects.requireNonNull(entity, "ALSEntity не должен быть null");

        List<Module> modules = entity.getModules().stream()
                .sorted(Comparator.comparingInt(ALSModuleEntity::getModuleOrder))
                .map(association -> {
                    Module module = ModuleEntityMapper.toDomain(association.getModule(), bounds);
                    module.setInstanceId(association.getId());
                    return module;
                }).toList();

        ALS domain = new ALS(
                entity.getHeight(),
                entity.getDepth(),
                entity.getUpperFrame(),
                entity.getBottomFrame(),
                entity.getColorBody(),
                entity.getColorDoor(),
                modules
        );

        // Функциональная конфигурация ALS хранится отдельно и синхронизируется
        // с функциональными назначениями единственного управляющего модуля.
        domain.setFunctionalConfiguration(new FunctionalConfiguration(
                entity.getDisplayPurpose(),
                entity.getAccessPurposes(),
                entity.getPaymentPurpose(),
                entity.getPrinterPurpose()
        ));

        domain.setId(entity.getId());
        return ALS.restoreText(
                domain,
                entity.getName(),
                entity.getDescription(),
                modules
        );
    }

    /** Создаёт JPA-сущность ALS из доменной конфигурации. */
    public static ALSEntity toEntity(
            ALS domain,
            List<ModuleEntity> moduleEntities
    ) {
        Objects.requireNonNull(domain, "ALS не должен быть null");
        Objects.requireNonNull(moduleEntities, "Список модулей не должен быть null");

        ALSEntity entity = new ALSEntity();
        updateEntity(domain, entity, moduleEntities);
        return entity;
    }

    /** Обновляет существующую JPA-сущность данными доменной ALS. */
    public static void updateEntity(
            ALS domain,
            ALSEntity entity,
            List<ModuleEntity> moduleEntities
    ) {
        Objects.requireNonNull(domain, "ALS не должен быть null");
        Objects.requireNonNull(entity, "ALSEntity не должен быть null");
        Objects.requireNonNull(moduleEntities, "Список модулей не должен быть null");

        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setWidth(domain.getWidth());
        entity.setHeight(domain.getHeight());
        entity.setDepth(domain.getDepth());
        entity.setUpperFrame(domain.getUpperFrame());
        entity.setBottomFrame(domain.getBottomFrame());
        entity.setColorBody(domain.getColorBody());
        entity.setColorDoor(domain.getColorDoor());
        FunctionalConfiguration configuration = domain.getFunctionalConfiguration();
        entity.setDisplayPurpose(configuration.getDisplay());
        entity.setAccessPurposes(configuration.getAccess());
        entity.setPaymentPurpose(configuration.getPayment());
        entity.setPrinterPurpose(configuration.getPrinter());

        List<Module> domainModules = domain.getModules();
        if (moduleEntities.size() != domainModules.size()
                || moduleEntities.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Список JPA-модулей должен соответствовать физическому составу ALS");
        }
        entity.synchronizeModules(moduleEntities,
                domainModules.stream().map(Module::getInstanceId).toList());
    }

    /** Переносит каталожные ID и ID сохранённых связей в доменные модули. */
    public static void restoreModuleIdentities(ALS domain, ALSEntity entity) {
        List<ALSModuleEntity> associations = entity.getModules().stream()
                .sorted(Comparator.comparingInt(ALSModuleEntity::getModuleOrder))
                .toList();
        List<Long> moduleIds = associations.stream()
                .map(association -> association.getModule().getId()).toList();
        List<Long> instanceIds = associations.stream()
                .map(ALSModuleEntity::getId).toList();
        domain.restoreModuleIdentities(moduleIds, instanceIds);
    }
}
