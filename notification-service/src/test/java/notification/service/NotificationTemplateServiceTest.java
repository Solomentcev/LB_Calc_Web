package notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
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

  @Test
  void create_shouldReturnTemplatesForEveryEventType() {
    Map<UserEventType, String> expectedSubjects =
        Map.of(
            UserEventType.USER_REGISTERED, "Регистрация",
            UserEventType.USER_LOGGED_IN, "Вход в систему",
            UserEventType.USER_LOGGED_OUT, "Выход из системы",
            UserEventType.PASSWORD_CHANGED, "Пароль изменён",
            UserEventType.PASSWORD_RESET_REQUESTED, "Сброс пароля",
            UserEventType.EMPLOYEE_CREATED, "Создана учётная запись",
            UserEventType.EMPLOYEE_UPDATED, "Изменение данных");

    expectedSubjects.forEach(
        (type, subject) -> {
          var result = service.create(new UserEvent(type, 1L, "user@example.com"));
          assertEquals(subject, result.subject());
          assertFalse(result.text().isBlank());
        });
  }

}
