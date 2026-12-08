package notification.config;
import java.util.ArrayList;
import java.util.List;
import notification.channel.HttpNotificationSender;
import notification.channel.NotificationChannel;
import notification.channel.NotificationChannelSettings;
import notification.channel.NotificationSender;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
/** Создаёт отправителей только для явно включённых каналов с endpoint. */
@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationChannelConfig {
  @Bean
  public List<NotificationSender> notificationSenders(NotificationProperties properties,
      RestClient.Builder builder) {
    List<NotificationSender> senders = new ArrayList<>();
    for (NotificationChannel channel : properties.getEnabledChannels()) {
      NotificationChannelSettings settings = properties.getChannels().get(channel);
      if (settings == null || !settings.isEnabled() || settings.getEndpoint() == null) {
        throw new IllegalStateException("Канал " + channel + " включён, но HTTP endpoint не настроен");
      }
      senders.add(new HttpNotificationSender(channel, builder, settings));
    }
    return List.copyOf(senders);
  }
}
