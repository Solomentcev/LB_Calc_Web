package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.junit.jupiter.api.Test;




/** Проверяет операции каталога физических моделей оборудования. */
class EquipmentServiceTest {

  @Test
  void findByIdAndDelete_shouldRejectInvalidIdsBeforeRepositoryAccess() {
    EquipmentRepository repository = mock(EquipmentRepository.class);
    EquipmentService service = new EquipmentService(repository);

    assertThrows(NoSuchElementException.class, () -> service.findById(null));
    assertThrows(NoSuchElementException.class, () -> service.findById(0L));
    assertThrows(NoSuchElementException.class, () -> service.findById(-1L));
    assertThrows(NoSuchElementException.class, () -> service.delete(null));
    assertThrows(NoSuchElementException.class, () -> service.delete(0L));
    assertThrows(NoSuchElementException.class, () -> service.delete(-1L));

    verifyNoInteractions(repository);
  }

  @Test
  void findAll_shouldExposeDefaultModelMetadata() throws Exception {
    EquipmentEntity display =
        equipment(
            801L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10.name(),
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            true);
    EquipmentEntity rfid =
        equipment(
            802L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID.name(),
            EquipmentCategory.RFID_READER,
            "RFID",
            false);

    EquipmentRepository repository = mock(EquipmentRepository.class);
    when(repository.findAll()).thenReturn(List.of(display, rfid));
    EquipmentService service = new EquipmentService(repository);

    List<Equipment> catalog = service.findAll();

    assertEquals(2, catalog.size());
    assertTrue(
        catalog.stream()
            .filter(model -> model.getId().equals(801L))
            .findFirst()
            .orElseThrow()
            .isDefaultModel());
    assertFalse(
        catalog.stream()
            .filter(model -> model.getId().equals(802L))
            .findFirst()
            .orElseThrow()
            .isDefaultModel());
    verify(repository).findAll();
  }

  @Test
  void prepareFunctionalEquipment_shouldSelectDefaultModelsForRequirements() throws Exception {
    EquipmentEntity displayEntity =
        equipment(
            811L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10.name(),
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            true);
    EquipmentEntity rfidEntity =
        equipment(
            812L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID.name(),
            EquipmentCategory.RFID_READER,
            "RFID",
            true);
    Equipment display = EquipmentEntityMapper.toDomain(displayEntity);
    Equipment rfid = EquipmentEntityMapper.toDomain(rfidEntity);

    ControlConfiguration configuration =
        new ControlConfiguration(
            new FunctionalConfiguration(
                DisplayPurpose.INCH_10,
                Set.of(AccessPurpose.RFID),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of());

    configuration.prepareFunctionalEquipment(null, List.of(display, rfid));

    assertEquals(Map.of(display, 1, rfid, 1), configuration.getEquipment());
  }

  private EquipmentEntity equipment(
      long id,
      EquipmentFunctionalType type,
      String purpose,
      EquipmentCategory category,
      String name,
      boolean defaultModel)
      throws Exception {
    EquipmentEntity entity = EquipmentEntity.create();
    entity.setFunctionalType(type);
    entity.setPurpose(purpose);
    entity.setCategory(category);
    entity.setName(name);
    entity.setDescription("");
    entity.setWidth(100);
    entity.setHeight(100);
    entity.setDepth(50);
    entity.setDefaultModel(defaultModel);
    Field idField = EquipmentEntity.class.getDeclaredField("id");
    idField.setAccessible(true);
    idField.set(entity, id);
    return entity;
  }
}
