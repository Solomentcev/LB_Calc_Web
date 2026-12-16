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

/** DTO управляющего модуля LC для передачи параметров между веб-слоем и сервисами. */
@Schema(
    description =
        "Конфигурация управляющего модуля LC, его функциональные назначения и выбранное физическое"
            + " оборудование.")
public class LCDTO {

  @Schema(description = "Идентификатор каталожной конфигурации LC.")
  private Long id;

  @Schema(
      description = "Название управляющего модуля LC.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private String name;

  @Schema(
      description = "Описание управляющего модуля LC.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private String description;

  @Schema(
      description =
          "Высота модуля LC, мм. Фактический минимум учитывает верхнюю и нижнюю рамы "
              + "и минимальную высоту панели управления.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота должна быть больше нуля")
  private int height;

  @Schema(
      description = "Расчётная ширина модуля LC, мм.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int width;

  @Schema(description = "Глубина модуля LC, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Глубина должна быть больше нуля")
  private int depth;

  @Schema(description = "Высота верхней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота верхней рамы должна быть больше нуля")
  private int upperFrame;

  @Schema(description = "Высота нижней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота нижней рамы должна быть больше нуля")
  private int bottomFrame;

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

  @Valid
  @Schema(description = "Функциональные назначения управляющего модуля.")
  private FunctionalConfigurationDTO functionalConfiguration;

  /** Выбранные модели с названиями и характеристиками для отображения в форме. */
  @Valid
  @ConvertGroup(from = Default.class, to = EquipmentDTO.Selection.class)
  @Schema(description = "Выбранные модели физического оборудования и их количество.")
  private List<@NotNull EquipmentDTO> selectedEquipment = new ArrayList<>();

  @JsonIgnore private String stringLCImage;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public LCDTO() {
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

  public String getColorBody() {
    return colorBody;
  }

  public void setColorBody(String colorBody) {
    this.colorBody = colorBody;
  }

  public String getColorDoor() {
    return colorDoor;
  }

  public void setColorDoor(String colorDoor) {
    this.colorDoor = colorDoor;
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

  public String getStringLCImage() {
    return stringLCImage;
  }

  public void setStringLCImage(String stringLCImage) {
    this.stringLCImage = stringLCImage;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (!(object instanceof LCDTO other)) {
      return false;
    }
    return height == other.height
        && width == other.width
        && depth == other.depth
        && upperFrame == other.upperFrame
        && bottomFrame == other.bottomFrame
        && Objects.equals(functionalConfiguration, other.functionalConfiguration)
        && Objects.equals(colorBody, other.colorBody)
        && Objects.equals(colorDoor, other.colorDoor);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        height,
        width,
        depth,
        upperFrame,
        bottomFrame,
        colorBody,
        colorDoor,
        functionalConfiguration);
  }

  @Override
  public String toString() {
    return "LCDTO{"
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
