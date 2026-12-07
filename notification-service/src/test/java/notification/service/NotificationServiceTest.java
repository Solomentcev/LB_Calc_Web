package notification.service;

import notification.event.UserEvent;
import notification.event.UserEventType;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.mockito.Mockito.verify;

/** Проверяет выбор уведомления для каждого типа события пользователя. */
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private NotificationService notificationService;

    @ParameterizedTest
    @MethodSource("notificationCases")
    void process_shouldSendExpectedNotification(
            UserEventType eventType,
            String expectedSubject,
            String expectedMessage
    ) {
        UserEvent event = new UserEvent(eventType, 42L, EMAIL);

        notificationService.process(event);

        verify(emailNotificationService).send(EMAIL, expectedSubject, expectedMessage);
    }

    private static Stream<Arguments> notificationCases() {
        return Stream.of(
                Arguments.of(UserEventType.USER_REGISTERED,
                        "Регистрация", "Вы успешно зарегистрировались."),
                Arguments.of(UserEventType.USER_LOGGED_IN,
                        "Вход в систему", "Выполнен вход в вашу учетную запись."),
                Arguments.of(UserEventType.USER_LOGGED_OUT,
                        "Выход из системы", "Выполнен выход из вашей учетной записи."),
                Arguments.of(UserEventType.PASSWORD_CHANGED,
                        "Пароль изменён", "Пароль вашей учетной записи был изменён."),
                Arguments.of(UserEventType.PASSWORD_RESET_REQUESTED,
                        "Сброс пароля", "Получен запрос на сброс пароля."),
                Arguments.of(UserEventType.EMPLOYEE_CREATED,
                        "Создана учетная запись", "Для вас была создана учетная запись сотрудника."),
                Arguments.of(UserEventType.EMPLOYEE_UPDATED,
                        "Изменение данных", "Данные вашей учетной записи сотрудника были изменены.")
        );
    }
}
