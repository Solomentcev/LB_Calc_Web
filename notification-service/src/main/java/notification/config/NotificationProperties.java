package notification.config;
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
  public List<NotificationChannel> getEnabledChannels() { return enabledChannels; }
  public void setEnabledChannels(List<NotificationChannel> channels) {
    enabledChannels = channels == null ? List.of() : List.copyOf(channels);
  }
  public Map<NotificationChannel, NotificationChannelSettings> getChannels() { return channels; }
  public void setChannels(Map<NotificationChannel, NotificationChannelSettings> channels) {
    this.channels = new EnumMap<>(NotificationChannel.class);
    if (channels != null) { this.channels.putAll(channels); }
  }
}
