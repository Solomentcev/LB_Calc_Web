package com.lb_calc_web.entity;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import jakarta.persistence.Access;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

/** JPA-сущность комбинированного модуля LBC. */
@Entity
@BatchSize(size = 50)
@Table(name = "lbc")
public class LBCEntity extends StorageModuleEntity {

  @BatchSize(size = 50)
  @ElementCollection(fetch = FetchType.LAZY)
  @CollectionTable(
      name = "lbc_equipment",
      joinColumns = @JoinColumn(name = "lbc_id", nullable = false),
      uniqueConstraints =
          @UniqueConstraint(
              name = "uk_lbc_equipment",
              columnNames = {"lbc_id", "equipment_id"}))
  private Set<EquipmentQuantityEmbeddable> equipment = new HashSet<>();

  @Enumerated(EnumType.STRING)
  @Column(name = "display_purpose", nullable = false, length = 50)
  private DisplayPurpose displayPurpose = DisplayPurpose.NONE;

  @Column(name = "access_pin", nullable = false)
  private boolean accessPin;

  @Column(name = "access_rfid", nullable = false)
  private boolean accessRfid;

  @Column(name = "access_bar_code", nullable = false)
  private boolean accessBarCode;

  @Column(name = "access_qr_code", nullable = false)
  private boolean accessQrCode;

  /** Стабильное строковое представление набора Access для сортировки каталога. */
  @org.hibernate.annotations.Formula(
      "(concat_ws(', ', if(access_pin = 1, 'PIN', null), "
          + "if(access_rfid = 1, 'RFID', null), "
          + "if(access_bar_code = 1, 'BAR_CODE', null), "
          + "if(access_qr_code = 1, 'QR_CODE', null)))")
  private String accessSort;

  @Enumerated(EnumType.STRING)
  @Column(name = "payment_purpose", nullable = false, length = 50)
  private PaymentPurpose paymentPurpose = PaymentPurpose.NONE;

  @Enumerated(EnumType.STRING)
  @Column(name = "printer_purpose", nullable = false, length = 50)
  private PrinterPurpose printerPurpose = PrinterPurpose.ABSENT;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  protected LBCEntity() {
    // Конструктор необходим JPA для создания сущности.
  }

  /** Создаёт новую JPA-сущность LBC для заполнения маппером. */
  public static LBCEntity create() {
    return new LBCEntity();
  }

  public Set<EquipmentQuantityEmbeddable> getEquipment() {
    return Set.copyOf(equipment);
  }

  /** Заменяет состав физического оборудования модуля LBC.
   *
   * @param equipment позиции оборудования с количеством
   */
  public void setEquipment(Set<EquipmentQuantityEmbeddable> equipment) {
    Objects.requireNonNull(equipment, "Состав оборудования LBC не должен быть null");
    Map<Long, Integer> requestedQuantities = new HashMap<>();
    for (EquipmentQuantityEmbeddable item : equipment) {
      Objects.requireNonNull(item, "Позиция оборудования LBC не должна быть null");
      Long id =
          Objects.requireNonNull(
              item.getEquipment().getId(),
              "Физическая модель оборудования должна быть сохранена до привязки к LBC");
      if (requestedQuantities.putIfAbsent(id, item.getQuantity()) != null) {
        throw new IllegalArgumentException(
            "Модель оборудования LBC не может быть указана несколько раз: " + id);
      }
    }

    Map<Long, Integer> currentQuantities = new HashMap<>();
    for (EquipmentQuantityEmbeddable item : this.equipment) {
      currentQuantities.put(item.getEquipment().getId(), item.getQuantity());
    }
    if (currentQuantities.equals(requestedQuantities)) {
      return;
    }
    this.equipment.clear();
    this.equipment.addAll(equipment);
  }

  public String getAccessSort() {
    return accessSort;
  }

  public DisplayPurpose getDisplayPurpose() {
    return displayPurpose;
  }

  public void setDisplayPurpose(DisplayPurpose displayPurpose) {
    this.displayPurpose =
        Objects.requireNonNull(displayPurpose, "Назначение дисплея не должно быть null");
  }

  /** Восстанавливает набор назначений доступа из хранимых флагов.
   *
   * @return неизменяемый набор назначений доступа
   */
  public Set<AccessPurpose> getAccessPurposes() {
    Set<AccessPurpose> purposes = EnumSet.noneOf(AccessPurpose.class);
    if (accessPin) {
      purposes.add(AccessPurpose.PIN);
    }
    if (accessRfid) {
      purposes.add(AccessPurpose.RFID);
    }
    if (accessBarCode) {
      purposes.add(AccessPurpose.BAR_CODE);
    }
    if (accessQrCode) {
      purposes.add(AccessPurpose.QR_CODE);
    }
    return Set.copyOf(purposes);
  }

  /** Сохраняет назначения доступа в соответствующих флагах сущности.
   *
   * @param accessPurposes набор назначений доступа
   */
  public void setAccessPurposes(Set<AccessPurpose> accessPurposes) {
    Objects.requireNonNull(accessPurposes, "Назначения доступа не должны быть null");
    this.accessPin = accessPurposes.contains(AccessPurpose.PIN);
    this.accessRfid = accessPurposes.contains(AccessPurpose.RFID);
    this.accessBarCode = accessPurposes.contains(AccessPurpose.BAR_CODE);
    this.accessQrCode = accessPurposes.contains(AccessPurpose.QR_CODE);
  }

  public PaymentPurpose getPaymentPurpose() {
    return paymentPurpose;
  }

  public void setPaymentPurpose(PaymentPurpose paymentPurpose) {
    this.paymentPurpose =
        Objects.requireNonNull(paymentPurpose, "Назначение оплаты не должно быть null");
  }

  public PrinterPurpose getPrinterPurpose() {
    return printerPurpose;
  }

  public void setPrinterPurpose(PrinterPurpose printerPurpose) {
    this.printerPurpose =
        Objects.requireNonNull(printerPurpose, "Назначение принтера не должно быть null");
  }

  @Override
  public String toString() {
    return "LBCEntity{"
        + "id="
        + getId()
        + ", name='"
        + getName()
        + '\''
        + ", displayPurpose="
        + displayPurpose
        + ", accessPurposes="
        + getAccessPurposes()
        + ", paymentPurpose="
        + paymentPurpose
        + ", printerPurpose="
        + printerPurpose
        + ", equipment="
        + equipment
        + '}';
  }
}
