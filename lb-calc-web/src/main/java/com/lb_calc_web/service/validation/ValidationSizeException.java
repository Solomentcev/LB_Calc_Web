package com.lb_calc_web.service.validation;

/**
 * Сигнализирует о нарушении ограничений при проверке доменной конфигурации.
 *
 * <p>Исключение относится к прикладной валидации и не зависит от HTTP-слоя.
 */
public class ValidationSizeException extends RuntimeException {

  private final ValidationResult validationResult;

  public ValidationSizeException(ValidationResult validationResult) {
    this(validationResult, null);
  }

  /** Сохраняет исходную причину ошибки при преобразовании исключения в результат валидации. */
  public ValidationSizeException(ValidationResult validationResult, Throwable cause) {
    super("Validation failed for " + validationResult.getObjectType(), cause);
    this.validationResult = validationResult;
  }

  public ValidationResult getValidationResult() {
    return validationResult;
  }
}
