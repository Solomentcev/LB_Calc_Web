package notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.channel.NotificationSender;
import notification.event.UserEvent;
import notification.event.UserEventType;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;

/** Проверяет полный путь события от Kafka до отправителя уведомлений. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {
      "spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}",
      "app.kafka.topic.user-events.partitions=1",
      "app.notifications.enabled-channels=EMAIL",
      "app.notifications.channels.email.enabled=true",
      "app.notifications.channels.email.provider=test",
      "app.notifications.channels.email.endpoint=http://localhost"
    })
@Import(KafkaNotificationIntegrationTest.TestSenderConfiguration.class)
class KafkaNotificationIntegrationTest {

  private static final String TOPIC = "notification-service-integration-" + UUID.randomUUID();
  private static final String GROUP_ID = "notification-service-integration-" + UUID.randomUUID();

  @DynamicPropertySource
  static void registerKafkaProperties(DynamicPropertyRegistry registry) {
    registry.add("app.kafka.topic.user-events", () -> TOPIC);
    registry.add("spring.kafka.consumer.group-id", () -> GROUP_ID);
  }

  @Value("${app.kafka.topic.user-events}")
  private String topic;

  @Autowired private KafkaTemplate<Object, Object> kafkaTemplate;

  @Autowired private RecordingNotificationSender sender;

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  @Test
  void consume_shouldSendEmailNotificationToTestSender() throws Exception {
    UserEvent event =
        new UserEvent(UserEventType.USER_REGISTERED, 42L, "integration@example.com");
    event.setEventId("notification-integration-event");

    kafkaTemplate.send(topic, event.getEventId(), event).get(10, TimeUnit.SECONDS);

    NotificationMessage message = sender.messages.poll(15, TimeUnit.SECONDS);

    assertNotNull(message, "Событие Kafka должно дойти до отправителя уведомлений");
    assertEquals(event.getEventId(), message.eventId());
    assertEquals(event.getUserId(), message.userId());
    assertEquals(NotificationChannel.EMAIL, message.channel());
    assertEquals("integration@example.com", message.recipient());
    assertEquals("Регистрация", message.subject());
    assertEquals("Вы успешно зарегистрировались.", message.text());
  }

  @Test
  void consume_shouldRetryThreeTimesAndPublishFailedEventToDeadLetterTopic() {
    sender.failNextAttempts(4);
    UserEvent event =
        new UserEvent(UserEventType.USER_REGISTERED, 44L, "dlt@example.com");
    event.setEventId("notification-dlt-event");

    Properties properties = new Properties();
    properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    properties.put(ConsumerConfig.GROUP_ID_CONFIG, "notification-dlt-test-" + event.getEventId());
    properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    JsonDeserializer<UserEvent> valueDeserializer =
        new JsonDeserializer<>(UserEvent.class, false);
    valueDeserializer.addTrustedPackages("notification.event");

    try (KafkaConsumer<String, UserEvent> dltConsumer =
        new KafkaConsumer<>(properties, new StringDeserializer(), valueDeserializer)) {
      dltConsumer.subscribe(List.of(topic + ".DLT"));
      dltConsumer.poll(Duration.ofMillis(200));

      kafkaTemplate.send(topic, event.getEventId(), event);

      ConsumerRecord<String, UserEvent> deadLetterRecord = null;
      long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
      while (deadLetterRecord == null && System.nanoTime() < deadline) {
        var records = dltConsumer.poll(Duration.ofMillis(500));
        for (ConsumerRecord<String, UserEvent> record : records) {
          if (event.getEventId().equals(record.value().getEventId())) {
            deadLetterRecord = record;
            break;
          }
        }
      }

      assertNotNull(deadLetterRecord, "После трёх повторов событие должно попасть в DLT");
      assertEquals(event.getEventId(), deadLetterRecord.value().getEventId());
      assertEquals(4, sender.invocationCount());
    }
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
    private final AtomicInteger failuresRemaining = new AtomicInteger();
    private final AtomicInteger invocations = new AtomicInteger();

    void failNextAttempts(int attempts) {
      failuresRemaining.set(attempts);
      invocations.set(0);
    }

    int invocationCount() {
      return invocations.get();
    }

    @Override
    public NotificationChannel channel() {
      return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationMessage message) {
      invocations.incrementAndGet();
      if (failuresRemaining.getAndUpdate(value -> Math.max(value - 1, 0)) > 0) {
        throw new IllegalStateException("Тестовая ошибка отправки уведомления");
      }
      messages.add(message);
    }
  }
}
