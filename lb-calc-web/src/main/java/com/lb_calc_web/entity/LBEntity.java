package com.lb_calc_web.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.BatchSize;

/**
 * JPA-сущность модуля хранения LB.
 *
 * <p>Все общие параметры модуля хранения наследуются от {@link StorageModuleEntity}.
 *
 * <p>Бизнес-логика расчёта размеров, ячеек и описания находится в domain-модели {@code LB}.
 *
 * <p>Связь LB с ALS не хранится непосредственно в этой сущности. Для связи с конкретной позицией
 * внутри ALS используется {@code ALSModuleEntity}.
 */
@Entity
@BatchSize(size = 50)
@Table(
    name = "lb",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_lb_configuration",
            columnNames = {
              "height",
              "width",
              "depth",
              "upper_frame",
              "bottom_frame",
              "color_body",
              "color_door",
              "type",
              "door_thickness",
              "direction_door_opening",
              "count_cells"
            }))
public class LBEntity extends StorageModuleEntity {

  /** Конструктор для JPA. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public LBEntity() {
    // Конструктор необходим JPA для создания сущности.
  }
}
