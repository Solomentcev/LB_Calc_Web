package com.lb_calc_web.mapper.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;
import java.util.Map;
import org.junit.jupiter.api.Test;




class ModuleEntityMapperTest {

  private static ModuleEntity toEntity(Module module) {
    return ModuleEntityMapper.toEntity(module, Map.of());
  }

  private static Module toDomain(ModuleEntity entity) {
    return ModuleEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());
  }

  @Test
  void toEntity_shouldCreateLBEntity() {
    var domain = TestDataFactory.validLB(null);
    ModuleEntity entity = toEntity(domain);
    assertInstanceOf(LBEntity.class, entity);
    assertEquals(domain, toDomain(entity));
  }

  @Test
  void toEntity_shouldCreateLCEntity() {
    var domain = TestDataFactory.validLC(null);
    ModuleEntity entity = toEntity(domain);
    assertInstanceOf(LCEntity.class, entity);
    assertEquals(domain, toDomain(entity));
  }

  @Test
  void toEntity_shouldCreateLBCEntity() {
    var domain = TestDataFactory.validLBC(null);
    ModuleEntity entity = toEntity(domain);
    assertInstanceOf(LBCEntity.class, entity);
    assertEquals(domain, toDomain(entity));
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
    assertEquals(
        expected.getCellHeight(), ((LBC) restored).getCellHeight());
    assertEquals(
        expected.getCellWidth(), ((LBC) restored).getCellWidth());
    assertEquals(
        expected.getCellDepth(), ((LBC) restored).getCellDepth());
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
    assertEquals(
        expected.getCellHeight(), ((LB) restored).getCellHeight());
    assertEquals(
        expected.getCellWidth(), ((LB) restored).getCellWidth());
    assertEquals(
        expected.getCellDepth(), ((LB) restored).getCellDepth());
  }

  @Test
  void storageEntity_shouldRejectInvalidRequiredFields() {
    LBEntity entity = new LBEntity();
    assertThrows(NullPointerException.class, () -> entity.setType(null));
    entity.setType(TypeLb.TYPE1);
    assertEquals(TypeLb.TYPE1, entity.getType());
    assertThrows(NullPointerException.class, () -> entity.setDirectionDoorOpening(null));
    entity.setCountCells(21);
    assertEquals(21, entity.getCountCells());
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
  void toEntity_shouldRejectNullDomain() {
    assertThrows(
        NullPointerException.class, () -> ModuleEntityMapper.toEntity(null, Map.of()));
  }

  @Test
  void roundTrip_shouldPreserveConcreteModuleTypeAndConfiguration() {
    Module[] modules = {
      TestDataFactory.validLB(null), TestDataFactory.validLC(null), TestDataFactory.validLBC(null)
    };
    for (var module : modules) {
      ModuleEntity entity = toEntity(module);
      var restored = toDomain(entity);
      assertEquals(module.getClass(), restored.getClass());
      assertEquals(module, restored);
    }
  }
}
