package com.lb_calc_web.service.validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Результат прикладной проверки геометрических и структурных ограничений. */
public class ValidationResult {
  private String objectType; // ALS, LB, LC
  private Long objectId;
  private List<ValidationError> errors;
  private LocalDate timestamp;

  /** Создаёт пустой результат проверки с текущей датой. */
  public ValidationResult() {
    this.errors = new ArrayList<>();
    this.timestamp = LocalDate.now();
  }

  /** Создаёт результат проверки для указанного объекта.
   *
   * @param objectType тип проверяемого объекта
   * @param objectId идентификатор проверяемого объекта
   */
  public ValidationResult(String objectType, Long objectId) {
    this();
    this.objectType = objectType;
    this.objectId = objectId;
  }

  /** Добавляет ошибку проверки с фактическим значением и допустимыми границами.
   *
   * @param field проверяемое поле
   * @param message описание ошибки
   * @param actual фактическое значение
   * @param min минимально допустимое значение
   * @param max максимально допустимое значение
   */
  public void addError(String field, String message, Object actual, Object min, Object max) {
    errors.add(new ValidationError(objectType, objectId, field, message, actual, min, max));
  }

  /** Добавляет независимую копию указанной ошибки.
   *
   * @param error ошибка, которую нужно добавить
   */
  public void addError(ValidationError error) {
    errors.add(error.copy());
  }

  /** Добавляет ошибки из другого результата проверки.
   *
   * @param validationResult результат, ошибки которого нужно скопировать
   */
  public void addErrors(ValidationResult validationResult) {
    validationResult.getErrors().forEach(this::addError);
  }

  /** Проверяет, содержит ли результат ошибки.
   *
   * @return true, если ошибок нет
   */
  public boolean isValid() {
    return errors.isEmpty();
  }

  /** Возвращает состояние результата для JavaBean-сериализации. */
  public boolean getValid() {
    return isValid();
  }

  public String getObjectType() {
    return objectType;
  }

  public void setObjectType(String objectType) {
    this.objectType = objectType;
  }

  public Long getObjectId() {
    return objectId;
  }

  /**
   * Устанавливает идентификатор объекта и обновляет его в уже добавленных ошибках.
   *
   * @param objectId идентификатор проверяемого объекта
   */
  public void setObjectId(Long objectId) {
    this.objectId = objectId;
    if (errors != null) {
      errors.forEach(error -> error.setObjectId(objectId));
    }
  }

  /** Возвращает неизменяемый список ошибок проверки. */
  public List<ValidationError> getErrors() {
    return List.copyOf(errors);
  }

  public void setErrors(List<ValidationError> errors) {
    this.errors =
        errors == null
            ? new ArrayList<>()
            : new ArrayList<>(errors.stream().map(ValidationError::copy).toList());
  }

  public LocalDate getTimestamp() {
    return timestamp;
  }

  public void setTimestamp(LocalDate timestamp) {
    this.timestamp = timestamp;
  }

  /** Создаёт независимую копию результата проверки. */
  public ValidationResult copy() {
    ValidationResult copy = new ValidationResult(objectType, objectId);
    copy.setTimestamp(timestamp);
    copy.setErrors(errors);
    return copy;
  }

  /** Возвращает количество ошибок, накопленных в результате проверки. */
  public int getErrorCount() {
    return errors.size();
  }

  @Override
  public String toString() {
    return "ValidationResult{"
        + "valid="
        + isValid()
        + ", objectType='"
        + objectType
        + '\''
        + ", errorCount="
        + errors.size()
        + '}';
  }
}
