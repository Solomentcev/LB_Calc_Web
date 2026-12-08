package notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Точка входа сервиса обработки и доставки уведомлений. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class NotificationServiceApplication {

  private NotificationServiceApplication() {
  }

  /**
   * Запускает сервис уведомлений.
   *
   * @param args аргументы командной строки
   */
  public static void main(String[] args) {
    SpringApplication.run(NotificationServiceApplication.class, args);
  }
}
