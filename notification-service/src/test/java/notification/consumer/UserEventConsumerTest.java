package notification.consumer;

import notification.event.UserEvent;
import notification.event.UserEventType;
import notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

/** Проверяет передачу Kafka-событий в сервис уведомлений. */
@ExtendWith(MockitoExtension.class)
class UserEventConsumerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private UserEventConsumer userEventConsumer;

    @Test
    void consume_shouldDelegateEventToNotificationService() {
        UserEvent event = new UserEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");

        userEventConsumer.consume(event);

        verify(notificationService).process(event);
    }
}
