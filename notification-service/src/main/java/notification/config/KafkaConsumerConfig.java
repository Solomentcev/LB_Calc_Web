package notification.config;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.web.client.HttpClientErrorException;
/** Настройка повторной обработки Kafka-событий и DLT. */
@Configuration
public class KafkaConsumerConfig {
  private final String topic;
  public KafkaConsumerConfig(@Value("${app.kafka.topic.user-events}") String topic) {
    this.topic = topic;
  }
  /** Выполняет три повтора с интервалом 1 секунда, затем публикует сообщение в DLT. */
  @Bean
  public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
        (ConsumerRecord<?, ?> record, Exception exception) ->
            new org.apache.kafka.common.TopicPartition(topic + ".DLT", record.partition()));
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    handler.addNotRetryableExceptions(IllegalArgumentException.class, HttpClientErrorException.class);
    return handler;
  }
}
