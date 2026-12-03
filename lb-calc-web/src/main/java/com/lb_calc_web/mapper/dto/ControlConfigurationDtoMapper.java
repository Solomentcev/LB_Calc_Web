package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.EquipmentDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Set;

/** Преобразует функциональную конфигурацию и комплектацию управляющего модуля между DTO и доменом. */
public final class ControlConfigurationDtoMapper {

    private ControlConfigurationDtoMapper() {
    }

    /** Преобразует функциональные назначения домена в DTO. */
    public static FunctionalConfigurationDTO toFunctionalDto(FunctionalConfiguration configuration) {
        Objects.requireNonNull(configuration, "Функциональная конфигурация не должна быть null");
        FunctionalConfigurationDTO dto = new FunctionalConfigurationDTO();
        dto.setDisplay(configuration.getDisplay());
        dto.setAccess(configuration.getAccess());
        dto.setPayment(configuration.getPayment());
        dto.setPrinter(configuration.getPrinter());
        return dto;
    }

    /**
     * Преобразует выбранные физические модели в представление с названиями,
     * характеристиками и количеством для отображения комплектации.
     */
    public static List<EquipmentDTO> toEquipmentDetails(ControlConfiguration configuration) {
        Objects.requireNonNull(configuration, "Конфигурация управляющего модуля не должна быть null");
        List<EquipmentDTO> result = new ArrayList<>();
        configuration.getEquipment().forEach((model, quantity) -> {
            EquipmentDTO dto = EquipmentDtoMapper.toDto(model);
            dto.setQuantity(quantity);
            result.add(dto);
        });

        findMissingRequirements(configuration).forEach((type, purposes) -> purposes.forEach(purpose ->
                result.add(createUnselectedEquipment(type, purpose))));

        return List.copyOf(result);
    }

    /** Преобразует выбранные модели оборудования в доменную конфигурацию по переданному каталогу. */
    public static ControlConfiguration toDomain(
            FunctionalConfigurationDTO functionalDto,
            List<EquipmentDTO> selectedEquipment,
            List<Equipment> catalog
    ) {
        FunctionalConfiguration functional = toFunctionalDomain(functionalDto);
        Objects.requireNonNull(catalog, "Каталог оборудования не должен быть null");
        Map<Long, Equipment> catalogById = catalog.stream()
                .collect(java.util.stream.Collectors.toMap(Equipment::getId, model -> model));
        Map<Equipment, Integer> selectedModels = new LinkedHashMap<>();
        if (selectedEquipment != null) {
            for (EquipmentDTO selection : selectedEquipment) {
                if (selection == null) {
                    throw new IllegalArgumentException("Строка комплектации не должна быть пустой");
                }
                if (selection.getId() == null) {
                    continue;
                }
                Long equipmentId = selection.getId();
                if (equipmentId <= 0) {
                    throw new IllegalArgumentException("Идентификатор модели оборудования должен быть положительным");
                }
                Integer quantity = selection.getQuantity();
                if (quantity == null || quantity < 1) {
                    throw new IllegalArgumentException("Количество оборудования должно быть не меньше 1");
                }
                Equipment model = catalogById.get(equipmentId);
                if (model == null) {
                    throw new IllegalArgumentException("Модель оборудования не найдена в каталоге: " + equipmentId);
                }
                if (selectedModels.putIfAbsent(model, quantity) != null) {
                    throw new IllegalArgumentException("Одна модель оборудования не может быть указана несколько раз");
                }
            }
        }
        return new ControlConfiguration(functional, selectedModels);
    }

    /** Определяет отсутствующие модели для отображения незаполненных строк комплектации. */
    private static Map<EquipmentFunctionalType, Set<EquipmentPurpose>> findMissingRequirements(
            ControlConfiguration configuration
    ) {
        Map<EquipmentFunctionalType, Set<EquipmentPurpose>> missing = new LinkedHashMap<>();
        Map<Equipment, Integer> selected = configuration.getEquipment();
        configuration.getRequiredEquipment().forEach((type, purposes) -> {
            Set<EquipmentPurpose> absent = purposes.stream()
                    .filter(required -> selected.keySet().stream()
                            .noneMatch(model -> model.getFunctionalType() == type
                                    && supportsRequirement(model, required)))
                    .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
            if (!absent.isEmpty()) {
                missing.put(type, Set.copyOf(absent));
            }
        });
        return missing;
    }

    /** Учитывает комбинированную платёжную модель при построении строк комплектации. */
    private static boolean supportsRequirement(Equipment model, EquipmentPurpose required) {
        if (model.getFunctionalType() == EquipmentFunctionalType.PAYMENT
                && model.getPurpose() == PaymentPurpose.CARDS_AND_CASH) {
            return required == PaymentPurpose.CARDS || required == PaymentPurpose.CASH;
        }
        return model.getPurpose().equals(required);
    }

    /** Создаёт строку комплектации для обязательного назначения без выбранной модели. */
    private static EquipmentDTO createUnselectedEquipment(
            EquipmentFunctionalType type, EquipmentPurpose purpose
    ) {
        EquipmentCategory category = java.util.Arrays.stream(EquipmentCategory.values())
                .filter(candidate -> candidate.getFunctionalType() == type
                        && candidate.supports(purpose))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Для назначения " + purpose + " не определена категория оборудования"));

        EquipmentDTO dto = new EquipmentDTO();
        dto.setFunctionalType(type);
        dto.setPurpose(purpose.toString());
        dto.setCategory(category);
        dto.setName("Модель не выбрана");
        dto.setDescription("");
        dto.setQuantity(1);
        return dto;
    }

    private static FunctionalConfiguration toFunctionalDomain(FunctionalConfigurationDTO dto) {
        return new FunctionalConfiguration(
                dto == null || dto.getDisplay() == null
                        ? com.lb_calc_web.domain.equipment.DisplayPurpose.NONE : dto.getDisplay(),
                dto == null || dto.getAccess() == null ? Set.of() : dto.getAccess(),
                dto == null || dto.getPayment() == null
                        ? com.lb_calc_web.domain.equipment.PaymentPurpose.NONE : dto.getPayment(),
                dto == null || dto.getPrinter() == null
                        ? com.lb_calc_web.domain.equipment.PrinterPurpose.ABSENT : dto.getPrinter()
        );
    }
}
