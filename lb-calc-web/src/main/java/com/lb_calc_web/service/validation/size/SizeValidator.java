package com.lb_calc_web.service.validation.size;

import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.domain.model.StorageModule;
import com.lb_calc_web.service.validation.ValidationResult;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Единая точка доступа к геометрической валидации доменных моделей.
 *
 * <p>Фасад не зависит от DTO и делегирует проверки специализированным валидаторам модулей, ALS и
 * проекта.
 */
@Component
public class SizeValidator {

  private static final Logger logger = LoggerFactory.getLogger(SizeValidator.class);

  private final ModuleSizeValidator moduleValidator;
  private final ALSSizeValidator alsValidator;
  private final ProjectSizeValidator projectValidator;

  /** Создаёт фасад геометрической валидации модулей, ALS и проектов.
   *
   * @param moduleValidator валидатор отдельных модулей
   * @param alsValidator валидатор агрегата ALS
   * @param projectValidator валидатор проекта
   */
  public SizeValidator(
      ModuleSizeValidator moduleValidator,
      ALSSizeValidator alsValidator,
      ProjectSizeValidator projectValidator) {
    this.moduleValidator = moduleValidator;
    this.alsValidator = alsValidator;
    this.projectValidator = projectValidator;
  }

  /** Возвращает минимальную высоту панели управляющего модуля LC. */
  public int getHeightLcPanelMin() {
    logger.debug("Выполнение метода getHeightLcPanelMin");

    return moduleValidator.getHeightLcPanelMin();
  }

  /** Проверяет попадание числового параметра в допустимый диапазон. */
  public void validateRange(
      ValidationResult result,
      String fieldName,
      long value,
      long min,
      long max,
      String fieldLabel) {
    logger.debug(
        "Выполнение validateRange: resultId={}, fieldName={}, value={}, min={}, max={},"
            + " fieldLabel={}",
        result == null ? null : result.getObjectId(),
        fieldName,
        value,
        min,
        max,
        fieldLabel);

    moduleValidator.validateRange(result, fieldName, value, min, max, fieldLabel);
  }

  /** Проверяет количество ячеек модуля хранения. */
  public void validateLBCellCount(ValidationResult result, StorageModule module) {
    logger.debug(
        "Выполнение validateLBCellCount: resultId={}, moduleId={}",
        result == null ? null : result.getObjectId(),
        module == null ? null : module.getId());

    moduleValidator.validateLBCellCount(result, module);
  }

  /** Выполняет геометрическую проверку модуля хранения LB. */
  public ValidationResult validateLB(LB lb) {
    logger.debug("Выполнение validateLB: lbId={}", lb == null ? null : lb.getId());

    return moduleValidator.validateLB(lb);
  }

  /** Выполняет геометрическую проверку управляющего модуля LC. */
  public ValidationResult validateLC(LC lc) {
    logger.debug("Выполнение validateLC: lcId={}", lc == null ? null : lc.getId());

    return moduleValidator.validateLC(lc);
  }

  /** Выполняет геометрическую проверку комбинированного модуля LBC. */
  public ValidationResult validateLBC(LBC lbc) {
    logger.debug("Выполнение validateLBC: lbcId={}", lbc == null ? null : lbc.getId());

    return moduleValidator.validateLBC(lbc);
  }

  /** Выполняет геометрическую проверку конфигурации ALS. */
  public ValidationResult validateALS(ALS als) {
    logger.debug("Выполнение validateALS: alsId={}", als == null ? null : als.getId());

    return alsValidator.validateALS(als);
  }

  /** Выполняет расширенную проверку ALS и её вложенных модулей. */
  public List<ValidationResult> deepValidateALS(ALS als) {
    logger.debug("Выполнение deepValidateALS: alsId={}", als == null ? null : als.getId());

    return alsValidator.deepValidateALS(als);
  }

  /** Проверяет геометрические ограничения всех конфигураций ALS проекта. */
  public List<ValidationResult> validateProject(Project project) {
    logger.debug(
        "Выполнение validateProject: projectId={}", project == null ? null : project.getId());

    return projectValidator.validateProject(project);
  }
}
