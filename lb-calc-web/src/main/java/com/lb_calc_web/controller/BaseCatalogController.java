package com.lb_calc_web.controller;

import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.mapper.dto.EquipmentDtoMapper;
import com.lb_calc_web.service.EquipmentService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Arrays;
import java.util.List;

/** Общие справочные значения для серверных представлений. */
public abstract class BaseCatalogController {

    protected final List<Colors> colorsList = Arrays.asList(Colors.values());
    protected final List<PositionControlModule> positionControlModuleList =
            Arrays.asList(PositionControlModule.values());

    protected final List<DirectionDoorOpening> directionDoorOpeningList =
            Arrays.asList(DirectionDoorOpening.values());

    /** Возвращает допустимые функциональные назначения дисплея. */
    @ModelAttribute("displayPurposes")
    public List<DisplayPurpose> displayPurposes() {
        return Arrays.asList(DisplayPurpose.values());
    }

    /** Возвращает допустимые способы доступа. */
    @ModelAttribute("accessPurposes")
    public List<AccessPurpose> accessPurposes() {
        return Arrays.asList(AccessPurpose.values());
    }

    /** Возвращает допустимые назначения оплаты. */
    @ModelAttribute("paymentPurposes")
    public List<PaymentPurpose> paymentPurposes() {
        return Arrays.asList(PaymentPurpose.values());
    }

    /** Возвращает допустимые назначения печати. */
    @ModelAttribute("printerPurposes")
    public List<PrinterPurpose> printerPurposes() {
        return Arrays.asList(PrinterPurpose.values());
    }

    /** Возвращает справочник цветов для выбора в формах каталога. */
    @ModelAttribute("colorsList")
    public List<Colors> colorsList() {
        return colorsList;
    }

    /** Возвращает допустимые положения управляющего модуля. */
    @ModelAttribute("positionControlModuleList")
    public List<PositionControlModule> positionControlModuleList() {
        return positionControlModuleList;
    }

    /** Возвращает типы LB, разрешённые конфигурацией приложения. */
    @ModelAttribute("typeLbList")
    public List<String> typeLbList() {
        return Arrays.stream(TypeLb.values()).map(Enum::name).toList();
    }

    /** Добавляет в модель список физического оборудования для форм настройки модулей. */
    protected void addEquipmentList(Model model, EquipmentService equipmentService) {
        model.addAttribute("equipmentList", equipmentService.findAll().stream()
                .map(EquipmentDtoMapper::toDto).toList());
    }

    /** Возвращает допустимые направления открывания дверей. */
    @ModelAttribute("directionDoorOpeningList")
    public List<DirectionDoorOpening> directionDoorOpeningList() {
        return directionDoorOpeningList;
    }

    /** Возвращает все поддерживаемые конструктивные типы модулей хранения. */
    private List<String> getTypeLbList() {
        return Arrays.stream(TypeLb.values()).map(Enum::name).toList();
    }
}
