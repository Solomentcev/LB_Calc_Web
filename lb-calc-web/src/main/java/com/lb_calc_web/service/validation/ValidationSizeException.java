package com.lb_calc_web.service.validation;

import java.util.Objects;

/**
 * Сигнализирует о нарушении ограничений при проверке доменной конфигурации.
 *
 * <p>Исключение относится к прикладной валидации и не зависит от HTTP-слоя.
 */
public class ValidationSizeException extends RuntimeException {

  private final ValidationResult validationResult;

  /** Создаёт исключение для неуспешного результата проверки.
   *
   * @param validationResult результат валидации с обнаруженными нарушениями
   */
  public ValidationSizeException(ValidationResult validationResult) {
    this(validationResult, null);
  }

  /** Сохраняет исходную причину ошибки при преобразовании исключения в результат валидации. */
  public ValidationSizeException(ValidationResult validationResult, Throwable cause) {
    super(
        "Validation failed for "
            + Objects.requireNonNull(validationResult, "Результат проверки не должен быть null")
                .getObjectType(),
        cause);
    this.validationResult = validationResult.copy();
  }

  public ValidationResult getValidationResult() {
    return validationResult.copy();
  }
}
