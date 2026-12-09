package notification.channel;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Body;
import software.amazon.awssdk.services.sesv2.model.Content;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.Message;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;

/** Отправляет Email через AWS SESv2-совместимый API Yandex Cloud Postbox. */
public class YandexCloudPostboxSender implements NotificationSender {

  private static final Logger logger =
      LoggerFactory.getLogger(YandexCloudPostboxSender.class);
  private static final String UTF_8 = "UTF-8";

  private final SesV2Client client;
  private final String fromAddress;

  /**
   * Создаёт отправитель через Yandex Cloud Postbox.
   *
   * @param client клиент SESv2, потокобезопасный клиент AWS SDK
   * @param fromAddress адрес отправителя
   */
  @SuppressFBWarnings(
      value = "EI_EXPOSE_REP2",
      justification =
          "Клиент AWS SDK потокобезопасен и внедряется как общая зависимость; "
              + "его копирование не предусмотрено.")
  public YandexCloudPostboxSender(SesV2Client client, String fromAddress) {
    this.client = client;
    this.fromAddress = fromAddress;
  }

  /** Возвращает канал Email. */
  @Override
  public NotificationChannel channel() {
    return NotificationChannel.EMAIL;
  }

  /** Отправляет письмо через Yandex Cloud Postbox. */
  @Override
  public void send(NotificationMessage notification) {
    SendEmailResponse response = client.sendEmail(buildRequest(notification));
    logger.info(
        "Yandex Cloud Postbox принял письмо: userId={}, eventId={}, messageId={}",
        notification.userId(),
        notification.eventId(),
        response.messageId());
  }

  private SendEmailRequest buildRequest(NotificationMessage notification) {
    Content subject =
        Content.builder()
            .data(notification.subject())
            .charset(UTF_8)
            .build();
    Content text =
        Content.builder()
            .data(notification.text())
            .charset(UTF_8)
            .build();
    Message message =
        Message.builder()
            .subject(subject)
            .body(Body.builder().text(text).build())
            .build();

    return SendEmailRequest.builder()
        .fromEmailAddress(fromAddress)
        .destination(Destination.builder().toAddresses(notification.recipient()).build())
        .content(EmailContent.builder().simple(message).build())
        .build();
  }
}
