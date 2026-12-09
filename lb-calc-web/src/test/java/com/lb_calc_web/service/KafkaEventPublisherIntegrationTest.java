package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lb_calc_web.event.UserEvent;
import com.lb_calc_web.event.UserEventType;
import com.lb_calc_web.security.EmployeeUserDetailsService;
import com.lb_calc_web.security.jwt.JwtService;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Проверяет публикацию события AuthService в реальный Kafka-топик. */
class KafkaEventPublisherIntegrationTest {

  @Test
  void publishEvent_shouldSendJsonEventToKafka() throws Exception {
    String bootstrapServers =
        System.getenv().getOrDefault("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092");
    String topic = "lb-calc-web-event-integration-" + UUID.randomUUID();

    Map<String, Object> adminProperties = new HashMap<>();
    adminProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

    try (AdminClient adminClient = AdminClient.create(adminProperties)) {
      adminClient
          .createTopics(List.of(new NewTopic(topic, 1, (short) 1)))
          .all()
          .get(10, TimeUnit.SECONDS);

      Properties consumerProperties = new Properties();
      consumerProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
      consumerProperties.put(
          ConsumerConfig.GROUP_ID_CONFIG, "lb-calc-web-event-test-" + UUID.randomUUID());
      consumerProperties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

      try (KafkaConsumer<String, String> consumer =
          new KafkaConsumer<>(
              consumerProperties, new StringDeserializer(), new StringDeserializer())) {
        consumer.subscribe(List.of(topic));
        consumer.poll(Duration.ofMillis(200));

        Map<String, Object> producerProperties = new HashMap<>();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        JsonSerializer<UserEvent> valueSerializer = new JsonSerializer<>();
        valueSerializer.setAddTypeInfo(false);
        DefaultKafkaProducerFactory<String, UserEvent> producerFactory =
            new DefaultKafkaProducerFactory<>(
                producerProperties, new StringSerializer(), valueSerializer);

        try {
          KafkaTemplate<String, UserEvent> kafkaTemplate = new KafkaTemplate<>(producerFactory);
          AuthService authService =
              new AuthService(
                  Mockito.mock(EmployeeService.class),
                  Mockito.mock(EmployeeUserDetailsService.class),
                  Mockito.mock(PasswordEncoder.class),
                  Mockito.mock(JwtService.class),
                  kafkaTemplate,
                  topic);

          authService.publishEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");

          ConsumerRecord<String, String> receivedRecord = null;
          long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
          while (receivedRecord == null && System.nanoTime() < deadline) {
            var records = consumer.poll(Duration.ofMillis(500));
            for (ConsumerRecord<String, String> record : records) {
              receivedRecord = record;
              break;
            }
          }

          assertNotNull(receivedRecord, "Событие должно быть опубликовано в Kafka");
          assertEquals("42", receivedRecord.key());

          JsonNode event = new ObjectMapper().readTree(receivedRecord.value());
          assertFalse(event.path("eventId").asText().isBlank());
          assertEquals("USER_REGISTERED", event.path("type").asText());
          assertEquals(42L, event.path("userId").asLong());
          assertEquals("user@example.com", event.path("email").asText());
        } finally {
          producerFactory.destroy();
        }
      } finally {
        adminClient.deleteTopics(List.of(topic)).all().get(10, TimeUnit.SECONDS);
      }
    }
  }
}
