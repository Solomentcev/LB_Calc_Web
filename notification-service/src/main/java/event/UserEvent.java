package notification.event;

/** Сообщение о событии пользователя, передаваемое через Kafka. */
public class UserEvent {

  private UserEventType type;
  private Long userId;
  private String email;

  /** Создаёт пустое сообщение для десериализации Jackson. */
  public UserEvent() {}

  /** Создаёт сообщение о событии пользователя. */
  public UserEvent(UserEventType type, Long userId, String email) {
    this.type = type;
    this.userId = userId;
    this.email = email;
  }

  public UserEventType getType() {
    return type;
  }

  public void setType(UserEventType type) {
    this.type = type;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }
}
