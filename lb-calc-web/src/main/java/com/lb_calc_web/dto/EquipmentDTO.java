package com.lb_calc_web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.EquipmentPurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

/** Данные физической модели оборудования для интерфейса и REST API. */
@Schema(
    description =
        "Модель физического оборудования из каталога, включая функциональный тип, назначение и"
            + " габариты.")
public class EquipmentDTO {

  /** Группа проверок строки выбора оборудования во вложенной комплектации LC/LBC. */
  public interface Selection {}

  @Positive(
      message = "Идентификатор модели оборудования должен быть положительным",
      groups = {Default.class, Selection.class})
  @Schema(
      description = "Идентификатор выбранной модели оборудования в каталоге.",
      minimum = "1",
      nullable = true)
  private Long id;

  @NotNull(
      message = "Укажите функциональный тип оборудования",
      groups = {Default.class, Selection.class})
  @Schema(
      description = "Функциональный тип оборудования.",
      example = "ACCESS",
      requiredMode = Schema.RequiredMode.REQUIRED)
  private EquipmentFunctionalType functionalType;

  @NotBlank(
      message = "Укажите назначение оборудования",
      groups = {Default.class, Selection.class})
  @Size(
      max = 50,
      message = "Назначение не должно превышать 50 символов",
      groups = {Default.class, Selection.class})
  @Schema(
      description =
          "Допустимые назначения: DISPLAY — INCH_10, INCH_17, INCH_19, CUSTOM; "
              + "ACCESS — RFID, BAR_CODE, QR_CODE; PAYMENT — CARDS, CASH, CARDS_AND_CASH; "
              + "PRINTER — PRESENT, OTHER; SYSTEM — COMPUTER, LOCK_CONTROL, POWER_SUPPLY, "
              + "BACKUP_POWER. Значение зависит от functionalType.",
      example = "RFID",
      maxLength = 50,
      requiredMode = Schema.RequiredMode.REQUIRED)
  private String purpose;

  @NotNull(message = "Укажите категорию оборудования")
  @Schema(
      description =
          "Категория модели. В каталоге обязательна; в комплектации определяется сервером.",
      requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  private EquipmentCategory category;

  @NotBlank(
      message = "Название оборудования не должно быть пустым",
      groups = Default.class)
  @Size(
      max = 255,
      message = "Название не должно превышать 255 символов",
      groups = {Default.class, Selection.class})
  @Schema(
      description =
          "Название модели, не более 255 символов. В каталоге обязательно; "
              + "в комплектации формируется сервером.",
      example = "Терминал оплаты",
      maxLength = 255,
      requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  private String name;

  @Size(
      max = 4000,
      message = "Описание не должно превышать 4000 символов",
      groups = {Default.class, Selection.class})
  @Schema(description = "Описание модели оборудования, не более 4000 символов.", maxLength = 4000)
  private String description = "";

  @Min(
      value = 0,
      message = "Ширина не может быть отрицательной",
      groups = {Default.class, Selection.class})
  @Schema(description = "Ширина оборудования, мм.", minimum = "0")
  private int width;

  @Min(
      value = 0,
      message = "Высота не может быть отрицательной",
      groups = {Default.class, Selection.class})
  @Schema(description = "Высота оборудования, мм.", minimum = "0")
  private int height;

  @Min(
      value = 0,
      message = "Глубина не может быть отрицательной",
      groups = {Default.class, Selection.class})
  @Schema(description = "Глубина оборудования, мм.", minimum = "0")
  private int depth;

  /** Количество выбранных экземпляров; заполняется только в представлении комплектации. */
  @Schema(
      description =
          "Количество экземпляров выбранной модели. Обязательно, если указан идентификатор модели.",
      minimum = "1",
      nullable = true)
  @Min(
      value = 1,
      message = "Количество оборудования должно быть не меньше 1",
      groups = {Default.class, Selection.class})
  private Integer quantity;

  /** Проверяет обязательность количества только для строки с выбранной моделью. */
  @AssertTrue(
      message = "Для выбранной модели укажите количество",
      groups = {Default.class, Selection.class})
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isSelectionQuantityValid() {
    return id == null || quantity != null;
  }

  /** Проверяет, что назначение поддерживается выбранным функциональным типом. */
  @AssertTrue(
      message = "Назначение не соответствует функциональному типу оборудования",
      groups = {Default.class, Selection.class})
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isPurposeValid() {
    if (functionalType == null || purpose == null || purpose.isBlank()) {
      return true;
    }
    try {
      EquipmentCategory.forPurpose(functionalType, functionalType.parsePurpose(purpose));
      return true;
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }

  /** Проверяет соответствие физической категории функциональному типу и назначению. */
  @AssertTrue(
      message = "Категория не соответствует функциональному типу и назначению оборудования",
      groups = {Default.class, Selection.class})
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isCategoryCompatible() {
    if (category == null || functionalType == null || purpose == null || purpose.isBlank()) {
      return true;
    }
    EquipmentPurpose parsedPurpose;
    try {
      parsedPurpose = functionalType.parsePurpose(purpose);
    } catch (IllegalArgumentException exception) {
      return true;
    }
    return category.getFunctionalType() == functionalType && category.supports(parsedPurpose);
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public EquipmentFunctionalType getFunctionalType() {
    return functionalType;
  }

  public void setFunctionalType(EquipmentFunctionalType functionalType) {
    this.functionalType = functionalType;
  }

  public String getPurpose() {
    return purpose;
  }

  public void setPurpose(String purpose) {
    this.purpose = purpose;
  }

  public EquipmentCategory getCategory() {
    return category;
  }

  public void setCategory(EquipmentCategory category) {
    this.category = category;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public int getHeight() {
    return height;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public int getDepth() {
    return depth;
  }

  public void setDepth(int depth) {
    this.depth = depth;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }
}
