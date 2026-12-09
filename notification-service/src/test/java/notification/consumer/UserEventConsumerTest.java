package notification.consumer;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

import notification.event.UserEvent;
import notification.event.UserEventType;
import notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;




/** Проверяет валидацию и передачу Kafka-событий. */
class UserEventConsumerTest {

  @Test
  void consume_shouldDelegateValidEvent() {
    NotificationService service = Mockito.mock(NotificationService.class);
    UserEventConsumer consumer = new UserEventConsumer(service);
    UserEvent event = new UserEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");
    consumer.consume(event);
    verify(service).process(event);
  }

  @Test
  void consume_shouldRejectNullEvent() {
    UserEventConsumer consumer = new UserEventConsumer(
        Mockito.mock(NotificationService.class));
    assertThrows(IllegalArgumentException.class, () -> consumer.consume(null));
  }
}
