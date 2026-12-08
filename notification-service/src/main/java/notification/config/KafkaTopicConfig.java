package notification.config;

import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Конфигурация Kafka-топиков сервиса уведомлений. */
@Configuration
public class KafkaTopicConfig {

  private final String topic;
  private final int partitions;

  /**
   * Создаёт конфигурацию топиков.
   *
   * @param topic название основного топика
   * @param partitions количество разделов
   */
  public KafkaTopicConfig(
      @Value("${app.kafka.topic.user-events}") String topic,
      @Value("${app.kafka.topic.user-events.partitions}") int partitions) {
    this.topic = topic;
    this.partitions = partitions;
  }

  /** Создаёт основной топик событий пользователей. */
  @Bean
  public NewTopic userEventsTopic() {
    return TopicBuilder.name(topic)
        .partitions(partitions)
        .replicas(1)
        .configs(Map.of("min.insync.replicas", "1"))
        .build();
  }

  /** Создаёт топик для неисправимых сообщений. */
  @Bean
  public NewTopic userEventsDeadLetterTopic() {
    return TopicBuilder.name(topic + ".DLT")
        .partitions(partitions)
        .replicas(1)
        .configs(Map.of("min.insync.replicas", "1"))
        .build();
  }
}
