package com.lb_calc_web.mapper.entity;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.EquipmentQuantityEmbeddable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class EquipmentEntityMapperTest {

    @Test
    void shouldResolveSelectedEquipmentToJpaReferences() {
        Equipment first = new Equipment(
                17L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID", "", 120, 45, 30);
        Equipment second = new Equipment(
                18L, EquipmentFunctionalType.ACCESS, AccessPurpose.BAR_CODE,
                EquipmentCategory.BAR_READER, "Клавиатура", "", 120, 45, 30);
        Map<Long, EquipmentEntity> resolved = new LinkedHashMap<>();

        Map<Long, EquipmentEntity> references = EquipmentEntityMapper.toEntityReferences(
                List.of(first, second),
                id -> resolved.computeIfAbsent(id, ignored -> EquipmentEntity.create())
        );

        assertEquals(List.of(17L, 18L), List.copyOf(references.keySet()));
        assertSame(resolved.get(17L), references.get(17L));
        assertSame(resolved.get(18L), references.get(18L));
    }

    @Test
    void shouldMapEquipmentQuantityPositionsInBothDirections() {
        Equipment domain = new Equipment(
                19L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID", "", 120, 45, 30);
        EquipmentEntity entity = EquipmentEntityMapper.toEntity(domain);

        Set<EquipmentQuantityEmbeddable> positions = Set.of(
                new EquipmentQuantityEmbeddable(entity, 2));
        Map<Equipment, Integer> restored =
                EquipmentEntityMapper.toDomainQuantities(positions);

        assertEquals(1, restored.size());
        assertEquals(2, restored.values().iterator().next());
        assertEquals("RFID", restored.keySet().iterator().next().getName());

        Set<EquipmentQuantityEmbeddable> savedPositions =
                EquipmentEntityMapper.toEntityQuantities(
                        Map.of(domain, 3), Map.of(19L, entity));

        assertEquals(1, savedPositions.size());
        EquipmentQuantityEmbeddable savedPosition = savedPositions.iterator().next();
        assertSame(entity, savedPosition.getEquipment());
        assertEquals(3, savedPosition.getQuantity());
    }

    @Test
    void shouldMapPhysicalEquipmentToEntityAndBack() {
        Equipment domain = new Equipment(
                17L,
                EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID,
                EquipmentCategory.RFID_READER,
                "RFID-считыватель",
                "Считыватель для контроля доступа",
                120,
                45,
                30
        );

        EquipmentEntity entity = EquipmentEntityMapper.toEntity(domain);
        entity.setDefaultModel(true);
        Equipment restored = EquipmentEntityMapper.toDomain(entity);

        assertEquals(domain.getName(), restored.getName());
        assertEquals(domain.getDescription(), restored.getDescription());
        assertEquals(domain.getFunctionalType(), restored.getFunctionalType());
        assertEquals(domain.getPurpose(), restored.getPurpose());
        assertEquals(domain.getCategory(), restored.getCategory());
        assertEquals(domain.getWidth(), restored.getWidth());
        assertEquals(domain.getHeight(), restored.getHeight());
        assertEquals(domain.getDepth(), restored.getDepth());
        assertEquals(true, restored.isDefaultModel());
    }
}
