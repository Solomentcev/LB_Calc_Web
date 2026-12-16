package notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Настройки подключения к Yandex Cloud Postbox. */
@ConfigurationProperties(prefix = "app.notifications.channels.email.yandex-postbox")
public class YandexPostboxProperties {

  private String endpoint = "https://postbox.cloud.yandex.net";
  private String region = "ru-central1";
  private String fromAddress;
  private String accessKeyId;
  private String secretAccessKey;

  public String getEndpoint() {
    return endpoint;
  }

  public void setEndpoint(String endpoint) {
    this.endpoint = endpoint;
  }

  public String getRegion() {
    return region;
  }

  public void setRegion(String region) {
    this.region = region;
  }

  public String getFromAddress() {
    return fromAddress;
  }

  public void setFromAddress(String fromAddress) {
    this.fromAddress = fromAddress;
  }

  public String getAccessKeyId() {
    return accessKeyId;
  }

  public void setAccessKeyId(String accessKeyId) {
    this.accessKeyId = accessKeyId;
  }

  public String getSecretAccessKey() {
    return secretAccessKey;
  }

  public void setSecretAccessKey(String secretAccessKey) {
    this.secretAccessKey = secretAccessKey;
  }
}
