package com.lb_calc_web.mapper.entity;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModuleEntityMapperTest {

    private static EquipmentEntity unresolvedEquipment(com.lb_calc_web.domain.equipment.Equipment equipment) {
        throw new AssertionError("В этом тесте не ожидается разрешение оборудования");
    }

    private static ModuleEntity toEntity(com.lb_calc_web.domain.model.Module module) {
        if (module instanceof LBC lbc) {
            return LBCEntityMapper.toEntity(lbc, ModuleEntityMapperTest::unresolvedEquipment);
        }
        if (module instanceof LB lb) {
            return LBEntityMapper.toEntity(lb);
        }
        if (module instanceof LC lc) {
            return LCEntityMapper.toEntity(lc, ModuleEntityMapperTest::unresolvedEquipment);
        }
        throw new IllegalArgumentException("Неподдерживаемый тип модуля");
    }

    private static com.lb_calc_web.domain.model.Module toDomain(ModuleEntity entity) {
        return ModuleEntityMapper.toDomain(
                entity,
                TestDataFactory.createSizeBounds()
        );
    }

    @Test
    void toDomain_shouldPreserveStoredLcText() {
        var expected = TestDataFactory.validLC(null);
        LCEntity entity = (LCEntity) toEntity(expected);
        entity.setName("Устаревшее наименование");
        entity.setDescription("Устаревшее описание");

        var restored = toDomain(entity);

        assertEquals("Устаревшее наименование", restored.getName());
        assertEquals("Устаревшее описание", restored.getDescription());
    }

    @Test
    void toDomain_shouldPreserveStoredLbcTextAndRecalculateCellDimensions() {
        var expected = TestDataFactory.validLBC(null);
        LBCEntity entity = (LBCEntity) toEntity(expected);
        entity.setName("Устаревшее наименование");
        entity.setDescription("Устаревшее описание");
        entity.setHeightCell(entity.getHeightCell() + 1);
        entity.setWidthCell(entity.getWidthCell() + 1);
        entity.setDepthCell(entity.getDepthCell() + 1);

        var restored = toDomain(entity);

        assertEquals("Устаревшее наименование", restored.getName());
        assertEquals("Устаревшее описание", restored.getDescription());
        assertEquals(expected.getCellHeight(), ((com.lb_calc_web.domain.model.LBC) restored).getCellHeight());
        assertEquals(expected.getCellWidth(), ((com.lb_calc_web.domain.model.LBC) restored).getCellWidth());
        assertEquals(expected.getCellDepth(), ((com.lb_calc_web.domain.model.LBC) restored).getCellDepth());
    }

    @Test
    void toDomain_shouldPreserveStoredLbTextAndRecalculateCellDimensions() {
        var expected = TestDataFactory.validLB(null);
        LBEntity entity = (LBEntity) toEntity(expected);
        entity.setName("Устаревшее наименование");
        entity.setDescription("Устаревшее описание");
        entity.setHeightCell(entity.getHeightCell() + 1);
        entity.setWidthCell(entity.getWidthCell() + 1);
        entity.setDepthCell(entity.getDepthCell() + 1);

        var restored = toDomain(entity);

        assertEquals("Устаревшее наименование", restored.getName());
        assertEquals("Устаревшее описание", restored.getDescription());
        assertEquals(expected.getCellHeight(), ((com.lb_calc_web.domain.model.LB) restored).getCellHeight());
        assertEquals(expected.getCellWidth(), ((com.lb_calc_web.domain.model.LB) restored).getCellWidth());
        assertEquals(expected.getCellDepth(), ((com.lb_calc_web.domain.model.LB) restored).getCellDepth());
    }

    @Test
    void storageEntity_shouldRejectInvalidRequiredFields() {
        LBEntity entity = new LBEntity();
        assertThrows(NullPointerException.class, () -> entity.setType(null));
        entity.setType(com.lb_calc_web.domain.attributes.TypeLb.TYPE1);
        assertEquals(com.lb_calc_web.domain.attributes.TypeLb.TYPE1, entity.getType());
        assertThrows(NullPointerException.class, () -> entity.setDirectionDoorOpening(null));
        assertThrows(IllegalArgumentException.class, () -> entity.setCountCells(21));
        assertThrows(IllegalArgumentException.class, () -> entity.setCountCells(-1));
    }

    @Test
    void moduleEntity_shouldRejectMissingColors() {
        ModuleEntity entity = new LBEntity();
        assertThrows(NullPointerException.class, () -> entity.setColorBody(null));
        assertThrows(NullPointerException.class, () -> entity.setColorDoor(null));
    }

    @Test
    void toDomain_shouldReturnNullForNullEntity() {
        assertNull(toDomain(null));
    }

    @Test
    void roundTrip_shouldPreserveConcreteModuleTypeAndConfiguration() {
        com.lb_calc_web.domain.model.Module[] modules = {
                TestDataFactory.validLB(null),
                TestDataFactory.validLC(null),
                TestDataFactory.validLBC(null)
        };
        for (var module : modules) {
            ModuleEntity entity = toEntity(module);
            var restored = toDomain(entity);
            assertEquals(module.getClass(), restored.getClass());
            assertEquals(module, restored);
        }
    }
}
