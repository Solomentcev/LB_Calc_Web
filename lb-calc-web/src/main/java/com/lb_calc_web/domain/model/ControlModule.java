package com.lb_calc_web.domain.model;

import com.lb_calc_web.domain.equipment.Equipment;
import java.util.Map;

/** Общий контракт доменных модулей управления. */
public interface ControlModule {

  /** Возвращает независимую копию конфигурации управляющего модуля.
   *
   * @return независимая копия конфигурации управления
   */
  ControlConfiguration getControlConfiguration();

  /** Заменяет полную конфигурацию управляющего модуля. */
  void setControlConfiguration(ControlConfiguration configuration);

  /** Заменяет функциональные назначения, сохраняя состав оборудования. */
  void setFunctionalConfiguration(FunctionalConfiguration configuration);

  /** Формирует описание функциональных назначений и установленного оборудования. */
  default String getControlDescription() {
    return ModuleTextFormatter.controlDetailsDescription(this);
  }

  /** Возвращает состав оборудования управляющего модуля.
   *
   * @return оборудование и его количество
   */
  Map<Equipment, Integer> getEquipment();

  /** Добавляет оборудование в управляющий модуль.
   *
   * @param equipment добавляемое оборудование
   * @param quantity количество единиц оборудования
   */
  void addEquipment(Equipment equipment, int quantity);

  /** Удаляет указанное оборудование из управляющего модуля.
   *
   * @param equipment удаляемое оборудование
   */
  void removeEquipment(Equipment equipment);

  /** Рассчитывает высоту, занимаемую установленным оборудованием.
   *
   * @return высота оборудования в миллиметрах
   */
  int getEquipmentHeight();
}
