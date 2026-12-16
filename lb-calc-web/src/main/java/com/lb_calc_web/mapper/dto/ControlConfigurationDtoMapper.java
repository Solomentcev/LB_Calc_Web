package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.EquipmentPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfigurationResolver;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;



/**
 * Преобразует функциональную конфигурацию и комплектацию управляющего модуля между DTO и доменом.
 */
public final class ControlConfigurationDtoMapper {

  private static final FunctionalConfigurationResolver RESOLVER =
      new FunctionalConfigurationResolver();

  private ControlConfigurationDtoMapper() {}

  /** Преобразует функциональные назначения домена в DTO. */
  public static FunctionalConfigurationDTO toFunctionalDto(FunctionalConfiguration configuration) {
    FunctionalConfigurationDTO dto = new FunctionalConfigurationDTO();
    dto.setDisplay(configuration.getDisplay());
    dto.setAccess(configuration.getAccess());
    dto.setPayment(configuration.getPayment());
    dto.setPrinter(configuration.getPrinter());
    return dto;
  }

  /**
   * Преобразует выбранные физические модели в представление с названиями, характеристиками и
   * количеством для отображения комплектации.
   */
  public static List<EquipmentDTO> toEquipmentDetails(ControlConfiguration configuration) {
    List<EquipmentDTO> result = new ArrayList<>();
    configuration
        .getEquipment()
        .forEach(
            (model, quantity) -> {
              EquipmentDTO dto = EquipmentDtoMapper.toDto(model);
              dto.setQuantity(quantity);
              result.add(dto);
            });

    RESOLVER
        .findMissingRequirements(
            configuration.getFunctionalConfiguration(), configuration.getEquipment())
        .forEach(
            (type, purposes) ->
                purposes.forEach(purpose -> result.add(createUnselectedEquipment(type, purpose))));

    return List.copyOf(result);
  }

  /** Преобразует выбранные модели из DTO в доменную конфигурацию без обращения к каталогу. */
  public static ControlConfiguration toDomain(
      FunctionalConfigurationDTO functionalDto, List<EquipmentDTO> selectedEquipment) {
    FunctionalConfiguration functional = toFunctionalDomain(functionalDto);
    Map<Equipment, Integer> selectedModels =
        new LinkedHashMap<>();
    if (selectedEquipment != null) {
      for (EquipmentDTO selection : selectedEquipment) {
        if (selection.getId() == null) {
          continue;
        }
        Long equipmentId = selection.getId();
        Integer quantity = selection.getQuantity();
        Equipment model =
            EquipmentDtoMapper.toDomain(selection, equipmentId);
        selectedModels.merge(model, quantity, Math::addExact);
      }
    }
    return new ControlConfiguration(functional, selectedModels);
  }

  /** Создаёт строку комплектации для обязательного назначения без выбранной модели. */
  private static EquipmentDTO createUnselectedEquipment(
      EquipmentFunctionalType type, EquipmentPurpose purpose) {
    EquipmentCategory category = EquipmentCategory.forPurpose(type, purpose);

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
            ? DisplayPurpose.NONE
            : dto.getDisplay(),
        dto == null || dto.getAccess() == null ? Set.of() : dto.getAccess(),
        dto == null || dto.getPayment() == null
            ? PaymentPurpose.NONE
            : dto.getPayment(),
        dto == null || dto.getPrinter() == null
            ? PrinterPurpose.ABSENT
            : dto.getPrinter());
  }
}
