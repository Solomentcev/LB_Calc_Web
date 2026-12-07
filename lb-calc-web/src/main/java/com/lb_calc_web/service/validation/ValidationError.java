package com.lb_calc_web.service.validation;

/** Описание одного нарушения, обнаруженного валидатором. */
public class ValidationError {
  private String objectType; // ALS, LB, LC
  private Long objectId; // ID объекта, если применимо
  private String field;
  private String message;
  private Object actualValue;
  private Object minValue;
  private Object maxValue;

  /** Конструктор без аргументов для создания экземпляра средствами фреймворка. */
  public ValidationError() {
    // Конструктор используется при формировании ответа валидации.
  }

  /** Создаёт описание ошибки проверки отдельного поля.
   *
   * @param field имя проверенного поля
   * @param message описание нарушения
   * @param actualValue фактическое значение
   * @param minValue минимально допустимое значение
   * @param maxValue максимально допустимое значение
   */
  public ValidationError(
      String field, String message, Object actualValue, Object minValue, Object maxValue) {
    this.field = field;
    this.message = message;
    this.actualValue = actualValue;
    this.minValue = minValue;
    this.maxValue = maxValue;
  }

  /** Создаёт описание ошибки с привязкой к проверяемому объекту.
   *
   * @param objectType тип проверенного объекта
   * @param objectId идентификатор объекта
   * @param field имя проверенного поля
   * @param message описание нарушения
   * @param actualValue фактическое значение
   * @param minValue минимально допустимое значение
   * @param maxValue максимально допустимое значение
   */
  public ValidationError(
      String objectType,
      Long objectId,
      String field,
      String message,
      Object actualValue,
      Object minValue,
      Object maxValue) {
    this.objectType = objectType;
    this.objectId = objectId;
    this.field = field;
    this.message = message;
    this.actualValue = actualValue;
    this.minValue = minValue;
    this.maxValue = maxValue;
  }

  // Getters and Setters
  public String getField() {
    return field;
  }

  public void setField(String field) {
    this.field = field;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public Object getActualValue() {
    return actualValue;
  }

  public void setActualValue(Object actualValue) {
    this.actualValue = actualValue;
  }

  public Object getMinValue() {
    return minValue;
  }

  public void setMinValue(Object minValue) {
    this.minValue = minValue;
  }

  public Object getMaxValue() {
    return maxValue;
  }

  public void setMaxValue(Object maxValue) {
    this.maxValue = maxValue;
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

  public void setObjectId(Long objectId) {
    this.objectId = objectId;
  }

  /** Создаёт независимую копию ошибки валидации. */
  ValidationError copy() {
    return new ValidationError(
        objectType, objectId, field, message, actualValue, minValue, maxValue);
  }
}
