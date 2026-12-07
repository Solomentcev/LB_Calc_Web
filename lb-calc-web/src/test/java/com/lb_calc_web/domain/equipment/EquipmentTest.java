package com.lb_calc_web.domain.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EquipmentTest {

  @Test
  void constructor_shouldKeepDomainCharacteristics() {
    Equipment equipment =
        new Equipment(
            1L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Сканер штрихкода",
            "",
            0,
            0,
            0);

    assertEquals(1L, equipment.getId());
    assertEquals(EquipmentFunctionalType.ACCESS, equipment.getFunctionalType());
    assertEquals(AccessPurpose.BAR_CODE, equipment.getPurpose());
    assertEquals(EquipmentCategory.BAR_READER, equipment.getCategory());
  }

  @Test
  void constructor_shouldAllowUnpersistedModelWithoutId() {
    Equipment equipment =
        new Equipment(
            null,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            255,
            174,
            30);

    assertNull(equipment.getId());
  }

  @Test
  void constructor_shouldRejectPurposeFromAnotherFunctionalType() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Equipment(
                1L,
                EquipmentFunctionalType.DISPLAY,
                AccessPurpose.BAR_CODE,
                EquipmentCategory.DISPLAY,
                "Дисплей",
                "",
                300,
                174,
                30));
  }

  @Test
  void constructor_shouldRejectPurposeIncompatibleWithCategory() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Equipment(
                1L,
                EquipmentFunctionalType.ACCESS,
                AccessPurpose.BAR_CODE,
                EquipmentCategory.RFID_READER,
                "RFID-считыватель",
                "",
                0,
                0,
                0));
  }

  @Test
  void displayCategory_shouldRejectAbsenceAsPhysicalEquipment() {
    assertFalse(EquipmentCategory.DISPLAY.supports(DisplayPurpose.NONE));
    assertTrue(EquipmentCategory.DISPLAY.supports(DisplayPurpose.INCH_10));
  }

  @Test
  void systemEquipment_shouldAcceptOnlyMatchingSystemPurpose() {
    Equipment computer =
        new Equipment(
            1L,
            EquipmentFunctionalType.SYSTEM,
            SystemPurpose.COMPUTER,
            EquipmentCategory.COMPUTER,
            "Промышленный компьютер",
            "",
            0,
            0,
            0);

    assertEquals(EquipmentFunctionalType.SYSTEM, computer.getFunctionalType());
    assertEquals(SystemPurpose.COMPUTER, computer.getPurpose());
    assertTrue(EquipmentCategory.COMPUTER.supports(SystemPurpose.COMPUTER));
    assertFalse(EquipmentCategory.COMPUTER.supports(SystemPurpose.POWER_SUPPLY));
  }

  @Test
  void functionalType_shouldExposeAndParseItsPurposeEnum() {
    assertEquals(SystemPurpose.class, EquipmentFunctionalType.SYSTEM.getPurposeType());
    assertTrue(EquipmentFunctionalType.SYSTEM.supports(SystemPurpose.BACKUP_POWER));
    assertFalse(EquipmentFunctionalType.ACCESS.supports(SystemPurpose.LOCK_CONTROL));
    assertEquals(
        SystemPurpose.BACKUP_POWER, EquipmentFunctionalType.SYSTEM.parsePurpose("BACKUP_POWER"));
    assertThrows(
        IllegalArgumentException.class,
        () -> EquipmentFunctionalType.ACCESS.parsePurpose("BACKUP_POWER"));
  }

  @Test
  void category_shouldDeclareAllowedPurposesWithoutSwitch() {
    assertTrue(EquipmentCategory.BAR_READER.supports(AccessPurpose.BAR_CODE));
    assertTrue(EquipmentCategory.BAR_READER.supports(AccessPurpose.QR_CODE));
    assertFalse(EquipmentCategory.BAR_READER.supports(AccessPurpose.RFID));
    assertTrue(EquipmentCategory.PAYMENT_TERMINAL.supports(PaymentPurpose.CARDS_AND_CASH));
    assertFalse(EquipmentCategory.PAYMENT_TERMINAL.supports(PaymentPurpose.CASH));
  }

  @Test
  void transientModels_shouldNotBeEqual() {
    Equipment first =
        new Equipment(
            null,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID 1",
            "",
            0,
            0,
            0);
    Equipment second =
        new Equipment(
            null,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID 1",
            "",
            0,
            0,
            0);

    assertNotEquals(first, second);
  }
}
