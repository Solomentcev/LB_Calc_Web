package notification.channel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;




/** Проверяет формирование запросов к Yandex Cloud Postbox. */
class YandexCloudPostboxSenderTest {

  @Test
  void send_shouldBuildPostboxRequestFromNotification() {
    SesV2Client client = Mockito.mock(SesV2Client.class);
    when(client.sendEmail(any(SendEmailRequest.class)))
        .thenReturn(SendEmailResponse.builder().messageId("message-1").build());
    YandexCloudPostboxSender sender =
        new YandexCloudPostboxSender(client, "no-reply@example.com");
    NotificationMessage notification = new NotificationMessage("event-1", 42L,
        NotificationChannel.EMAIL, "user@example.com", "Регистрация",
        "Вы успешно зарегистрировались.");

    sender.send(notification);

    ArgumentCaptor<SendEmailRequest> requestCaptor =
        ArgumentCaptor.forClass(SendEmailRequest.class);
    verify(client).sendEmail(requestCaptor.capture());
    SendEmailRequest request = requestCaptor.getValue();

    assertEquals("no-reply@example.com", request.fromEmailAddress());
    assertEquals(List.of("user@example.com"), request.destination().toAddresses());
    assertEquals("Регистрация", request.content().simple().subject().data());
    assertEquals("UTF-8", request.content().simple().subject().charset());
    assertEquals("Вы успешно зарегистрировались.",
        request.content().simple().body().text().data());
    assertEquals("UTF-8", request.content().simple().body().text().charset());
  }

  @Test
  void channel_shouldReturnEmail() {
    SesV2Client client = Mockito.mock(SesV2Client.class);
    YandexCloudPostboxSender sender =
        new YandexCloudPostboxSender(client, "no-reply@example.com");

    assertEquals(NotificationChannel.EMAIL, sender.channel());
  }
}
