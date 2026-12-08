package notification.event;

import java.util.UUID;

/** Событие жизненного цикла пользователя, передаваемое через Kafka. */
public class UserEvent {

  private String eventId;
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
    // Конструктор используется при десериализации Kafka-сообщения.
  }

  /**
   * Создаёт событие пользователя с автоматически сформированным идентификатором.
   *
   * @param type тип события
   * @param userId идентификатор пользователя
   * @param email адрес электронной почты
   */
  public UserEvent(UserEventType type, Long userId, String email) {
    this.eventId = UUID.randomUUID().toString();
    this.type = type;
    this.userId = userId;
    this.email = email;
  }

  /** Возвращает идентификатор события. */
  public String getEventId() {
    return eventId;
  }

  /** Устанавливает идентификатор события. */
  public void setEventId(String eventId) {
    this.eventId = eventId;
  }

  /** Возвращает тип события. */
  public UserEventType getType() {
    return type;
  }

  /** Устанавливает тип события. */
  public void setType(UserEventType type) {
    this.type = type;
  }

  /** Возвращает идентификатор пользователя. */
  public Long getUserId() {
    return userId;
  }

  /** Устанавливает идентификатор пользователя. */
  public void setUserId(Long userId) {
    this.userId = userId;
  }

  /** Возвращает адрес электронной почты пользователя. */
  public String getEmail() {
    return email;
  }

  /** Устанавливает адрес электронной почты пользователя. */
  public void setEmail(String email) {
    this.email = email;
  }

  /** Возвращает номер телефона пользователя. */
  public String getPhone() {
    return phone;
  }

  /** Устанавливает номер телефона пользователя. */
  public void setPhone(String phone) {
    this.phone = phone;
  }

  /** Возвращает идентификатор чата Telegram. */
  public String getTelegramChatId() {
    return telegramChatId;
  }

  /** Устанавливает идентификатор чата Telegram. */
  public void setTelegramChatId(String telegramChatId) {
    this.telegramChatId = telegramChatId;
  }

  /** Возвращает идентификатор получателя в MAX. */
  public String getMaxRecipientId() {
    return maxRecipientId;
  }

  /** Устанавливает идентификатор получателя в MAX. */
  public void setMaxRecipientId(String maxRecipientId) {
    this.maxRecipientId = maxRecipientId;
  }
}
