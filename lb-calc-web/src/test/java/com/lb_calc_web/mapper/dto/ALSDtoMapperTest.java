package com.lb_calc_web.mapper.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ALSModuleOrderDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.LBDTO;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;







class ALSDtoMapperTest {

  @Test
  void toDomain_shouldApplyAlsFunctionalConfigurationToControlModule() {
    final ALSDTO dto = TestDataFactory.validALSDTO(7L);
    FunctionalConfigurationDTO functional =
        new FunctionalConfigurationDTO();
    functional.setDisplay(DisplayPurpose.INCH_17);
    functional.setAccess(
        Set.of(
            AccessPurpose.RFID,
            AccessPurpose.QR_CODE));
    functional.setPayment(PaymentPurpose.CARDS_AND_CASH);
    functional.setPrinter(PrinterPurpose.PRESENT);
    dto.setFunctionalConfiguration(functional);

    ALS restored = TestDataFactory.restoreALS(dto);

    assertEquals(
        new FunctionalConfiguration(
            functional.getDisplay(),
            functional.getAccess(),
            functional.getPayment(),
            functional.getPrinter()),
        restored.getFunctionalConfiguration());
    assertEquals(
        restored.getFunctionalConfiguration(),
        restored.getControlModule().getControlConfiguration().getFunctionalConfiguration());
  }

  @Test
  void toDtoAndBack_shouldPreserveLbOccurrenceIdsSeparatelyFromCatalogIds() {
    ALSDTO source = TestDataFactory.validALSDTO(91L);
    source.getLbList().get(0).setInstanceId(801L);
    source.getLbList().get(1).setInstanceId(802L);

    ALS restored = TestDataFactory.restoreALS(source);
    List<LB> modules =
        restored.getStorageModules().stream()
            .filter(LB.class::isInstance)
            .map(LB.class::cast)
            .toList();

    assertEquals(List.of(801L, 802L), modules.stream().map(LB::getInstanceId).toList());

    ALSDTO mapped = ALSDtoMapper.toDto(restored);
    assertEquals(
        List.of(801L, 802L),
        mapped.getLbList().stream().map(LBDTO::getInstanceId).toList());
    assertEquals(source.getLbList().get(0).getId(), mapped.getLbList().get(0).getId());
    assertEquals(source.getLbList().get(1).getId(), mapped.getLbList().get(1).getId());
  }

  @Test
  void toDtoAndBack_shouldPreservePhysicalOrderForMoreThanThreeModules() {
    ALS source = TestDataFactory.validALS(1L);
    source.addStorageModule(TestDataFactory.validLB(301L));
    source.addStorageModule(TestDataFactory.validLB(302L));
    source.addStorageModule(TestDataFactory.validLB(303L));

    ALSDTO dto = ALSDtoMapper.toDto(source);

    assertEquals(
        List.of("LB", "LB", "LC", "LB", "LB", "LB"),
        dto.getModuleOrder().stream().map(ALSModuleOrderDTO::getType).toList());
    assertEquals(
        List.of(0, 1, 0, 2, 3, 4),
        dto.getModuleOrder().stream().map(ALSModuleOrderDTO::getIndex).toList());
    assertEquals(source, TestDataFactory.restoreALS(dto));
  }

  @Test
  void toDtoAndBack_shouldPreservePhysicalOrderForLbcWithMultipleStorageModules() {
    ALS source =
        new ALS(
            1940,
            500,
            50,
            50,
            TestDataFactory.validALS(5L).getColorBody(),
            TestDataFactory.validALS(5L).getColorDoor(),
            List.of(
                TestDataFactory.validLB(501L),
                TestDataFactory.validLB(502L),
                TestDataFactory.validLBC(503L),
                TestDataFactory.validLB(504L),
                TestDataFactory.validLB(505L)));

    ALSDTO dto = ALSDtoMapper.toDto(source);

    assertEquals("CENTER", dto.getPositionControlModule());
    assertEquals(
        List.of("LB", "LB", "LBC", "LB", "LB"),
        dto.getModuleOrder().stream().map(ALSModuleOrderDTO::getType).toList());
    assertEquals(source, TestDataFactory.restoreALS(dto));
  }

  @Test
  void toDomain_shouldSupportLegacyDtoWithoutModuleOrder() {
    ALSDTO dto = TestDataFactory.validALSDTO(2L);
    dto.setModuleOrder(null);

    ALS restored = TestDataFactory.restoreALS(dto);

    assertEquals(
        List.of("LB", "LC", "LB"),
        restored.getModules().stream().map(module -> module.getClass().getSimpleName()).toList());
  }

  @Test
  void dtoValidation_shouldRejectDuplicateModuleReferencesInOrder() {
    ALSDTO dto = TestDataFactory.validALSDTO(3L);
    dto.setModuleOrder(
        List.of(
            new ALSModuleOrderDTO("LB", 0),
            new ALSModuleOrderDTO("LC", 0),
            new ALSModuleOrderDTO("LB", 0)));

    assertTrue(hasModuleOrderValidationError(dto));
  }

  @Test
  void dtoValidation_shouldRejectMissingLbReferenceInOrder() {
    ALSDTO dto = TestDataFactory.validALSDTO(4L);
    dto.setModuleOrder(List.of(new ALSModuleOrderDTO("LB", 0), new ALSModuleOrderDTO("LC", 0)));

    assertTrue(hasModuleOrderValidationError(dto));
  }

  @Test
  void toDomain_shouldPlaceControlModuleAtLeftWhenLegacyDtoHasSingleLbAndNoPosition() {
    ALSDTO dto = TestDataFactory.validALSDTO(6L);
    dto.setLbList(List.of(dto.getLbList().get(0)));
    dto.setModuleOrder(null);
    dto.setPositionControlModule(null);

    ALS restored = TestDataFactory.restoreALS(dto);

    assertEquals(PositionControlModule.LEFT, restored.getPositionControlModule());
    assertEquals(
        List.of("LC", "LB"),
        restored.getModules().stream().map(module -> module.getClass().getSimpleName()).toList());
  }

  @Test
  void dtoValidation_shouldRejectAlsWithoutStorageModule() {
    ALSDTO dto = TestDataFactory.validALSDTO(8L);
    dto.setLbList(List.of());
    dto.setModuleOrder(null);
    dto.setPositionControlModule(null);

    assertTrue(hasModuleOrderValidationError(dto));
  }


  private boolean hasModuleOrderValidationError(ALSDTO dto) {
    try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
      Validator validator = factory.getValidator();
      return validator.validate(dto).stream()
          .anyMatch(error -> error.getPropertyPath().toString().equals("moduleOrderValid"));
    }
  }

}
