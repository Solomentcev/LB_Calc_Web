package notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import notification.event.UserEvent;
import notification.event.UserEventType;
import org.junit.jupiter.api.Test;

/** Проверяет формирование шаблонов уведомлений. */
class NotificationTemplateServiceTest {

  private final NotificationTemplateService service = new NotificationTemplateService();

  @Test
  void create_shouldReturnRegistrationTemplate() {
    var result =
        service.create(new UserEvent(UserEventType.USER_REGISTERED, 1L, "a@b.ru"));

    assertEquals("Регистрация", result.subject());
    assertEquals("Вы успешно зарегистрировались.", result.text());
  }

  @Test
  void create_shouldRejectEventWithoutType() {
    assertThrows(IllegalArgumentException.class, () -> service.create(new UserEvent()));
  }
}
