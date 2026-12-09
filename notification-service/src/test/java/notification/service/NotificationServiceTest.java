package notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.config.NotificationProperties;
import notification.event.UserEvent;
import notification.event.UserEventType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Проверяет выбор каналов и адресов получателей. */
class NotificationServiceTest {

  @Test
  void process_shouldDispatchEmail() {
    NotificationProperties properties = new NotificationProperties();
    properties.setEnabledChannels(List.of(NotificationChannel.EMAIL));
    NotificationDispatcher dispatcher =
        org.mockito.Mockito.mock(NotificationDispatcher.class);
    NotificationService service =
        new NotificationService(new NotificationTemplateService(), dispatcher, properties);
    UserEvent event =
        new UserEvent(UserEventType.USER_REGISTERED, 7L, "user@example.com");

    service.process(event);

    ArgumentCaptor<NotificationMessage> captor =
        ArgumentCaptor.forClass(NotificationMessage.class);
    verify(dispatcher).dispatch(captor.capture());
    assertEquals(NotificationChannel.EMAIL, captor.getValue().channel());
    assertEquals("user@example.com", captor.getValue().recipient());
    assertEquals(event.getEventId(), captor.getValue().eventId());
  }

  @Test
  void process_shouldUseChannelConfigurationSnapshot() {
    NotificationProperties properties = new NotificationProperties();
    properties.setEnabledChannels(List.of(NotificationChannel.EMAIL));
    NotificationDispatcher dispatcher =
        org.mockito.Mockito.mock(NotificationDispatcher.class);
    NotificationService service =
        new NotificationService(new NotificationTemplateService(), dispatcher, properties);
    properties.setEnabledChannels(List.of(NotificationChannel.SMS));

    service.process(new UserEvent(UserEventType.USER_REGISTERED, 7L, "user@example.com"));

    ArgumentCaptor<NotificationMessage> captor =
        ArgumentCaptor.forClass(NotificationMessage.class);
    verify(dispatcher).dispatch(captor.capture());
    assertEquals(NotificationChannel.EMAIL, captor.getValue().channel());
  }

  @Test
  void process_shouldSkipMissingChannelRecipient() {
    NotificationProperties properties = new NotificationProperties();
    properties.setEnabledChannels(List.of(NotificationChannel.TELEGRAM));
    NotificationDispatcher dispatcher =
        org.mockito.Mockito.mock(NotificationDispatcher.class);

    new NotificationService(new NotificationTemplateService(), dispatcher, properties)
        .process(new UserEvent(UserEventType.USER_REGISTERED, 7L, "user@example.com"));

    verifyNoInteractions(dispatcher);
  }

  @Test
  void process_shouldSkipWhenNoChannelsEnabled() {
    NotificationDispatcher dispatcher =
        org.mockito.Mockito.mock(NotificationDispatcher.class);

    new NotificationService(
            new NotificationTemplateService(),
            dispatcher,
            new NotificationProperties())
        .process(new UserEvent(UserEventType.USER_REGISTERED, 7L, "user@example.com"));

    verifyNoInteractions(dispatcher);
  }
}
