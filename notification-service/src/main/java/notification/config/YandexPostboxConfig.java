package notification.config;

import java.net.URI;
import notification.channel.NotificationSender;
import notification.channel.YandexCloudPostboxSender;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;

/** Создаёт отправителя Email через Yandex Cloud Postbox. */
@Configuration
@ConditionalOnExpression(
    "'${app.notifications.channels.email.enabled:false}' == 'true' "
        + "and '${app.notifications.channels.email.provider:http}' == 'yandex-postbox'")
public class YandexPostboxConfig {

  /** Создаёт AWS SESv2-клиент для доступа к Yandex Cloud Postbox. */
  @Bean(destroyMethod = "close")
  public SesV2Client yandexPostboxClient(YandexPostboxProperties properties) {
    requireValue(properties.getAccessKeyId(),
        "NOTIFICATION_EMAIL_YANDEX_POSTBOX_ACCESS_KEY_ID");
    requireValue(properties.getSecretAccessKey(),
        "NOTIFICATION_EMAIL_YANDEX_POSTBOX_SECRET_ACCESS_KEY");

    return SesV2Client.builder()
        .endpointOverride(URI.create(properties.getEndpoint()))
        .region(Region.of(properties.getRegion()))
        .credentialsProvider(StaticCredentialsProvider.create(
            AwsBasicCredentials.create(properties.getAccessKeyId(),
                properties.getSecretAccessKey())))
        .build();
  }

  /** Создаёт отправитель электронной почты через Postbox. */
  @Bean
  public NotificationSender yandexPostboxSender(SesV2Client client,
      YandexPostboxProperties properties) {
    requireValue(properties.getFromAddress(), "NOTIFICATION_EMAIL_YANDEX_POSTBOX_FROM");
    return new YandexCloudPostboxSender(client, properties.getFromAddress());
  }

  private void requireValue(String value, String propertyName) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Не задан обязательный параметр " + propertyName);
    }
  }
}
