package com.lb_calc_web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.groups.ConvertGroup;
import jakarta.validation.groups.Default;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** DTO комбинированного модуля LBC, включая функциональные назначения и выбранное оборудование. */
@Schema(
    description =
        "Конфигурация комбинированного модуля LBC, объединяющего модуль хранения и управляющий"
            + " модуль.")
public class LBCDTO {

  @Schema(description = "Идентификатор каталожной конфигурации LBC.")
  private Long id;

  @Schema(description = "Название модуля LBC.", accessMode = Schema.AccessMode.READ_ONLY)
  private String name;

  @Schema(description = "Описание модуля LBC.", accessMode = Schema.AccessMode.READ_ONLY)
  private String description;

  @Schema(
      description = "Конструктивный тип модуля хранения в составе LBC.",
      allowableValues = {"TYPE1", "TYPE2", "TYPE3", "TYPE4"},
      example = "TYPE1",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotBlank(message = "Укажите тип модуля")
  @Pattern(
      regexp = "TYPE1|TYPE2|TYPE3|TYPE4",
      message = "Укажите допустимый тип модуля")
  private String type;

  @Schema(
      description =
          "Высота модуля LBC, мм. Фактический минимум учитывает рамы, техническую ячейку "
              + "и минимальную высоту складских ячеек.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота должна быть больше нуля")
  private int height;

  @Schema(
      description =
          "Ширина модуля LBC, мм. Фактический минимум зависит от конструктивного типа, "
              + "размеров технической и складских ячеек и габаритов оборудования.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Ширина должна быть больше нуля")
  private int width;

  @Schema(description = "Глубина модуля LBC, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Глубина должна быть больше нуля")
  private int depth;

  @Schema(description = "Высота верхней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота верхней рамы должна быть больше нуля")
  private int upperFrame;

  @Schema(description = "Высота нижней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота нижней рамы должна быть больше нуля")
  private int bottomFrame;

  @Schema(description = "Толщина двери, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Толщина двери должна быть больше нуля")
  private int doorThickness;

  @Schema(
      description =
          "Количество складских ячеек. Допустимое значение дополнительно ограничивается "
              + "доступной высотой технической и складских ячеек.",
      minimum = "1",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Количество ячеек должно быть больше нуля")
  private int countCells;

  @Schema(
      description = "Расчётная высота ячейки хранения, мм.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private double heightCell;

  @Schema(
      description = "Расчётная ширина ячейки хранения, мм.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int widthCell;

  @Schema(
      description = "Расчётная глубина ячейки хранения, мм.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int depthCell;

  @Schema(
      description = "Направление открывания двери.",
      allowableValues = {"LEFT", "RIGHT"},
      example = "LEFT")
  @NotBlank(message = "Укажите направление открывания двери")
  @Pattern(
      regexp = "LEFT|RIGHT",
      message = "Допустимые направления: LEFT, RIGHT")
  private String directionDoorOpening;

  @Schema(
      description = "Цвет двери.",
      allowableValues = {
        "Black",
        "Blue",
        "Cyan",
        "DarkGray",
        "Gray",
        "Green",
        "LightGray",
        "Magenta",
        "Orange",
        "Pink",
        "Red",
        "White",
        "Yellow"
      },
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotBlank(message = "Укажите допустимый цвет")
  @Pattern(
      regexp = "Black|Blue|Cyan|DarkGray|Gray|Green|LightGray|Magenta|Orange|Pink|Red|White|Yellow",
      message = "Укажите цвет из списка допустимых значений")
  private String colorDoor;

  @Schema(
      description = "Цвет корпуса.",
      allowableValues = {
        "Black",
        "Blue",
        "Cyan",
        "DarkGray",
        "Gray",
        "Green",
        "LightGray",
        "Magenta",
        "Orange",
        "Pink",
        "Red",
        "White",
        "Yellow"
      },
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotBlank(message = "Укажите допустимый цвет")
  @Pattern(
      regexp = "Black|Blue|Cyan|DarkGray|Gray|Green|LightGray|Magenta|Orange|Pink|Red|White|Yellow",
      message = "Укажите цвет из списка допустимых значений")
  private String colorBody;

  @Valid
  @Schema(description = "Функциональные назначения управляющего модуля.")
  private FunctionalConfigurationDTO functionalConfiguration;

  /** Выбранные модели с названиями и характеристиками для отображения в форме. */
  @Valid
  @ConvertGroup(from = Default.class, to = EquipmentDTO.Selection.class)
  @Schema(description = "Выбранные модели физического оборудования и их количество.")
  private List<@NotNull EquipmentDTO> selectedEquipment = new ArrayList<>();

  @JsonIgnore private String stringLBCImage;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public LBCDTO() {
    // Конструктор необходим для создания DTO при десериализации JSON.
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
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

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public int getHeight() {
    return height;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public int getDepth() {
    return depth;
  }

  public void setDepth(int depth) {
    this.depth = depth;
  }

  public int getUpperFrame() {
    return upperFrame;
  }

  public void setUpperFrame(int upperFrame) {
    this.upperFrame = upperFrame;
  }

  public int getBottomFrame() {
    return bottomFrame;
  }

  public void setBottomFrame(int bottomFrame) {
    this.bottomFrame = bottomFrame;
  }

  public int getDoorThickness() {
    return doorThickness;
  }

  public void setDoorThickness(int doorThickness) {
    this.doorThickness = doorThickness;
  }

  public int getCountCells() {
    return countCells;
  }

  public void setCountCells(int countCells) {
    this.countCells = countCells;
  }

  public double getHeightCell() {
    return heightCell;
  }

  public void setHeightCell(double heightCell) {
    this.heightCell = heightCell;
  }

  public int getWidthCell() {
    return widthCell;
  }

  public void setWidthCell(int widthCell) {
    this.widthCell = widthCell;
  }

  public int getDepthCell() {
    return depthCell;
  }

  public void setDepthCell(int depthCell) {
    this.depthCell = depthCell;
  }

  public String getDirectionDoorOpening() {
    return directionDoorOpening;
  }

  public void setDirectionDoorOpening(String directionDoorOpening) {
    this.directionDoorOpening = directionDoorOpening;
  }

  public String getColorDoor() {
    return colorDoor;
  }

  public void setColorDoor(String colorDoor) {
    this.colorDoor = colorDoor;
  }

  public String getColorBody() {
    return colorBody;
  }

  public void setColorBody(String colorBody) {
    this.colorBody = colorBody;
  }

  public FunctionalConfigurationDTO getFunctionalConfiguration() {
    return functionalConfiguration;
  }

  public void setFunctionalConfiguration(FunctionalConfigurationDTO configuration) {
    this.functionalConfiguration = configuration;
  }

  public List<EquipmentDTO> getSelectedEquipment() {
    return selectedEquipment;
  }

  public void setSelectedEquipment(List<EquipmentDTO> selectedEquipment) {
    this.selectedEquipment =
        selectedEquipment == null ? new ArrayList<>() : new ArrayList<>(selectedEquipment);
  }

  public String getStringLBCImage() {
    return stringLBCImage;
  }

  public void setStringLBCImage(String stringLBCImage) {
    this.stringLBCImage = stringLBCImage;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (!(object instanceof LBCDTO other)) {
      return false;
    }
    return height == other.height
        && width == other.width
        && depth == other.depth
        && upperFrame == other.upperFrame
        && bottomFrame == other.bottomFrame
        && doorThickness == other.doorThickness
        && countCells == other.countCells
        && Double.compare(heightCell, other.heightCell) == 0
        && widthCell == other.widthCell
        && depthCell == other.depthCell
        && Objects.equals(type, other.type)
        && Objects.equals(directionDoorOpening, other.directionDoorOpening)
        && Objects.equals(colorDoor, other.colorDoor)
        && Objects.equals(colorBody, other.colorBody)
        && Objects.equals(functionalConfiguration, other.functionalConfiguration);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        type,
        height,
        width,
        depth,
        upperFrame,
        bottomFrame,
        doorThickness,
        countCells,
        heightCell,
        widthCell,
        depthCell,
        directionDoorOpening,
        colorDoor,
        colorBody,
        functionalConfiguration);
  }

  @Override
  public String toString() {
    return "LBCDTO{"
        + "id="
        + id
        + ", name='"
        + name
        + '\''
        + ", description='"
        + description
        + '\''
        + ", functionalConfiguration="
        + functionalConfiguration
        + '}';
  }
}
