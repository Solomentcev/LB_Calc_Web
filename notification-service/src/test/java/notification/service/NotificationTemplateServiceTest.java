package notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    Map<UserEventType, NotificationTemplateService.NotificationTemplate> expectedTemplates =
        Map.of(
            UserEventType.USER_REGISTERED,
            new NotificationTemplateService.NotificationTemplate(
                "Регистрация", "Вы успешно зарегистрировались."),
            UserEventType.USER_LOGGED_IN,
            new NotificationTemplateService.NotificationTemplate(
                "Вход в систему", "Выполнен вход в вашу учётную запись."),
            UserEventType.USER_LOGGED_OUT,
            new NotificationTemplateService.NotificationTemplate(
                "Выход из системы", "Выполнен выход из вашей учётной записи."),
            UserEventType.PASSWORD_CHANGED,
            new NotificationTemplateService.NotificationTemplate(
                "Пароль изменён", "Пароль вашей учётной записи был изменён."),
            UserEventType.PASSWORD_RESET_REQUESTED,
            new NotificationTemplateService.NotificationTemplate(
                "Сброс пароля", "Получен запрос на сброс пароля."),
            UserEventType.EMPLOYEE_CREATED,
            new NotificationTemplateService.NotificationTemplate(
                "Создана учётная запись",
                "Для вас была создана учётная запись сотрудника."),
            UserEventType.EMPLOYEE_UPDATED,
            new NotificationTemplateService.NotificationTemplate(
                "Изменение данных",
                "Данные вашей учётной записи сотрудника были изменены."));

    expectedTemplates.forEach(
        (type, expected) ->
            assertEquals(expected, service.create(new UserEvent(type, 1L, "user@example.com"))));
  }
}
