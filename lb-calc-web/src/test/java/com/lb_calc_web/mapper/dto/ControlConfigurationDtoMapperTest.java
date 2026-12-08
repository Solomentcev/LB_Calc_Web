package com.lb_calc_web.mapper.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.dto.EquipmentDTO;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ControlConfigurationDtoMapperTest {

  @Test
  void toEquipmentDetails_shouldExposeRowsForEveryMissingPhysicalRequirement() {
    FunctionalConfiguration functional =
        new FunctionalConfiguration(
            DisplayPurpose.INCH_17,
            Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE, AccessPurpose.PIN),
            PaymentPurpose.CARDS_AND_CASH,
            PrinterPurpose.PRESENT);
    ControlConfiguration configuration = new ControlConfiguration(functional, Map.of());

    List<EquipmentDTO> result = ControlConfigurationDtoMapper.toEquipmentDetails(configuration);

    assertEquals(6, result.size());
    assertTrue(result.stream().allMatch(item -> item.getId() == null));
    assertTrue(result.stream().allMatch(item -> item.getQuantity() == 1));
    assertTrue(result.stream().noneMatch(item -> item.getPurpose().equals("PIN")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.DISPLAY
                        && item.getPurpose().equals("INCH_17")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.ACCESS
                        && item.getPurpose().equals("RFID")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.ACCESS
                        && item.getPurpose().equals("QR_CODE")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.PAYMENT
                        && item.getPurpose().equals("CARDS")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.PAYMENT
                        && item.getPurpose().equals("CASH")));
    assertTrue(
        result.stream()
            .anyMatch(
                item ->
                    item.getFunctionalType() == EquipmentFunctionalType.PRINTER
                        && item.getPurpose().equals("PRESENT")));
    assertTrue(result.stream().allMatch(item -> item.getName().equals("Модель не выбрана")));
  }

  @Test
  void toEquipmentDetails_shouldNotAddMissingRowsWhenCombinedPaymentModelCoversBothRequirements() {
    com.lb_calc_web.domain.equipment.Equipment combinedPayment =
        new com.lb_calc_web.domain.equipment.Equipment(
            42L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS_AND_CASH,
            com.lb_calc_web.domain.equipment.EquipmentCategory.PAYMENT_TERMINAL,
            "Комбинированный терминал",
            "",
            0,
            0,
            0);
    FunctionalConfiguration functional =
        new FunctionalConfiguration(
            DisplayPurpose.NONE, Set.of(), PaymentPurpose.CARDS_AND_CASH, PrinterPurpose.ABSENT);
    ControlConfiguration configuration =
        new ControlConfiguration(functional, Map.of(combinedPayment, 1));

    List<EquipmentDTO> result = ControlConfigurationDtoMapper.toEquipmentDetails(configuration);

    assertEquals(1, result.size());
    assertEquals(42L, result.get(0).getId());
    assertEquals("Комбинированный терминал", result.get(0).getName());
  }

  @Test
  void toDomain_shouldIgnorePlaceholderRowsWithoutSelectedModelId() {
    FunctionalConfiguration functional =
        new FunctionalConfiguration(
            DisplayPurpose.INCH_17, Set.of(), PaymentPurpose.NONE, PrinterPurpose.ABSENT);
    EquipmentDTO placeholder = new EquipmentDTO();
    placeholder.setFunctionalType(EquipmentFunctionalType.DISPLAY);
    placeholder.setPurpose("INCH_17");
    placeholder.setName("Модель не выбрана");
    placeholder.setQuantity(1);

    ControlConfiguration result =
        ControlConfigurationDtoMapper.toDomain(
            ControlConfigurationDtoMapper.toFunctionalDto(functional), List.of(placeholder));

    assertEquals(functional, result.getFunctionalConfiguration());
    assertTrue(result.getEquipment().isEmpty());
  }

  @Test
  void toDomain_shouldRejectSelectedEquipmentThatDoesNotMatchFunctionalConfiguration() {
    FunctionalConfiguration functional =
        new FunctionalConfiguration(
            DisplayPurpose.INCH_17, Set.of(), PaymentPurpose.NONE, PrinterPurpose.ABSENT);
    EquipmentDTO incompatibleSelection = new EquipmentDTO();
    incompatibleSelection.setId(77L);
    incompatibleSelection.setFunctionalType(EquipmentFunctionalType.ACCESS);
    incompatibleSelection.setPurpose("RFID");
    incompatibleSelection.setQuantity(1);

    assertThrows(
        IllegalArgumentException.class,
        () ->
            ControlConfigurationDtoMapper.toDomain(
                ControlConfigurationDtoMapper.toFunctionalDto(functional),
                List.of(incompatibleSelection)));
  }

}
