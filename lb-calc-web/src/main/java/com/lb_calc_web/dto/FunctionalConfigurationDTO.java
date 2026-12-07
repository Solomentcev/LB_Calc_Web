package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;

import java.util.EnumSet;
import java.util.Set;
import java.util.Objects;
import java.util.stream.Collectors;

/** Транспортное представление функциональных назначений ALS и управляющего модуля. */
@Schema(description = "Функциональные назначения управляющего модуля: дисплей, доступ, оплата и печать.")
public class FunctionalConfigurationDTO {

    @Schema(description = "Функциональное назначение дисплея.", example = "INCH_10")
    private DisplayPurpose display;
    @Schema(description = "Поддерживаемые функции контроля доступа.", example = "[\"PIN\", \"RFID\"]")
    private Set<AccessPurpose> access;
    @Schema(description = "Функциональное назначение оплаты.", example = "CASH")
    private PaymentPurpose payment;
    @Schema(description = "Функциональное назначение печати.", example = "PRESENT")
    private PrinterPurpose printer;

    public DisplayPurpose getDisplay() { return display; }
    public void setDisplay(DisplayPurpose display) { this.display = display; }

    public Set<AccessPurpose> getAccess() { return access == null ? null : Set.copyOf(access); }

    /** Возвращает все назначения доступа в стабильном текстовом порядке. */
    @JsonIgnore
    public String getAccessDisplay() {
        return access == null ? "" : access.stream()
                .map(AccessPurpose::name)
                .sorted()
                .collect(Collectors.joining(", "));
    }
    public void setAccess(Set<AccessPurpose> access) {
        this.access = access == null ? null
                : access.isEmpty() ? EnumSet.noneOf(AccessPurpose.class) : EnumSet.copyOf(access);
    }

    public PaymentPurpose getPayment() { return payment; }
    public void setPayment(PaymentPurpose payment) { this.payment = payment; }

    public PrinterPurpose getPrinter() { return printer; }
    public void setPrinter(PrinterPurpose printer) { this.printer = printer; }
    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof FunctionalConfigurationDTO other)) return false;
        return display == other.display && Objects.equals(access, other.access)
                && payment == other.payment && printer == other.printer;
    }

    @Override
    public int hashCode() {
        return Objects.hash(display, access, payment, printer);
    }
}
