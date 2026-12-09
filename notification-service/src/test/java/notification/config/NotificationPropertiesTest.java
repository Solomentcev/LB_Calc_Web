package notification.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.EnumMap;
import java.util.Map;
import notification.channel.NotificationChannel;
import notification.channel.NotificationChannelSettings;
import org.junit.jupiter.api.Test;

/** Проверяет изоляцию внутренних настроек каналов уведомлений. */
class NotificationPropertiesTest {

  @Test
  void getChannels_shouldReturnUnmodifiableCopy() {
    NotificationProperties properties = new NotificationProperties();
    Map<NotificationChannel, NotificationChannelSettings> source =
        new EnumMap<>(NotificationChannel.class);
    properties.setChannels(source);
    source.clear();

    Map<NotificationChannel, NotificationChannelSettings> channels = properties.getChannels();

    assertEquals(Map.of(), channels);
    assertThrows(
        UnsupportedOperationException.class,
        () -> channels.put(NotificationChannel.EMAIL, null));
  }
}
