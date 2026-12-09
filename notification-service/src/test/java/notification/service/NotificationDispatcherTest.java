package notification.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.channel.NotificationSender;
import org.junit.jupiter.api.Test;

/** Проверяет маршрутизацию сообщений к отправителям. */
class NotificationDispatcherTest {

  @Test
  void dispatch_shouldUseSenderForChannel() {
    NotificationSender sender = org.mockito.Mockito.mock(NotificationSender.class);
    when(sender.channel()).thenReturn(NotificationChannel.EMAIL);
    NotificationDispatcher dispatcher = new NotificationDispatcher(List.of(sender));
    dispatcher.validateSenders();
    NotificationMessage message =
        new NotificationMessage(
            "event-1",
            1L,
            NotificationChannel.EMAIL,
            "user@example.com",
            "Тема",
            "Текст");

    dispatcher.dispatch(message);

    verify(sender).send(message);
  }

  @Test
  void dispatch_shouldRejectMissingSender() {
    NotificationDispatcher dispatcher = new NotificationDispatcher(List.of());
    dispatcher.validateSenders();
    NotificationMessage message =
        new NotificationMessage(
            "event-1",
            1L,
            NotificationChannel.SMS,
            "+79990000000",
            "Тема",
            "Текст");

    assertThrows(IllegalArgumentException.class, () -> dispatcher.dispatch(message));
  }

  @Test
  void validateSenders_shouldRejectDuplicateChannelsAfterConstruction() {
    NotificationSender firstSender = org.mockito.Mockito.mock(NotificationSender.class);
    NotificationSender secondSender = org.mockito.Mockito.mock(NotificationSender.class);
    when(firstSender.channel()).thenReturn(NotificationChannel.EMAIL);
    when(secondSender.channel()).thenReturn(NotificationChannel.EMAIL);
    NotificationDispatcher dispatcher =
        new NotificationDispatcher(List.of(firstSender, secondSender));

    assertThrows(IllegalStateException.class, dispatcher::validateSenders);
  }
}
