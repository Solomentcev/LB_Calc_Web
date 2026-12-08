package notification.event;

/** Событие жизненного цикла пользователя, передаваемое через Kafka. */
public class UserEvent {

  private String eventId;
  private UserEventType type;
  private Long userId;
  private String email;
  private String phone;
  private String telegramChatId;
  private String maxRecipientId;

  /** Конструктор для Jackson. */
  public UserEvent() {
    // Конструктор используется при десериализации Kafka-сообщения.
  }

  public UserEvent(UserEventType type, Long userId, String email) {
    this.eventId = java.util.UUID.randomUUID().toString();
    this.type = type;
    this.userId = userId;
    this.email = email;
  }

  public String getEventId() { return eventId; }
  public void setEventId(String eventId) { this.eventId = eventId; }
  public UserEventType getType() { return type; }
  public void setType(UserEventType type) { this.type = type; }
  public Long getUserId() { return userId; }
  public void setUserId(Long userId) { this.userId = userId; }
  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }
  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }
  public String getTelegramChatId() { return telegramChatId; }
  public void setTelegramChatId(String telegramChatId) { this.telegramChatId = telegramChatId; }
  public String getMaxRecipientId() { return maxRecipientId; }
  public void setMaxRecipientId(String maxRecipientId) { this.maxRecipientId = maxRecipientId; }
}
