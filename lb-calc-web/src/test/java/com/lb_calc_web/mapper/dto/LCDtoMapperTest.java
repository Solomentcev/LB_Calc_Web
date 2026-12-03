package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.LCDTO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LCDtoMapperTest {

    @Test
    void toDto_shouldMapFunctionalConfigurationAndPhysicalEquipmentSeparately() {
        LC source = TestDataFactory.validLC(null);
        Equipment scanner = new Equipment(
                501L,
                EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID,
                EquipmentCategory.RFID_READER,
                "Сканер штрихкода",
                "",
                0,
                0,
                0
        );
        LC domain = new LC(
                source.getHeight(),
                source.getWidth(),
                source.getDepth(),
                source.getUpperFrame(),
                source.getBottomFrame(),
                source.getColorBody(),
                source.getColorDoor(),
                new ControlConfiguration(
                        source.getControlConfiguration().getFunctionalConfiguration(),
                        Map.of(scanner, 2)
                ),
                TestDataFactory.createSizeBounds()
        );

        LCDTO dto = LCDtoMapper.toDto(domain);

        assertEquals(AccessPurpose.RFID,
                dto.getFunctionalConfiguration().getAccess().iterator().next());
        assertEquals(2, dto.getSelectedEquipment().size());
        var selectedScanner = dto.getSelectedEquipment().stream()
                .filter(item -> item.getId() != null)
                .findFirst().orElseThrow();
        assertEquals(501L, selectedScanner.getId());
        assertEquals("Сканер штрихкода", selectedScanner.getName());
        assertEquals(2, selectedScanner.getQuantity());
        assertTrue(dto.getSelectedEquipment().stream().anyMatch(item -> item.getId() == null
                && item.getName().equals("Модель не выбрана")));
    }

    @Test
    void toDomain_shouldResolveOnlySelectedEquipmentIds() {
LCDTO dto = TestDataFactory.validLCDTO(10L);
        com.lb_calc_web.dto.EquipmentDTO selected = new com.lb_calc_web.dto.EquipmentDTO();
        selected.setId(502L);
        selected.setQuantity(2);
        selected.setFunctionalType(EquipmentFunctionalType.ACCESS);
        selected.setPurpose(AccessPurpose.RFID.name());
        selected.setCategory(EquipmentCategory.RFID_READER);
        selected.setName("RFID");
        selected.setDescription("");
        selected.setWidth(100);
        selected.setHeight(50);
        selected.setDepth(30);
        dto.setSelectedEquipment(List.of(selected));
        LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

        assertEquals(2, restored.getEquipment().values().stream().mapToInt(Integer::intValue).sum());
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
