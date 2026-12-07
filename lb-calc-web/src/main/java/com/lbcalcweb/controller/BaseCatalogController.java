package com.lbcalcweb.controller;

import com.lbcalcweb.domain.attributes.Colors;
import com.lbcalcweb.domain.attributes.DirectionDoorOpening;
import com.lbcalcweb.domain.attributes.PositionControlModule;
import com.lbcalcweb.domain.attributes.TypeLb;
import com.lbcalcweb.domain.equipment.AccessPurpose;
import com.lbcalcweb.domain.equipment.DisplayPurpose;
import com.lbcalcweb.domain.equipment.Equipment;
import com.lbcalcweb.domain.equipment.PaymentPurpose;
import com.lbcalcweb.domain.equipment.PrinterPurpose;
import com.lbcalcweb.mapper.dto.EquipmentDtoMapper;
import com.lbcalcweb.service.EquipmentService;
import java.util.Arrays;
import java.util.List;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Общие справочные значения для серверных представлений. */
public abstract class BaseCatalogController {

  /** Возвращает допустимые функциональные назначения дисплея. */
  @ModelAttribute("displayPurposes")
  public List<DisplayPurpose> displayPurposes() {
    return List.of(DisplayPurpose.values());
  }

  /** Возвращает допустимые способы доступа. */
  @ModelAttribute("accessPurposes")
  public List<AccessPurpose> accessPurposes() {
    return List.of(AccessPurpose.values());
  }

  /** Возвращает допустимые назначения оплаты. */
  @ModelAttribute("paymentPurposes")
  public List<PaymentPurpose> paymentPurposes() {
    return List.of(PaymentPurpose.values());
  }

  /** Возвращает допустимые назначения печати. */
  @ModelAttribute("printerPurposes")
  public List<PrinterPurpose> printerPurposes() {
    return List.of(PrinterPurpose.values());
  }

  /** Возвращает справочник цветов для выбора в формах каталога. */
  @ModelAttribute("colorsList")
  public List<Colors> colorsList() {
    return List.of(Colors.values());
  }

  /** Возвращает допустимые положения управляющего модуля. */
  @ModelAttribute("positionControlModuleList")
  public List<PositionControlModule> positionControlModuleList() {
    return List.of(PositionControlModule.values());
  }

  /** Возвращает типы LB, разрешённые конфигурацией приложения. */
  @ModelAttribute("typeLbList")
  public List<String> typeLbList() {
    return Arrays.stream(TypeLb.values()).map(Enum::name).toList();
  }

  /** Добавляет в модель список физического оборудования для форм настройки модулей. */
  protected void addEquipmentList(Model model, EquipmentService equipmentService) {
    addEquipmentList(model, equipmentService.findAll());
  }

  /** Добавляет в модель уже загруженный каталог оборудования. */
  protected void addEquipmentList(Model model, List<Equipment> equipment) {
    model.addAttribute("equipmentList", equipment.stream().map(EquipmentDtoMapper::toDto).toList());
  }

  /** Возвращает допустимые направления открывания дверей. */
  @ModelAttribute("directionDoorOpeningList")
  public List<DirectionDoorOpening> directionDoorOpeningList() {
    return List.of(DirectionDoorOpening.values());
  }
}
