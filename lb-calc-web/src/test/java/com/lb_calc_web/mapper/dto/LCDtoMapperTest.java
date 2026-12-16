package com.lb_calc_web.mapper.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.dto.LCDTO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;







class LCDtoMapperTest {


  @Test
  void toDomain_shouldRecalculateWidthInsteadOfUsingDtoValue() {
    LCDTO dto = TestDataFactory.validLCDTO(13L);
    dto.setWidth(0);

    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertEquals(TestDataFactory.lcMinimumWidth(), restored.getWidth());
  }

  @Test
  void toDto_shouldMapFunctionalConfigurationAndPhysicalEquipmentSeparately() {
    LC source = TestDataFactory.validLC(null);
    Equipment scanner =
        new Equipment(
            501L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Сканер штрихкода",
            "",
            0,
            0,
            0);
    LC domain =
        new LC(
            source.getHeight(),
            source.getWidth(),
            source.getDepth(),
            source.getUpperFrame(),
            source.getBottomFrame(),
            source.getColorBody(),
            source.getColorDoor(),
            new ControlConfiguration(
                source.getControlConfiguration().getFunctionalConfiguration(), Map.of(scanner, 2)),
            TestDataFactory.createSizeBounds());

    LCDTO dto = LCDtoMapper.toDto(domain);

    assertEquals(
        AccessPurpose.RFID, dto.getFunctionalConfiguration().getAccess().iterator().next());
    assertEquals(2, dto.getSelectedEquipment().size());
    var selectedScanner =
        dto.getSelectedEquipment().stream()
            .filter(item -> item.getId() != null)
            .findFirst()
            .orElseThrow();
    assertEquals(501L, selectedScanner.getId());
    assertEquals("Сканер штрихкода", selectedScanner.getName());
    assertEquals(2, selectedScanner.getQuantity());
    assertTrue(
        dto.getSelectedEquipment().stream()
            .anyMatch(item -> item.getId() == null && item.getName().equals("Модель не выбрана")));
  }

  @Test
  void toDomain_shouldRestoreSelectedEquipmentFromFormFields() {
    final LCDTO dto = TestDataFactory.validLCDTO(10L);
    EquipmentDTO selected = new EquipmentDTO();
    selected.setId(502L);
    selected.setQuantity(2);
    selected.setFunctionalType(EquipmentFunctionalType.ACCESS);
    selected.setPurpose(AccessPurpose.RFID.name());
    // MVC-форма отправляет ID, функциональный тип, назначение и количество.
    // Остальные характеристики сервис восстановит по ID из каталога.
    selected.setCategory(null);
    selected.setName(null);
    selected.setDescription(null);
    selected.setWidth(0);
    selected.setHeight(0);
    selected.setDepth(0);
    dto.setSelectedEquipment(List.of(selected));
    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    var restoredEquipment = restored.getEquipment().keySet().iterator().next();
    assertEquals(2, restored.getControlConfiguration().getQuantity(restoredEquipment));
    assertEquals(EquipmentCategory.RFID_READER, restoredEquipment.getCategory());
  }

  @Test
  void toDomain_shouldNotRestoreEquipmentWhenSelectionWasNotSubmitted() {
    LCDTO dto = TestDataFactory.validLCDTO(11L);
    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertTrue(restored.getEquipment().isEmpty());
  }

  @Test
  void toDomain_shouldKeepExplicitlyEmptySelectionEmpty() {
    LCDTO dto = TestDataFactory.validLCDTO(12L);
    dto.setSelectedEquipment(List.of());

    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertTrue(restored.getEquipment().isEmpty());
  }
}
