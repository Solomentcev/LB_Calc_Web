package com.lb_calc_web.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Проверяет каскадную Bean Validation вложенных REST DTO. */
class RestDtoValidationTest {

  private static Validator validator;
  private static ValidatorFactory validatorFactory;

  @BeforeAll
  static void setUp() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void tearDown() {
    validatorFactory.close();
  }

  @Test
  void lc_shouldValidateSelectedEquipment() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setWidth(-1);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error -> error.getPropertyPath().toString().equals("selectedEquipment[0].width")));
  }

  @Test
  void als_shouldValidateNestedControlModuleEquipment() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setWidth(-1);

    LCDTO lc = new LCDTO();
    lc.setSelectedEquipment(List.of(equipment));

    ALSDTO dto = new ALSDTO();
    dto.setLC(lc);

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error ->
                    error.getPropertyPath().toString().equals("lc.selectedEquipment[0].width")));
  }

  @Test
  void project_shouldValidateNestedAlsControlModuleEquipment() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setWidth(-1);

    LCDTO lc = new LCDTO();
    lc.setSelectedEquipment(List.of(equipment));

    ALSDTO als = new ALSDTO();
    als.setLC(lc);

    ProjectDTO project = new ProjectDTO();
    project.setAlsList(List.of(als));

    assertTrue(
        validator.validate(project).stream()
            .anyMatch(
                error ->
                    error
                        .getPropertyPath()
                        .toString()
                        .equals("alsList[0].lc.selectedEquipment[0].width")));
  }

  @Test
  void als_shouldRequireExactlyOneControlModule() {
    ALSDTO dto = new ALSDTO();

    assertTrue(hasControlModuleValidationError(dto));

    dto.setLC(new LCDTO());
    assertFalse(hasControlModuleValidationError(dto));

    dto.setLBC(new LBCDTO());
    assertTrue(hasControlModuleValidationError(dto));
  }

  private boolean hasControlModuleValidationError(ALSDTO dto) {
    return validator.validate(dto).stream()
        .anyMatch(
            error ->
                error.getPropertyPath().toString().equals("controlModuleSpecifiedExactlyOnce"));
  }

  @Test
  void als_shouldValidateModuleOrderReferencesBeforeMapping() {
    ALSDTO dto = com.lb_calc_web.TestDataFactory.validALSDTO(31L);
    dto.setModuleOrder(
        List.of(
            new ALSModuleOrderDTO("LB", 0),
            new ALSModuleOrderDTO("LC", 0),
            new ALSModuleOrderDTO("LB", 0)));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("moduleOrderValid")));
  }

  @Test
  void als_shouldRejectControlModuleWithoutRequiredStorageModule() {
    ALSDTO dto = new ALSDTO();
    dto.setLC(new LCDTO());

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("moduleOrderValid")));
  }

  @Test
  void als_shouldRejectNonPositiveGeometry() {
    ALSDTO dto = new ALSDTO();
    dto.setHeight(0);
    assertInvalid(dto, "height");
  }

  @Test
  void lc_shouldRejectNonPositiveGeometry() {
    LCDTO dto = new LCDTO();
    dto.setHeight(-1);
    assertInvalid(dto, "height");
  }

  @Test
  void lb_shouldRejectNonPositiveGeometry() {
    LBDTO dto = new LBDTO();
    dto.setDoorThickness(0);
    assertInvalid(dto, "doorThickness");
  }

  @Test
  void lbc_shouldRejectNonPositiveGeometry() {
    LBCDTO dto = new LBCDTO();
    dto.setCountCells(0);
    assertInvalid(dto, "countCells");
  }


  @Test
  void equipmentSelection_shouldAllowMissingCatalogPresentationFields() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("RFID");
    equipment.setQuantity(2);

    LCDTO dto = new LCDTO();
    dto.setHeight(1940);
    dto.setWidth(500);
    dto.setDepth(500);
    dto.setUpperFrame(50);
    dto.setBottomFrame(50);
    dto.setColorBody("Blue");
    dto.setColorDoor("White");
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .noneMatch(
                error ->
                    error.getPropertyPath().toString().equals("selectedEquipment[0].category")
                        || error.getPropertyPath().toString().equals("selectedEquipment[0].name")));
  }


  @Test
  void lbcEquipmentSelection_shouldAllowMissingCatalogPresentationFields() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("RFID");
    equipment.setQuantity(2);

    LBCDTO dto = new LBCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .noneMatch(
                error ->
                    error.getPropertyPath().toString().equals("selectedEquipment[0].category")
                        || error.getPropertyPath().toString().equals("selectedEquipment[0].name")));
  }

  @Test
  void equipmentSelection_shouldStillRequireFunctionalTypeAndPurpose() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setQuantity(2);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    var properties =
        validator.validate(dto).stream()
            .map(error -> error.getPropertyPath().toString())
            .toList();

    assertTrue(properties.contains("selectedEquipment[0].functionalType"));
    assertTrue(properties.contains("selectedEquipment[0].purpose"));
  }


  @Test
  void equipmentSelection_shouldRejectPurposeOutsideFunctionalType() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("INCH_10");
    equipment.setQuantity(1);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error ->
                    error
                        .getPropertyPath()
                        .toString()
                        .equals("selectedEquipment[0].purposeValid")));
  }

  @Test
  void equipmentSelection_shouldRejectPurposeWithoutPhysicalEquipmentCategory() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(503L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("PIN");
    equipment.setQuantity(1);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error ->
                    error
                        .getPropertyPath()
                        .toString()
                        .equals("selectedEquipment[0].purposeValid")));
  }

  @Test
  void equipmentSelection_shouldRejectIncompatibleCategory() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("RFID");
    equipment.setCategory(com.lb_calc_web.domain.equipment.EquipmentCategory.PAYMENT_TERMINAL);
    equipment.setQuantity(1);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error ->
                    error
                        .getPropertyPath()
                        .toString()
                        .equals("selectedEquipment[0].categoryCompatible")));
  }

  @Test
  void equipmentSelection_shouldValidateOptionalNameLengthWhenProvided() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("RFID");
    equipment.setQuantity(2);
    equipment.setName("x".repeat(256));

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error -> error.getPropertyPath().toString().equals("selectedEquipment[0].name")));
  }

  @Test
  void equipmentSelection_shouldRequirePositiveIdWhenProvided() {
    EquipmentDTO equipment = new EquipmentDTO();
    equipment.setId(-502L);
    equipment.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    equipment.setPurpose("RFID");
    equipment.setQuantity(1);

    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(List.of(equipment));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error -> error.getPropertyPath().toString().equals("selectedEquipment[0].id")));
  }

  @Test
  void equipmentSelection_shouldRequireQuantityOnlyWhenModelIsSelected() {
    EquipmentDTO selected = new EquipmentDTO();
    selected.setId(502L);
    selected.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    selected.setPurpose("RFID");

    EquipmentDTO placeholder = new EquipmentDTO();
    placeholder.setFunctionalType(com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS);
    placeholder.setPurpose("RFID");

    LCDTO selectedDto = new LCDTO();
    selectedDto.setSelectedEquipment(List.of(selected));
    LCDTO placeholderDto = new LCDTO();
    placeholderDto.setSelectedEquipment(List.of(placeholder));

    assertTrue(
        validator.validate(selectedDto).stream()
            .anyMatch(
                error -> error.getMessage().equals("Для выбранной модели укажите количество")));
    assertTrue(
        validator.validate(placeholderDto).stream()
            .noneMatch(
                error -> error.getMessage().equals("Для выбранной модели укажите количество")));
  }

  @Test
  void equipmentSelection_shouldRejectNullElements() {
    LCDTO dto = new LCDTO();
    dto.setSelectedEquipment(java.util.Arrays.asList((EquipmentDTO) null));

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(
                error -> error.getPropertyPath().toString().contains("selectedEquipment[0]")));
  }

  @Test
  void passwordConfirmation_shouldBeValidatedInRequestDtos() {
    RegistrationDTO registration = new RegistrationDTO();
    registration.setPassword("first-password");
    registration.setConfirmPassword("second-password");

    CreateEmployeeDTO employee = new CreateEmployeeDTO();
    employee.setPassword("first-password");
    employee.setConfirmPassword("second-password");

    ChangePasswordDTO changePassword = new ChangePasswordDTO();
    changePassword.setPassword("first-password");
    changePassword.setConfirmPassword("second-password");

    assertTrue(hasPasswordConfirmationError(registration));
    assertTrue(hasPasswordConfirmationError(employee));
    assertTrue(hasPasswordConfirmationError(changePassword));
  }

  private boolean hasPasswordConfirmationError(Object dto) {
    return validator.validate(dto).stream()
        .anyMatch(error -> error.getMessage().equals("Пароли не совпадают"));
  }

  @Test
  void equipmentCatalog_shouldRequireCategoryAndName() {
    EquipmentDTO dto = new EquipmentDTO();

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("category")));
    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("name")));
  }

  @Test
  void registration_shouldReturnSingleLocalizedViolationForMissingFields() {
    RegistrationDTO dto = new RegistrationDTO();
    var violations = validator.validate(dto);

    var firstNameViolations =
        violations.stream()
            .filter(error -> error.getPropertyPath().toString().equals("firstName"))
            .toList();
    assertEquals(1, firstNameViolations.size());
    assertEquals("Укажите имя", firstNameViolations.get(0).getMessage());

    var emailViolations =
        violations.stream()
            .filter(error -> error.getPropertyPath().toString().equals("email"))
            .toList();
    assertEquals(1, emailViolations.size());
    assertEquals("Укажите адрес электронной почты", emailViolations.get(0).getMessage());
  }

  @Test
  void project_shouldRequireNameAndCompany() {
    ProjectDTO dto = new ProjectDTO();

    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("name")));
    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("company")));
  }

  @Test
  void alsModuleOrder_shouldRejectUnknownModuleTypeAndNegativeIndex() {
    ALSModuleOrderDTO order = new ALSModuleOrderDTO("UNKNOWN", -1);

    assertTrue(
        validator.validate(order).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("type")));
    assertTrue(
        validator.validate(order).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals("index")));

    ALSModuleOrderDTO missingIndex = new ALSModuleOrderDTO();
    missingIndex.setType("LB");
    var indexViolations =
        validator.validate(missingIndex).stream()
            .filter(error -> error.getPropertyPath().toString().equals("index"))
            .toList();
    assertEquals(1, indexViolations.size());
    assertEquals("Укажите индекс модуля", indexViolations.get(0).getMessage());
  }

  @Test
  void project_shouldCascadeGeometryValidationToStorageModules() {
    LBDTO lb = new LBDTO();
    lb.setWidth(0);
    ALSDTO als = new ALSDTO();
    als.setLbList(List.of(lb));
    ProjectDTO project = new ProjectDTO();
    project.setAlsList(List.of(als));

    assertTrue(
        validator.validate(project).stream()
            .anyMatch(
                error -> error.getPropertyPath().toString().equals("alsList[0].lbList[0].width")));
  }

  private static void assertInvalid(Object dto, String property) {
    assertTrue(
        validator.validate(dto).stream()
            .anyMatch(error -> error.getPropertyPath().toString().equals(property)));
  }
}
