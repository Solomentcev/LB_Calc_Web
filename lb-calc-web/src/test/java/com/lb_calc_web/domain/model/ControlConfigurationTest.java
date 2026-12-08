package com.lb_calc_web.domain.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.EquipmentPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ControlConfigurationTest {

  private FunctionalConfiguration functionalConfiguration(
      DisplayPurpose display,
      Set<AccessPurpose> access,
      PaymentPurpose payment,
      PrinterPurpose printer) {
    return new FunctionalConfiguration(display, access, payment, printer);
  }

  @Test
  void resolver_shouldConvertFunctionalConfigurationToPhysicalEquipmentRequirements() {
    FunctionalConfigurationResolver resolver = new FunctionalConfigurationResolver();
    FunctionalConfiguration configuration =
        functionalConfiguration(
            DisplayPurpose.NONE,
            Set.of(AccessPurpose.PIN, AccessPurpose.RFID, AccessPurpose.QR_CODE),
            PaymentPurpose.CARDS_AND_CASH,
            PrinterPurpose.PRESENT);

    Map<EquipmentFunctionalType, Set<EquipmentPurpose>> requirements =
        resolver.resolveRequiredEquipment(configuration);

    assertEquals(Set.of(DisplayPurpose.INCH_10), requirements.get(EquipmentFunctionalType.DISPLAY));
    assertEquals(
        Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE),
        requirements.get(EquipmentFunctionalType.ACCESS));
    assertEquals(
        Set.of(PaymentPurpose.CARDS, PaymentPurpose.CASH),
        requirements.get(EquipmentFunctionalType.PAYMENT));
    assertEquals(Set.of(PrinterPurpose.PRESENT), requirements.get(EquipmentFunctionalType.PRINTER));
    assertFalse(requirements.get(EquipmentFunctionalType.ACCESS).contains(AccessPurpose.PIN));
  }

  @Test
  void resolver_shouldNotRequireDisplayWhenPinIsNotSelected() {
    FunctionalConfigurationResolver resolver = new FunctionalConfigurationResolver();
    FunctionalConfiguration configuration =
        functionalConfiguration(
            DisplayPurpose.NONE,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);

    assertFalse(
        resolver
            .resolveRequiredEquipment(configuration)
            .containsKey(EquipmentFunctionalType.DISPLAY));
  }

  @Test
  void shouldKeepFunctionalPurposesIndependentFromInstalledEquipment() {
    final FunctionalConfiguration functional =
        functionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE),
            PaymentPurpose.CARDS,
            PrinterPurpose.PRESENT);
    ControlConfiguration configuration = new ControlConfiguration(functional, Map.of());

    assertEquals(functional, configuration.getFunctionalConfiguration());
    assertEquals(
        Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE),
        configuration.getFunctionalConfiguration().getAccess());
    assertTrue(configuration.getEquipment().isEmpty());
  }

  @Test
  void constructor_shouldRemoveEquipmentThatDoesNotMatchFunctionalConfiguration() {
    Equipment obsoleteScanner =
        new Equipment(
            11L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Старый сканер",
            "",
            0,
            0,
            0);
    final FunctionalConfiguration functional =
        functionalConfiguration(
            DisplayPurpose.NONE,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);

    ControlConfiguration configuration =
        new ControlConfiguration(functional, Map.of(obsoleteScanner, 1));

    assertTrue(configuration.getEquipment().isEmpty());
    assertEquals(functional, configuration.getFunctionalConfiguration());
  }

  @Test
  void shouldNormalizeDisplayWhenPinIsEnabledWithoutDisplay() {
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.PIN),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of());

    assertEquals(DisplayPurpose.INCH_10, configuration.getFunctionalConfiguration().getDisplay());
    assertEquals(Set.of(AccessPurpose.PIN), configuration.getFunctionalConfiguration().getAccess());
    assertTrue(configuration.getEquipment().isEmpty());
  }

  @Test
  void shouldStoreEquipmentAndQuantity() {
    Equipment scanner =
        new Equipment(
            10L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Сканер",
            "",
            0,
            0,
            0);

    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.BAR_CODE),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(scanner, 2));

    assertEquals(2, configuration.getQuantity(scanner));
    assertEquals(Map.of(scanner, 2), configuration.getEquipment());
  }

  @Test
  void shouldRejectMoreThanOneDisplay() {
    Equipment first =
        new Equipment(
            1L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            0,
            0,
            0);
    Equipment second =
        new Equipment(
            2L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            EquipmentCategory.DISPLAY,
            "Дисплей 17",
            "",
            0,
            0,
            0);

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ControlConfiguration(
                functionalConfiguration(
                    DisplayPurpose.CUSTOM,
                    Set.of(AccessPurpose.PIN),
                    PaymentPurpose.NONE,
                    PrinterPurpose.ABSENT),
                Map.of(first, 1, second, 1)));
  }

  @Test
  void shouldReturnDefensiveEquipmentMap() {
    Equipment scanner =
        new Equipment(
            10L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Сканер",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.BAR_CODE),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(scanner, 1));

    assertThrows(
        UnsupportedOperationException.class, () -> configuration.getEquipment().put(scanner, 5));
  }

  @Test
  void shouldRemoveEquipmentThatNoLongerMatchesFunctionalConfiguration() {
    Equipment scanner =
        new Equipment(
            10L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Сканер",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.BAR_CODE),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(scanner, 2));

    FunctionalConfiguration updated =
        functionalConfiguration(
            DisplayPurpose.INCH_17,
            Set.of(AccessPurpose.PIN, AccessPurpose.RFID, AccessPurpose.QR_CODE),
            PaymentPurpose.CARDS_AND_CASH,
            PrinterPurpose.OTHER);
    configuration.setFunctionalConfiguration(updated);

    assertEquals(updated, configuration.getFunctionalConfiguration());
    assertTrue(configuration.getEquipment().isEmpty());
    assertEquals(
        Map.of(
            EquipmentFunctionalType.DISPLAY, Set.of(DisplayPurpose.INCH_17),
            EquipmentFunctionalType.ACCESS, Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE),
            EquipmentFunctionalType.PAYMENT, Set.of(PaymentPurpose.CARDS, PaymentPurpose.CASH),
            EquipmentFunctionalType.PRINTER, Set.of(PrinterPurpose.OTHER)),
        configuration.getRequiredEquipment());
  }

  @Test
  void shouldRejectIncompletePhysicalEquipmentConfiguration() {
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.INCH_10,
                Set.of(AccessPurpose.RFID),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of());

    assertThrows(IllegalStateException.class, configuration::validateEquipmentRequirements);
  }

  @Test
  void shouldRejectSeveralModelsForOneFunctionalRequirement() {
    Equipment first =
        new Equipment(
            51L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Считыватель 1",
            "",
            0,
            0,
            0);
    Equipment second =
        new Equipment(
            52L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Считыватель 2",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.RFID),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(first, 1, second, 1));

    assertThrows(IllegalStateException.class, configuration::validateEquipmentRequirements);
  }

  @Test
  void combinedPaymentEquipmentShouldSatisfyCardAndCashRequirements() {
    Equipment combinedPayment =
        new Equipment(
            41L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS_AND_CASH,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Комбинированный терминал",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(),
                PaymentPurpose.CARDS_AND_CASH,
                PrinterPurpose.ABSENT),
            Map.of(combinedPayment, 1));

    assertDoesNotThrow(configuration::validateEquipmentRequirements);
  }

  @Test
  void equipmentChanges_shouldResolveOnlyAffectedFunctionalAreas() {
    FunctionalConfiguration initial =
        functionalConfiguration(
            DisplayPurpose.CUSTOM,
            Set.of(AccessPurpose.PIN),
            PaymentPurpose.CASH,
            PrinterPurpose.OTHER);
    ControlConfiguration configuration = new ControlConfiguration(initial, Map.of());

    Equipment scanner =
        new Equipment(
            21L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Сканер",
            "",
            0,
            0,
            0);
    Equipment terminal =
        new Equipment(
            22L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Терминал",
            "",
            0,
            0,
            0);

    configuration.addEquipment(scanner, 1);
    configuration.addEquipment(terminal, 1);
    FunctionalConfiguration afterAdd = configuration.getFunctionalConfiguration();

    assertEquals(DisplayPurpose.CUSTOM, afterAdd.getDisplay());
    assertEquals(Set.of(AccessPurpose.PIN, AccessPurpose.BAR_CODE), afterAdd.getAccess());
    assertEquals(PaymentPurpose.CARDS, afterAdd.getPayment());
    assertEquals(PrinterPurpose.OTHER, afterAdd.getPrinter());

    configuration.removeEquipment(scanner);
    configuration.removeEquipment(terminal);
    FunctionalConfiguration afterRemove = configuration.getFunctionalConfiguration();

    assertEquals(DisplayPurpose.CUSTOM, afterRemove.getDisplay());
    assertEquals(Set.of(AccessPurpose.PIN), afterRemove.getAccess());
    assertEquals(PaymentPurpose.NONE, afterRemove.getPayment());
    assertEquals(PrinterPurpose.OTHER, afterRemove.getPrinter());
  }

  @Test
  void failedEquipmentChange_shouldNotPartiallyUpdateConfiguration() {
    Equipment first =
        new Equipment(
            31L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            0,
            0,
            0);
    Equipment second =
        new Equipment(
            32L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            EquipmentCategory.DISPLAY,
            "Дисплей 17",
            "",
            0,
            0,
            0);
    FunctionalConfiguration initial =
        functionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.CASH,
            PrinterPurpose.ABSENT);
    ControlConfiguration configuration = new ControlConfiguration(initial, Map.of(first, 1));

    assertThrows(IllegalArgumentException.class, () -> configuration.addEquipment(second, 1));
    assertEquals(Map.of(first, 1), configuration.getEquipment());
    assertEquals(initial, configuration.getFunctionalConfiguration());
  }

  @Test
  void prepareFunctionalEquipment_shouldPreserveSelectionAndFillMissingRequirementsFromDefaults() {
    Equipment selectedRfid =
        new Equipment(
            61L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Выбранный RFID",
            "",
            0,
            0,
            0);
    Equipment defaultDisplay =
        new Equipment(
            62L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей по умолчанию",
            "",
            0,
            0,
            0,
            true);
    Equipment defaultPayment =
        new Equipment(
            63L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS_AND_CASH,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Комбинированная оплата",
            "",
            0,
            0,
            0,
            true);

    final FunctionalConfiguration functional =
        functionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.CARDS_AND_CASH,
            PrinterPurpose.ABSENT);
    ControlConfiguration configuration =
        new ControlConfiguration(functional, Map.of(selectedRfid, 3));

    configuration.prepareFunctionalEquipment(
        null, java.util.List.of(selectedRfid, defaultDisplay, defaultPayment));

    assertEquals(
        Map.of(selectedRfid, 3, defaultDisplay, 1, defaultPayment, 1),
        configuration.getEquipment());
    assertDoesNotThrow(configuration::validateEquipmentRequirements);
  }

  @Test
  void prepareFunctionalEquipment_shouldRejectSelectedEquipmentMissingFromCatalog() {
    Equipment selected =
        new Equipment(
            8091L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Отсутствующий RFID",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.RFID),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(selected, 1));

    assertThrows(
        IllegalArgumentException.class,
        () -> configuration.prepareFunctionalEquipment(null, java.util.List.of()));
  }

  @Test
  void prepareFunctionalEquipment_shouldPreservePreviousAlternativeForMissingRequirement() {
    final FunctionalConfiguration functional =
        functionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);
    Equipment selectedRfid =
        new Equipment(
            81L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Выбранный RFID",
            "",
            0,
            0,
            0);
    Equipment alternativeDisplay =
        new Equipment(
            82L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Прежний альтернативный дисплей",
            "",
            0,
            0,
            0);
    Equipment defaultDisplay =
        new Equipment(
            83L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей по умолчанию",
            "",
            0,
            0,
            0,
            true);

    ControlConfiguration fallback =
        new ControlConfiguration(functional, Map.of(alternativeDisplay, 1, selectedRfid, 1));
    ControlConfiguration updated = new ControlConfiguration(functional, Map.of(selectedRfid, 1));

    updated.prepareFunctionalEquipment(
        fallback, java.util.List.of(selectedRfid, alternativeDisplay, defaultDisplay));

    assertEquals(Map.of(selectedRfid, 1, alternativeDisplay, 1), updated.getEquipment());
  }

  @Test
  void prepareFunctionalEquipment_shouldUseCombinedPaymentModelForSinglePaymentRequirement() {
    Equipment combinedPayment =
        new Equipment(
            71L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS_AND_CASH,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Комбинированный терминал",
            "",
            0,
            0,
            0,
            true);

    for (PaymentPurpose payment : java.util.List.of(PaymentPurpose.CARDS, PaymentPurpose.CASH)) {
      ControlConfiguration configuration =
          new ControlConfiguration(
              functionalConfiguration(
                  DisplayPurpose.NONE, Set.of(), payment, PrinterPurpose.ABSENT),
              Map.of());

      configuration.prepareFunctionalEquipment(null, java.util.List.of(combinedPayment));

      assertEquals(Map.of(combinedPayment, 1), configuration.getEquipment());
      assertDoesNotThrow(configuration::validateEquipmentRequirements);
    }
  }

  @Test
  void prepareFunctionalEquipment_shouldPreferExactDefaultModelOverCombinedDefaultModel() {
    Equipment combinedPayment =
        new Equipment(
            72L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS_AND_CASH,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Комбинированный терминал",
            "",
            0,
            0,
            0,
            true);
    Equipment cardsPayment =
        new Equipment(
            73L,
            EquipmentFunctionalType.PAYMENT,
            PaymentPurpose.CARDS,
            EquipmentCategory.PAYMENT_TERMINAL,
            "Терминал для карт",
            "",
            0,
            0,
            0,
            true);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE, Set.of(), PaymentPurpose.CARDS, PrinterPurpose.ABSENT),
            Map.of());

    configuration.prepareFunctionalEquipment(
        null, java.util.List.of(combinedPayment, cardsPayment));

    assertEquals(Map.of(cardsPayment, 1), configuration.getEquipment());
  }

  @Test
  void equalsAndHashCode_shouldCompareEquipmentAndQuantitiesWithoutMapOrder() {
    Equipment rfid =
        new Equipment(
            901L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            0,
            0,
            0);
    Equipment barcode =
        new Equipment(
            902L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Штрихкод",
            "",
            0,
            0,
            0);

    final Equipment sameRfid =
        new Equipment(
            901L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            0,
            0,
            0);
    Equipment sameBarcode =
        new Equipment(
            902L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Штрихкод",
            "",
            0,
            0,
            0);

    final FunctionalConfiguration functional =
        functionalConfiguration(
            DisplayPurpose.NONE,
            Set.of(AccessPurpose.RFID, AccessPurpose.BAR_CODE),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);
    Map<Equipment, Integer> firstEquipment = new LinkedHashMap<>();
    firstEquipment.put(rfid, 2);
    firstEquipment.put(barcode, 1);
    Map<Equipment, Integer> reorderedEquipment = new LinkedHashMap<>();
    reorderedEquipment.put(sameBarcode, 1);
    reorderedEquipment.put(sameRfid, 2);

    ControlConfiguration first = new ControlConfiguration(functional, firstEquipment);
    ControlConfiguration reordered = new ControlConfiguration(functional, reorderedEquipment);
    ControlConfiguration differentQuantity =
        new ControlConfiguration(functional, Map.of(sameRfid, 1, sameBarcode, 1));

    assertEquals(first, reordered);
    assertEquals(first.hashCode(), reordered.hashCode());
    assertNotEquals(first, differentQuantity);
  }

  @Test
  void resolver_shouldKeepPinDisplayDependencyWhenPhysicalDisplayIsRemoved() {
    FunctionalConfigurationResolver resolver = new FunctionalConfigurationResolver();
    Equipment display =
        new Equipment(
            91L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30);
    FunctionalConfiguration current =
        functionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.PIN),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);

    FunctionalConfiguration resolved = resolver.resolve(current, Map.of(display, 1), Map.of());

    assertEquals(DisplayPurpose.INCH_10, resolved.getDisplay());
    assertTrue(resolved.getAccess().contains(AccessPurpose.PIN));
  }

  @Test
  void prepareFunctionalEquipment_shouldRejectCatalogModelWithDifferentFunctionalPurpose() {
    Equipment selected =
        new Equipment(
            101L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "Выбранный RFID",
            "",
            0,
            0,
            0);
    Equipment catalogModel =
        new Equipment(
            101L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.BAR_CODE,
            EquipmentCategory.BAR_READER,
            "Модель штрихкода из каталога",
            "",
            0,
            0,
            0);
    ControlConfiguration configuration =
        new ControlConfiguration(
            functionalConfiguration(
                DisplayPurpose.NONE,
                Set.of(AccessPurpose.RFID),
                PaymentPurpose.NONE,
                PrinterPurpose.ABSENT),
            Map.of(selected, 1));

    assertThrows(
        IllegalArgumentException.class,
        () -> configuration.prepareFunctionalEquipment(null, java.util.List.of(catalogModel)));
  }

}
