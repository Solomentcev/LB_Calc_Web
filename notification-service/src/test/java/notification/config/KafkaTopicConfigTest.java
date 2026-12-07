package notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Проверяет параметры создаваемого топика событий пользователей. */
class KafkaTopicConfigTest {

    @Test
    void userEventsTopic_shouldUseConfiguredNameAndPartitionCount() {
        KafkaTopicConfig configuration = new KafkaTopicConfig("user-events", 3);

        NewTopic topic = configuration.userEventsTopic();

        assertEquals("user-events", topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals(1, topic.replicationFactor());
    }
}
