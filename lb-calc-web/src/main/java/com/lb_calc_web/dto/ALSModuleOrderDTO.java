package com.lb_calc_web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Objects;

/**
 * Ссылка на модуль в физическом порядке ALS.
 *
 * <p>Индекс указывает на элемент соответствующего списка DTO: lbList для LB и индекс 0 для
 * единственного управляющего модуля LC/LBC.
 */
@Schema(description = "Элемент физического порядка модулей ALS.")
public class ALSModuleOrderDTO {

  @Schema(
      description = "Тип модуля, на который ссылается элемент порядка.",
      allowableValues = {"LB", "LC", "LBC"},
      example = "LB",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotBlank(message = "Тип модуля обязателен")
  @Pattern(regexp = "LB|LC|LBC", message = "Тип модуля должен быть LB, LC или LBC")
  private String type;

  @Schema(
      description = "Индекс модуля в соответствующем списке DTO, начиная с нуля.",
      minimum = "0",
      example = "0",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @Min(value = 0, message = "Индекс модуля не может быть отрицательным")
  @NotNull(message = "Укажите индекс модуля")
  private Integer index;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  public ALSModuleOrderDTO() {
    // Конструктор необходим для создания DTO при десериализации JSON.
  }

  /** Создаёт ссылку на модуль в физическом порядке ALS.
   *
   * @param type тип модуля LB, LC или LBC
   * @param index индекс модуля в соответствующем списке DTO
   */
  public ALSModuleOrderDTO(String type, int index) {
    this.type = type;
    this.index = index;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public Integer getIndex() {
    return index;
  }

  public void setIndex(Integer index) {
    this.index = index;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (object == null || getClass() != object.getClass()) {
      return false;
    }
    ALSModuleOrderDTO that = (ALSModuleOrderDTO) object;
    return Objects.equals(index, that.index) && Objects.equals(type, that.type);
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, index);
  }
}
