package com.lb_calc_web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** DTO конфигурации ALS, включая управляющий модуль, модули хранения и геометрические параметры. */
@Schema(
    description =
        "Конфигурация автоматизированной камеры хранения: геометрия, состав модулей и их физический"
            + " порядок. Содержит ровно один управляющий модуль LC или LBC.")
public class ALSDTO {

  @Schema(
      description = "Идентификатор сохранённой конфигурации ALS.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private Long id;

  @Schema(description = "Название конфигурации ALS.", accessMode = Schema.AccessMode.READ_ONLY)
  private String name;

  @Schema(
      description = "Сформированное сервером описание конфигурации.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private String description;

  @Schema(
      description =
          "Высота ALS, мм. Фактический минимум зависит от типа управляющего модуля "
              + "и геометрии входящих ячеек; окончательная проверка выполняется сервером.",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота должна быть больше нуля")
  private int height;

  @Schema(description = "Глубина ALS, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Глубина должна быть больше нуля")
  private int depth;

  @Schema(
      description = "Расчётная ширина ALS, мм. Определяется составом и порядком модулей.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int width;

  @Schema(description = "Высота верхней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота верхней рамы должна быть больше нуля")
  private int upperFrame;

  @Schema(description = "Высота нижней рамы, мм.", requiredMode = Schema.RequiredMode.REQUIRED)
  @Positive(message = "Высота нижней рамы должна быть больше нуля")
  private int bottomFrame;

  @Schema(
      description = "Расчётная глубина ячейки хранения, мм.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int depthCell;

  @Schema(
      description = "Расчётное количество ячеек хранения без учёта технической ячейки.",
      accessMode = Schema.AccessMode.READ_ONLY)
  private int countCells;

  @Schema(
      description = "Цвет дверей ALS.",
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
      description = "Цвет корпуса ALS.",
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

  /** Обычный модуль управления. */
  @Valid
  @Schema(
      description = "Управляющий модуль LC. Укажите ровно один из модулей lc или lbc.",
      requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  private LCDTO lc;

  /** Комбинированный модуль. LBC одновременно является storage- и control-модулем. */
  @Valid
  @Schema(
      description = "Комбинированный модуль LBC. Укажите ровно один из модулей lc или lbc.",
      requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  private LBCDTO lbc;

  /** Функциональные возможности ALS, синхронизированные с управляющим модулем. */
  @JsonProperty(access = JsonProperty.Access.READ_ONLY)
  private FunctionalConfigurationDTO functionalConfiguration = new FunctionalConfigurationDTO();

  /**
   * Положение единственного модуля управления.
   *
   * <p>Название обобщено, поскольку control-модулем может быть как LC, так и LBC.
   */
  @Schema(
      description = "Положение управляющего модуля в ALS.",
      allowableValues = {"LEFT", "CENTER", "RIGHT"})
  @JsonProperty("positionControlModule")
  @Pattern(
      regexp = "LEFT|CENTER|RIGHT",
      message = "Допустимые положения: LEFT, CENTER, RIGHT")
  private String positionControlModule;

  /**
   * Список обычных LB.
   *
   * <p>LBC хранится отдельно в DTO, но на уровне Domain он также входит в storage-модули ALS.
   */
  @Valid
  @Schema(description = "Список обычных модулей хранения LB.")
  private List<@NotNull LBDTO> lbList = new ArrayList<>();

  /**
   * Физический порядок модулей слева направо.
   *
   * <p>Если поле отсутствует во входном DTO, порядок восстанавливается по прежнему контракту из
   * lbList и positionControlModule.
   */
  @Valid
  @Schema(
      description =
          "Физический порядок слева направо. Каждый LB из lbList должен быть указан ровно один раз;"
              + " управляющий модуль LC или LBC должен быть указан один раз. При отсутствии порядок"
              + " восстанавливается из lbList и positionControlModule.")
  private List<@NotNull ALSModuleOrderDTO> moduleOrder;

  @JsonIgnore private String stringALSImage;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public ALSDTO() {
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

  public int getDepth() {
    return depth;
  }

  public void setDepth(int depth) {
    this.depth = depth;
  }

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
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

  public int getDepthCell() {
    return depthCell;
  }

  public void setDepthCell(int depthCell) {
    this.depthCell = depthCell;
  }

  public int getCountCells() {
    return countCells;
  }

  public void setCountCells(int countCells) {
    this.countCells = countCells;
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

  public LCDTO getLC() {
    return lc;
  }

  public void setLC(LCDTO lc) {
    this.lc = lc;
  }

  public LBCDTO getLBC() {
    return lbc;
  }

  public void setLBC(LBCDTO lbc) {
    this.lbc = lbc;
  }

  /** Проверяет, что ALS содержит ровно один управляющий модуль: LC или LBC. */
  @AssertTrue(message = "Укажите ровно один управляющий модуль: LC или LBC")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isControlModuleSpecifiedExactlyOnce() {
    return (lc == null) != (lbc == null);
  }

  /** Проверяет соответствие физического порядка фактическому составу модулей ALS. */
  @AssertTrue(
      message =
          "Физический порядок должен содержать каждый LB и ровно один управляющий модуль")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isModuleOrderValid() {
    if ((lc == null) == (lbc == null)) {
      return true;
    }

    if (positionControlModule != null
        && !("LEFT".equals(positionControlModule)
            || "CENTER".equals(positionControlModule)
            || "RIGHT".equals(positionControlModule))) {
      return true;
    }

    if (lc != null && lbList.isEmpty()) {
      return false;
    }

    if (moduleOrder == null) {
      return !(lbList.size() == 1 && "CENTER".equals(positionControlModule));
    }

    boolean[] usedLbIndexes = new boolean[lbList.size()];
    int controlIndex = -1;

    for (int orderIndex = 0; orderIndex < moduleOrder.size(); orderIndex++) {
      ALSModuleOrderDTO item = moduleOrder.get(orderIndex);
      if (item == null
          || item.getType() == null
          || item.getIndex() == null
          || item.getIndex() < 0) {
        return true;
      }

      switch (item.getType()) {
        case "LB" -> {
          int index = item.getIndex();
          if (index < 0 || index >= usedLbIndexes.length || usedLbIndexes[index]) {
            return false;
          }
          usedLbIndexes[index] = true;
        }
        case "LC" -> {
          if (controlIndex >= 0 || item.getIndex() != 0 || lc == null) {
            return false;
          }
          controlIndex = orderIndex;
        }
        case "LBC" -> {
          if (controlIndex >= 0 || item.getIndex() != 0 || lbc == null) {
            return false;
          }
          controlIndex = orderIndex;
        }
        default -> {
          return true;
        }
      }
    }

    if (controlIndex < 0) {
      return false;
    }
    for (boolean used : usedLbIndexes) {
      if (!used) {
        return false;
      }
    }

    int rightCount = moduleOrder.size() - controlIndex - 1;
    if (controlIndex > 0 && rightCount > 0 && Math.abs(controlIndex - rightCount) > 1) {
      return false;
    }

    String expectedPosition =
        moduleOrder.size() == 1
            ? "CENTER"
            : controlIndex == 0
                ? "LEFT"
                : controlIndex == moduleOrder.size() - 1 ? "RIGHT" : "CENTER";
    return positionControlModule == null || positionControlModule.equals(expectedPosition);
  }

  public FunctionalConfigurationDTO getFunctionalConfiguration() {
    return functionalConfiguration;
  }

  public void setFunctionalConfiguration(FunctionalConfigurationDTO configuration) {
    this.functionalConfiguration = configuration;
  }

  public String getPositionControlModule() {
    return positionControlModule;
  }

  public void setPositionControlModule(String positionControlModule) {
    this.positionControlModule = positionControlModule;
  }

  public List<LBDTO> getLbList() {
    return lbList;
  }

  public void setLbList(List<LBDTO> lbList) {
    this.lbList = lbList == null ? new ArrayList<>() : lbList;
  }

  public List<ALSModuleOrderDTO> getModuleOrder() {
    return moduleOrder;
  }

  public void setModuleOrder(List<ALSModuleOrderDTO> moduleOrder) {
    this.moduleOrder = moduleOrder;
  }

  public String getStringALSImage() {
    return stringALSImage;
  }

  public void setStringALSImage(String stringALSImage) {
    this.stringALSImage = stringALSImage;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o == null || getClass() != o.getClass()) {
      return false;
    }

    ALSDTO alsdto = (ALSDTO) o;

    return height == alsdto.height
        && depth == alsdto.depth
        && width == alsdto.width
        && upperFrame == alsdto.upperFrame
        && bottomFrame == alsdto.bottomFrame
        && depthCell == alsdto.depthCell
        && countCells == alsdto.countCells
        && Objects.equals(lc, alsdto.lc)
        && Objects.equals(lbc, alsdto.lbc)
        && Objects.equals(functionalConfiguration, alsdto.functionalConfiguration)
        && Objects.equals(positionControlModule, alsdto.positionControlModule)
        && Objects.equals(colorDoor, alsdto.colorDoor)
        && Objects.equals(colorBody, alsdto.colorBody)
        && Objects.equals(lbList, alsdto.lbList)
        && Objects.equals(moduleOrder, alsdto.moduleOrder);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        height,
        depth,
        width,
        upperFrame,
        bottomFrame,
        depthCell,
        countCells,
        lc,
        lbc,
        functionalConfiguration,
        positionControlModule,
        colorDoor,
        colorBody,
        lbList,
        moduleOrder);
  }

  @Override
  public String toString() {
    return "ALSDTO{"
        + "id="
        + id
        + ", name='"
        + name
        + '\''
        + ", description='"
        + description
        + '\''
        + ", height="
        + height
        + ", depth="
        + depth
        + ", width="
        + width
        + ", upperFrame="
        + upperFrame
        + ", bottomFrame="
        + bottomFrame
        + ", depthCell="
        + depthCell
        + ", countCells="
        + countCells
        + ", lc="
        + lc
        + ", lbc="
        + lbc
        + ", functionalConfiguration="
        + functionalConfiguration
        + ", positionControlModule='"
        + positionControlModule
        + '\''
        + ", colorDoor='"
        + colorDoor
        + '\''
        + ", colorBody='"
        + colorBody
        + '\''
        + ", lbList="
        + lbList
        + '}';
  }
}
