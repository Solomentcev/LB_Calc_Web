package com.lb_calc_web.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;

/**
 * Связь между ALS и конкретным типом модуля.
 *
 * <p>Для каждой позиции заполнена ровно одна ссылка: LB, LC или LBC. Положение модуля хранится
 * независимо от самого модуля, поэтому одна конфигурация модуля может использоваться в нескольких
 * ALS.
 */
@Entity
@Table(
    name = "als_module",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_als_module_order",
          columnNames = {"als_id", "module_order"})
    },
    indexes = {
      @Index(name = "idx_als_module_lb_id", columnList = "lb_id"),
      @Index(name = "idx_als_module_lc_id", columnList = "lc_id"),
      @Index(name = "idx_als_module_lbc_id", columnList = "lbc_id")
    })
public class ALSModuleEntity {

  /** Идентификатор связи. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** ALS, в которую входит модуль. */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "als_id", nullable = false)
  private ALSEntity als;

  /** Ссылка на модуль хранения LB; заполнена только для позиции типа LB. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "lb_id")
  private LBEntity lb;

  /** Ссылка на модуль управления LC; заполнена только для позиции типа LC. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "lc_id")
  private LCEntity lc;

  /** Ссылка на комбинированный модуль LBC; заполнена только для позиции типа LBC. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "lbc_id")
  private LBCEntity lbc;

  /**
   * Порядковый номер модуля внутри ALS.
   *
   * <p>Нумерация начинается с нуля и соответствует физическому расположению слева направо.
   */
  @Column(name = "module_order", nullable = false)
  private int moduleOrder;

  /** Конструктор для JPA. */
  @SuppressWarnings("PMD.UnnecessaryConstructor")
  public ALSModuleEntity() {
    // Конструктор необходим JPA для создания сущности.
  }

  public Long getId() {
    return id;
  }

  public ALSEntity getAls() {
    return als;
  }

  public void setAls(ALSEntity als) {
    this.als = Objects.requireNonNull(als, "ALS не должна быть null");
  }

  /**
   * Возвращает модуль, на который ссылается позиция ALS.
   *
   * @return единственный связанный модуль
   * @throws IllegalStateException если заполнено не ровно одно поле связи
   */
  public ModuleEntity getModule() {
    int references = (lb == null ? 0 : 1) + (lc == null ? 0 : 1) + (lbc == null ? 0 : 1);
    if (references != 1) {
      throw new IllegalStateException(
          "Позиция ALS должна ссылаться ровно на один модуль LB, LC или LBC");
    }
    if (lb != null) {
      return lb;
    }
    if (lc != null) {
      return lc;
    }
    return lbc;
  }

  /**
   * Устанавливает ссылку на модуль и очищает ссылки остальных типов.
   *
   * @param module модуль LB, LC или LBC
   */
  public void setModule(ModuleEntity module) {
    Objects.requireNonNull(module, "Модуль не должен быть null");
    if (module instanceof LBEntity lbEntity) {
      lb = lbEntity;
      lc = null;
      lbc = null;
    } else if (module instanceof LCEntity lcEntity) {
      lb = null;
      lc = lcEntity;
      lbc = null;
    } else if (module instanceof LBCEntity lbcEntity) {
      lb = null;
      lc = null;
      lbc = lbcEntity;
    } else {
      throw new IllegalArgumentException(
          "Неподдерживаемый тип модуля: " + module.getClass().getName());
    }
  }

  public int getModuleOrder() {
    return moduleOrder;
  }

  /** Устанавливает физический порядковый номер модуля внутри ALS.
   *
   * @param moduleOrder позиция модуля, начиная с нуля
   */
  public void setModuleOrder(int moduleOrder) {
    if (moduleOrder < 0) {
      throw new IllegalArgumentException("Порядковый номер модуля не может быть отрицательным");
    }
    this.moduleOrder = moduleOrder;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ALSModuleEntity that = (ALSModuleEntity) o;
    return id != null && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "ALSModuleEntity{"
        + "id="
        + id
        + ", alsId="
        + (als == null ? null : als.getId())
        + ", moduleId="
        + (lb != null ? lb.getId() : lc != null ? lc.getId() : lbc != null ? lbc.getId() : null)
        + ", moduleOrder="
        + moduleOrder
        + '}';
  }
}
