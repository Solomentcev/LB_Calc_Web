package notification.event;

/** Сообщение о событии пользователя, передаваемое через Kafka.
 *
 * <p>Модель намеренно содержит только данные для сериализации и десериализации сообщений.
 */
@SuppressWarnings("PMD.DataClass")
public class UserEvent {

  private UserEventType type;
  private Long userId;
  private String email;

  /** Создаёт пустое событие для десериализации сообщения Kafka. */
  @SuppressWarnings("PMD.UncommentedEmptyConstructor")
  public UserEvent() {}

  /** Создаёт событие пользователя с типом, идентификатором и адресом.
   *
   * @param type тип события
   * @param userId идентификатор пользователя
   * @param email адрес электронной почты пользователя
   */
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
