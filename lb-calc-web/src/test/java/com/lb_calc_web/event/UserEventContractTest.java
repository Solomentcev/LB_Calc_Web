package com.lb_calc_web.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;

/** Проверяет совместимость JSON-контракта события с сервисом уведомлений. */
class UserEventContractTest {

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  void eventType_shouldMatchSharedContract() {
    assertEquals(
        Set.of(
            UserEventType.USER_REGISTERED,
            UserEventType.USER_LOGGED_IN,
            UserEventType.USER_LOGGED_OUT,
            UserEventType.PASSWORD_CHANGED,
            UserEventType.PASSWORD_RESET_REQUESTED,
            UserEventType.EMPLOYEE_CREATED,
            UserEventType.EMPLOYEE_UPDATED),
        Set.of(UserEventType.values()));
  }

  @Test
  void event_shouldSerializeUsingNotificationServiceContract() throws Exception {
    UserEvent event = new UserEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");
    event.setEventId("contract-event-1");
    event.setPhone("+79990000000");
    event.setTelegramChatId("telegram-42");
    event.setMaxRecipientId("max-42");

    JsonNode json = objectMapper.readTree(objectMapper.writeValueAsBytes(event));

    assertEquals(
        Set.of("eventId", "type", "userId", "email", "phone", "telegramChatId", "maxRecipientId"),
        StreamSupport.stream(
                java.util.Spliterators.spliteratorUnknownSize(
                    json.fieldNames(), java.util.Spliterator.ORDERED),
                false)
            .collect(Collectors.toSet()));
    assertEquals("contract-event-1", json.get("eventId").asText());
    assertEquals("USER_REGISTERED", json.get("type").asText());
    assertEquals(42L, json.get("userId").asLong());
    assertEquals("user@example.com", json.get("email").asText());
    assertEquals("+79990000000", json.get("phone").asText());
    assertEquals("telegram-42", json.get("telegramChatId").asText());
    assertEquals("max-42", json.get("maxRecipientId").asText());
  }

  @Test
  void event_shouldDeserializeNotificationServiceContract() throws Exception {
    String payload =
        """
        {
          "eventId": "contract-event-2",
          "type": "PASSWORD_CHANGED",
          "userId": 43,
          "email": "user@example.com",
          "phone": "+79990000001",
          "telegramChatId": "telegram-43",
          "maxRecipientId": "max-43"
        }
        """;

    UserEvent event = objectMapper.readValue(payload, UserEvent.class);

    assertNotNull(event);
    assertEquals("contract-event-2", event.getEventId());
    assertEquals(UserEventType.PASSWORD_CHANGED, event.getType());
    assertEquals(43L, event.getUserId());
    assertEquals("user@example.com", event.getEmail());
    assertEquals("+79990000001", event.getPhone());
    assertEquals("telegram-43", event.getTelegramChatId());
    assertEquals("max-43", event.getMaxRecipientId());
  }
}
