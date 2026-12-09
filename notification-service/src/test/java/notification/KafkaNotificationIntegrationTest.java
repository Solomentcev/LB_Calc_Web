package notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.channel.NotificationSender;
import notification.event.UserEvent;
import notification.event.UserEventType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

/** Проверяет полный путь события от Kafka до отправителя уведомлений. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {
      "spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}",
      "spring.kafka.consumer.group-id=notification-service-integration-${random.uuid}",
      "app.kafka.topic.user-events=notification-service-integration-test",
      "app.kafka.topic.user-events.partitions=1",
      "app.notifications.enabled-channels=EMAIL",
      "app.notifications.channels.email.enabled=true",
      "app.notifications.channels.email.provider=test",
      "app.notifications.channels.email.endpoint=http://localhost"
    })
@Import(KafkaNotificationIntegrationTest.TestSenderConfiguration.class)
class KafkaNotificationIntegrationTest {

  private static final String TOPIC = "notification-service-integration-test";

  @Autowired private KafkaTemplate<Object, Object> kafkaTemplate;

  @Autowired private RecordingNotificationSender sender;

  @Test
  void consume_shouldSendEmailNotificationToTestSender() throws Exception {
    UserEvent event =
        new UserEvent(UserEventType.USER_REGISTERED, 42L, "integration@example.com");
    event.setEventId("notification-integration-event");

    kafkaTemplate.send(TOPIC, event.getEventId(), event).get(10, TimeUnit.SECONDS);

    NotificationMessage message = sender.messages.poll(15, TimeUnit.SECONDS);

    assertNotNull(message, "Событие Kafka должно дойти до отправителя уведомлений");
    assertEquals(event.getEventId(), message.eventId());
    assertEquals(event.getUserId(), message.userId());
    assertEquals(NotificationChannel.EMAIL, message.channel());
    assertEquals("integration@example.com", message.recipient());
    assertEquals("Регистрация", message.subject());
    assertEquals("Вы успешно зарегистрировались.", message.text());
  }

  /** Подменяет внешний Email-шлюз внутрипроцессным тестовым отправителем. */
  @TestConfiguration(proxyBeanMethods = false)
  static class TestSenderConfiguration {

    @Bean
    RecordingNotificationSender recordingNotificationSender() {
      return new RecordingNotificationSender();
    }
  }

  /** Сохраняет отправленные сообщения для проверки интеграционного сценария. */
  static class RecordingNotificationSender implements NotificationSender {

    private final LinkedBlockingQueue<NotificationMessage> messages =
        new LinkedBlockingQueue<>();

    @Override
    public NotificationChannel channel() {
      return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationMessage message) {
      messages.add(message);
    }
  }
}
