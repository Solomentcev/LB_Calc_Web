package notification.channel;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Отправитель через нормализованный HTTP-шлюз.
 *
 * <p>Шлюз принимает recipient, subject и text; Idempotency-Key равен eventId:CHANNEL.
 */
public class HttpNotificationSender implements NotificationSender {

  private static final Logger logger = LoggerFactory.getLogger(HttpNotificationSender.class);

  private final NotificationChannel channel;
  private final RestClient client;
  private final String bearerToken;

  /**
   * Создаёт отправитель для указанного канала.
   *
   * @param channel канал доставки
   * @param builder построитель HTTP-клиента
   * @param settings настройки канала
   */
  public HttpNotificationSender(
      NotificationChannel channel,
      RestClient.Builder builder,
      NotificationChannelSettings settings) {
    this.channel = channel;
    this.client = builder.clone().baseUrl(settings.getEndpoint().toString()).build();
    this.bearerToken = settings.getBearerToken();
  }

  /** Возвращает канал, к которому привязан отправитель. */
  @Override
  public NotificationChannel channel() {
    return channel;
  }

  /** Отправляет сообщение через настроенный HTTP-шлюз. */
  @Override
  public void send(NotificationMessage message) {
    logger.info(
        "Отправка уведомления: channel={}, userId={}, eventId={}",
        channel,
        message.userId(),
        message.eventId());

    client
        .post()
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> applyHeaders(headers, message))
        .body(
            Map.of(
                "recipient", message.recipient(),
                "subject", message.subject(),
                "text", message.text()))
        .retrieve()
        .toBodilessEntity();
  }

  private void applyHeaders(MultiValueMap<String, String> headers, NotificationMessage message) {
    headers.set("Idempotency-Key", message.eventId() + ":" + channel.name());
    if (bearerToken != null && !bearerToken.isBlank()) {
      headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
    }
  }
}
