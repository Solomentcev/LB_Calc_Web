package notification.config;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import notification.channel.NotificationChannel;
import notification.channel.NotificationChannelSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Настройки включённых каналов уведомлений. */
@ConfigurationProperties(prefix = "app.notifications")
public class NotificationProperties {

  private List<NotificationChannel> enabledChannels = List.of();
  private Map<NotificationChannel, NotificationChannelSettings> channels =
      new EnumMap<>(NotificationChannel.class);

  /** Возвращает список включённых каналов. */
  public List<NotificationChannel> getEnabledChannels() {
    return enabledChannels;
  }

  /** Устанавливает список включённых каналов. */
  public void setEnabledChannels(List<NotificationChannel> channels) {
    enabledChannels = channels == null ? List.of() : List.copyOf(channels);
  }

  /** Возвращает неизменяемую копию настроек каналов доставки. */
  public Map<NotificationChannel, NotificationChannelSettings> getChannels() {
    return Collections.unmodifiableMap(new EnumMap<>(channels));
  }

  /** Устанавливает настройки каналов доставки. */
  public void setChannels(Map<NotificationChannel, NotificationChannelSettings> channels) {
    this.channels = new EnumMap<>(NotificationChannel.class);
    if (channels != null) {
      this.channels.putAll(channels);
    }
  }
}
