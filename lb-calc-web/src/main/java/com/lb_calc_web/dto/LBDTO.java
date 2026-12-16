package com.lb_calc_web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.Objects;

/** DTO модуля хранения LB для передачи параметров между веб-слоем и сервисами. */
@Schema(
    description =
        "Конфигурация модуля хранения LB, включая габариты, ячейки, конструктивные параметры и"
            + " цвета.")
public class LBDTO {

  @Schema(description = "Идентификатор каталожной конфигурации LB.")
  private Long id;

  @Schema(description = "Идентификатор физического экземпляра LB внутри ALS.")
  private Long instanceId;

  @Schema(description = "Название модуля LB.", accessMode = Schema.AccessMode.READ_ONLY)
  private String name;

  @Schema(description = "Описание модуля LB.", accessMode = Schema.AccessMode.READ_ONLY)
  private String description;

  @Schema(
      description = "Конструктивный тип модуля LB.",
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
          "Высота модуля LB, мм. Фактический минимум учитывает верхнюю и нижнюю рамы "
              + "и минимальную высоту ячейки.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота должна быть больше нуля")
  private int height;

  @Schema(
      description =
          "Ширина модуля LB, мм. Фактический минимум зависит от конструктивного типа, "
              + "ширины ячейки и сервисной зоны.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Ширина должна быть больше нуля")
  private int width;

  @Schema(description = "Глубина модуля LB, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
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
          "Количество ячеек хранения. Допустимое значение дополнительно ограничивается "
              + "доступной высотой, рамами и толщиной полок.",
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

  @JsonIgnore private String stringLBImage;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public LBDTO() {
    // Конструктор необходим для создания DTO при десериализации JSON.
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getInstanceId() {
    return instanceId;
  }

  public void setInstanceId(Long instanceId) {
    this.instanceId = instanceId;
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

  public String getStringLBImage() {
    return stringLBImage;
  }

  public void setStringLBImage(String stringLBImage) {
    this.stringLBImage = stringLBImage;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o == null || getClass() != o.getClass()) {
      return false;
    }

    LBDTO lbdto = (LBDTO) o;

    return height == lbdto.height
        && width == lbdto.width
        && depth == lbdto.depth
        && upperFrame == lbdto.upperFrame
        && bottomFrame == lbdto.bottomFrame
        && doorThickness == lbdto.doorThickness
        && countCells == lbdto.countCells
        && Double.compare(heightCell, lbdto.heightCell) == 0
        && widthCell == lbdto.widthCell
        && depthCell == lbdto.depthCell
        && Objects.equals(type, lbdto.type)
        && Objects.equals(directionDoorOpening, lbdto.directionDoorOpening)
        && Objects.equals(colorDoor, lbdto.colorDoor)
        && Objects.equals(colorBody, lbdto.colorBody);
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
        colorBody);
  }

  @Override
  public String toString() {
    return "LBDTO{"
        + "id="
        + id
        + ", name='"
        + name
        + '\''
        + ", description='"
        + description
        + '\''
        + ", type='"
        + type
        + '\''
        + ", height="
        + height
        + ", width="
        + width
        + ", depth="
        + depth
        + ", upperFrame="
        + upperFrame
        + ", bottomFrame="
        + bottomFrame
        + ", doorThickness="
        + doorThickness
        + ", countCells="
        + countCells
        + ", heightCell="
        + heightCell
        + ", widthCell="
        + widthCell
        + ", depthCell="
        + depthCell
        + ", directionDoorOpening='"
        + directionDoorOpening
        + '\''
        + ", colorDoor='"
        + colorDoor
        + '\''
        + ", colorBody='"
        + colorBody
        + '\''
        + '}';
  }
}
