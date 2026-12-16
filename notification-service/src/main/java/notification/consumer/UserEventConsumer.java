package notification.consumer;

import notification.event.UserEvent;
import notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Kafka-потребитель событий жизненного цикла учётных записей. */
@Component
public class UserEventConsumer {

  private static final Logger logger = LoggerFactory.getLogger(UserEventConsumer.class);

  private final NotificationService notificationService;

  /**
   * Создаёт потребитель событий.
   *
   * @param notificationService сервис обработки уведомлений
   */
  public UserEventConsumer(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  /**
   * Принимает событие Kafka и передаёт его сервису уведомлений.
   *
   * @param event событие пользователя
   */
  @KafkaListener(topics = "${app.kafka.topic.user-events}")
  public void consume(UserEvent event) {
    if (event == null) {
      throw new IllegalArgumentException("Получено пустое событие Kafka");
    }
    logger.info(
        "Получено событие: eventId={}, type={}, userId={}",
        event.getEventId(),
        event.getType(),
        event.getUserId());
    notificationService.process(event);
  }
}
