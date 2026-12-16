package notification.channel;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

/** Проверяет HTTP-контракт отправителя уведомлений. */
class HttpNotificationSenderTest {

  @Test
  void send_shouldPostNotificationWithAuthenticationAndIdempotencyHeaders() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    HttpNotificationSender sender =
        new HttpNotificationSender(
            NotificationChannel.EMAIL,
            builder,
            settings("https://gateway.example.test/notifications", "test-token"));

    server
        .expect(requestTo("https://gateway.example.test/notifications"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
        .andExpect(header("Authorization", "Bearer test-token"))
        .andExpect(header("Idempotency-Key", "event-1:EMAIL"))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "recipient": "user@example.com",
                      "subject": "Регистрация",
                      "text": "Вы успешно зарегистрировались."
                    }
                    """))
        .andRespond(withSuccess());

    sender.send(
        new NotificationMessage(
            "event-1",
            42L,
            NotificationChannel.EMAIL,
            "user@example.com",
            "Регистрация",
            "Вы успешно зарегистрировались."));

    server.verify();
  }

  @Test
  void send_shouldPropagateServerError() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    HttpNotificationSender sender =
        new HttpNotificationSender(
            NotificationChannel.SMS,
            builder,
            settings("https://gateway.example.test/sms", null));
    server
        .expect(requestTo("https://gateway.example.test/sms"))
        .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

    assertThrows(
        HttpServerErrorException.class,
        () ->
            sender.send(
                new NotificationMessage(
                    "event-2", 43L, NotificationChannel.SMS, "+79990000000", "Тема", "Текст")));

    server.verify();
  }

  private NotificationChannelSettings settings(String endpoint, String token) {
    NotificationChannelSettings settings = new NotificationChannelSettings();
    settings.setEndpoint(URI.create(endpoint));
    settings.setBearerToken(token);
    return settings;
  }
}
