package notification.service;

import notification.event.UserEvent;
import org.springframework.stereotype.Service;

/** Формирует содержание уведомления по типу пользовательского события. */
@Service
public class NotificationTemplateService {

  /**
   * Создаёт шаблон уведомления для события.
   *
   * @param event событие пользователя
   * @return тема и текст уведомления
   */
  public NotificationTemplate create(UserEvent event) {
    if (event == null || event.getType() == null) {
      throw new IllegalArgumentException("Событие и его тип обязательны");
    }
    return switch (event.getType()) {
      case USER_REGISTERED ->
          new NotificationTemplate("Регистрация", "Вы успешно зарегистрировались.");
      case USER_LOGGED_IN ->
          new NotificationTemplate(
              "Вход в систему", "Выполнен вход в вашу учётную запись.");
      case USER_LOGGED_OUT ->
          new NotificationTemplate(
              "Выход из системы", "Выполнен выход из вашей учётной записи.");
      case PASSWORD_CHANGED ->
          new NotificationTemplate(
              "Пароль изменён", "Пароль вашей учётной записи был изменён.");
      case PASSWORD_RESET_REQUESTED ->
          new NotificationTemplate("Сброс пароля", "Получен запрос на сброс пароля.");
      case EMPLOYEE_CREATED ->
          new NotificationTemplate(
              "Создана учётная запись",
              "Для вас была создана учётная запись сотрудника.");
      case EMPLOYEE_UPDATED ->
          new NotificationTemplate(
              "Изменение данных",
              "Данные вашей учётной записи сотрудника были изменены.");
    };
  }

  /** Содержит тему и текст подготовленного уведомления. */
  public record NotificationTemplate(String subject, String text) {
  }
}
