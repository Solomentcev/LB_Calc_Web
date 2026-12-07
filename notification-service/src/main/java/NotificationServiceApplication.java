package notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа Spring Boot-сервиса обработки событий и отправки уведомлений. */
@SpringBootApplication
public class NotificationServiceApplication {

  /** Создаёт экземпляр конфигурации приложения, управляемый Spring. */
  public NotificationServiceApplication() {}

  /** Запускает приложение Spring Boot. */
  public static void main(String[] args) {
    SpringApplication.run(NotificationServiceApplication.class, args);
  }
}
