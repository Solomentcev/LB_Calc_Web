package notification.config;

import notification.channel.HttpNotificationSender;
import notification.channel.NotificationChannel;
import notification.channel.NotificationChannelSettings;
import notification.channel.NotificationSender;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Создаёт HTTP-отправителей для каналов и проверяет их конфигурацию. */
@Configuration
public class NotificationChannelConfig {

  /**
   * Создаёт HTTP-отправитель Email.
   *
   * @param properties настройки уведомлений
   * @param builder построитель HTTP-клиента
   * @return отправитель Email
   */
  @Bean
  @ConditionalOnExpression(
      "'${app.notifications.channels.email.enabled:false}' == 'true' "
          + "and '${app.notifications.channels.email.provider:http}' == 'http'")
  public NotificationSender emailSender(
      NotificationProperties properties,
      RestClient.Builder builder) {
    return createSender(NotificationChannel.EMAIL, properties, builder);
  }

  /**
   * Создаёт HTTP-отправитель SMS.
   *
   * @param properties настройки уведомлений
   * @param builder построитель HTTP-клиента
   * @return отправитель SMS
   */
  @Bean
  @ConditionalOnProperty(
      prefix = "app.notifications.channels.sms",
      name = "enabled",
      havingValue = "true")
  public NotificationSender smsSender(
      NotificationProperties properties,
      RestClient.Builder builder) {
    return createSender(NotificationChannel.SMS, properties, builder);
  }

  /**
   * Создаёт HTTP-отправитель Telegram.
   *
   * @param properties настройки уведомлений
   * @param builder построитель HTTP-клиента
   * @return отправитель Telegram
   */
  @Bean
  @ConditionalOnProperty(
      prefix = "app.notifications.channels.telegram",
      name = "enabled",
      havingValue = "true")
  public NotificationSender telegramSender(
      NotificationProperties properties,
      RestClient.Builder builder) {
    return createSender(NotificationChannel.TELEGRAM, properties, builder);
  }

  /**
   * Создаёт HTTP-отправитель MAX.
   *
   * @param properties настройки уведомлений
   * @param builder построитель HTTP-клиента
   * @return отправитель MAX
   */
  @Bean
  @ConditionalOnProperty(
      prefix = "app.notifications.channels.max",
      name = "enabled",
      havingValue = "true")
  public NotificationSender maxSender(
      NotificationProperties properties,
      RestClient.Builder builder) {
    return createSender(NotificationChannel.MAX, properties, builder);
  }

  /**
   * Проверяет наличие настроек для всех включённых каналов.
   *
   * @param properties настройки уведомлений
   * @return компонент проверки конфигурации при запуске
   */
  @Bean
  public SmartLifecycle validateNotificationChannels(NotificationProperties properties) {
    return new SmartLifecycle() {
      private boolean running;

      @Override
      public void start() {
        for (NotificationChannel channel : properties.getEnabledChannels()) {
          NotificationChannelSettings settings = properties.getChannels().get(channel);
          if (settings == null || !settings.isEnabled()) {
            throw new IllegalStateException(
                "Канал " + channel + " включён, но не настроен");
          }
          if (channel == NotificationChannel.EMAIL
              && "yandex-postbox".equals(settings.getProvider())) {
            continue;
          }
          if (settings.getEndpoint() == null || !settings.getEndpoint().isAbsolute()) {
            throw new IllegalStateException(
                "Канал " + channel + " включён, но endpoint не настроен или некорректен");
          }
        }
        running = true;
      }

      @Override
      public void stop() {
        running = false;
      }

      @Override
      public boolean isRunning() {
        return running;
      }
    };
  }

  private NotificationSender createSender(
      NotificationChannel channel,
      NotificationProperties properties,
      RestClient.Builder builder) {
    NotificationChannelSettings settings = properties.getChannels().get(channel);
    if (settings == null || settings.getEndpoint() == null
        || !settings.getEndpoint().isAbsolute()) {
      throw new IllegalStateException(
          "Не задан корректный endpoint для канала " + channel);
    }
    return new HttpNotificationSender(channel, builder, settings);
  }
}
