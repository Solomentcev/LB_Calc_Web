package com.lb_calc_web.event;

import java.util.UUID;

/** Событие изменения состояния учётной записи для передачи в сервис уведомлений. */
public class UserEvent {

  private String eventId = UUID.randomUUID().toString();
  private UserEventType type;
  private Long userId;
  private String email;
  private String phone;
  private String telegramChatId;
  private String maxRecipientId;

  /**
   * Создаёт пустое событие для последующего заполнения при десериализации.
   */
  public UserEvent() {
    // Конструктор необходим Jackson для десериализации события.
  }

  /**
   * Создаёт событие с типом, идентификатором пользователя и адресом электронной почты.
   *
   * @param type тип события
   * @param userId идентификатор пользователя
   * @param email адрес электронной почты
   */
  public UserEvent(UserEventType type, Long userId, String email) {
    this.type = type;
    this.userId = userId;
    this.email = email;
  }

  /**
   * Возвращает идентификатор события.
   *
   * @return идентификатор события
   */
  public String getEventId() {
    return eventId;
  }

  /**
   * Устанавливает идентификатор события.
   *
   * @param eventId идентификатор события
   */
  public void setEventId(String eventId) {
    this.eventId = eventId;
  }

  /**
   * Возвращает тип события.
   *
   * @return тип события
   */
  public UserEventType getType() {
    return type;
  }

  /**
   * Устанавливает тип события.
   *
   * @param type тип события
   */
  public void setType(UserEventType type) {
    this.type = type;
  }

  /**
   * Возвращает идентификатор пользователя.
   *
   * @return идентификатор пользователя
   */
  public Long getUserId() {
    return userId;
  }

  /**
   * Устанавливает идентификатор пользователя.
   *
   * @param userId идентификатор пользователя
   */
  public void setUserId(Long userId) {
    this.userId = userId;
  }

  /**
   * Возвращает адрес электронной почты.
   *
   * @return адрес электронной почты
   */
  public String getEmail() {
    return email;
  }

  /**
   * Устанавливает адрес электронной почты.
   *
   * @param email адрес электронной почты
   */
  public void setEmail(String email) {
    this.email = email;
  }

  /**
   * Возвращает номер телефона.
   *
   * @return номер телефона
   */
  public String getPhone() {
    return phone;
  }

  /**
   * Устанавливает номер телефона.
   *
   * @param phone номер телефона
   */
  public void setPhone(String phone) {
    this.phone = phone;
  }

  /**
   * Возвращает идентификатор чата Telegram.
   *
   * @return идентификатор чата Telegram
   */
  public String getTelegramChatId() {
    return telegramChatId;
  }

  /**
   * Устанавливает идентификатор чата Telegram.
   *
   * @param telegramChatId идентификатор чата Telegram
   */
  public void setTelegramChatId(String telegramChatId) {
    this.telegramChatId = telegramChatId;
  }

  /**
   * Возвращает идентификатор получателя в MAX.
   *
   * @return идентификатор получателя в MAX
   */
  public String getMaxRecipientId() {
    return maxRecipientId;
  }

  /**
   * Устанавливает идентификатор получателя в MAX.
   *
   * @param maxRecipientId идентификатор получателя в MAX
   */
  public void setMaxRecipientId(String maxRecipientId) {
    this.maxRecipientId = maxRecipientId;
  }
}
