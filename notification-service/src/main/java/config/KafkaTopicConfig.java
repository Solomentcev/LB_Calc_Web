package notification.config;

import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Конфигурация Kafka-топиков, используемых сервисом уведомлений. */
@Configuration
public class KafkaTopicConfig {

  private final String userEventsTopicName;
  private final int userEventsTopicPartitions;

  /** Создаёт конфигурацию топика событий пользователей.
   *
   * @param userEventsTopic имя Kafka-топика
   * @param userEventsTopicPartitions количество разделов топика
   */
  public KafkaTopicConfig(
      @Value("${app.kafka.topic.user-events}") String userEventsTopic,
      @Value("${app.kafka.topic.user-events.partitions}") int userEventsTopicPartitions) {
    this.userEventsTopicName = userEventsTopic;
    this.userEventsTopicPartitions = userEventsTopicPartitions;
  }

  /** Создаёт топик для событий пользователей с настроенным числом разделов. */
  @Bean
  public NewTopic userEventsTopic() {
    return TopicBuilder.name(userEventsTopicName)
        .partitions(userEventsTopicPartitions)
        .replicas(1)
        .configs(Map.of("min.insync.replicas", "1"))
        .build();
  }
}
