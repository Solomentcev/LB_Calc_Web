package notification.channel;
import java.net.URI;
/** Настройки HTTP-шлюза отдельного канала. */
public class NotificationChannelSettings {
  private boolean enabled;
  private URI endpoint;
  private String bearerToken;
  public boolean isEnabled() { return enabled; }
  public void setEnabled(boolean enabled) { this.enabled = enabled; }
  public URI getEndpoint() { return endpoint; }
  public void setEndpoint(URI endpoint) { this.endpoint = endpoint; }
  public String getBearerToken() { return bearerToken; }
  public void setBearerToken(String bearerToken) { this.bearerToken = bearerToken; }
}
