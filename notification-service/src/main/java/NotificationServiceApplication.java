package notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа Spring Boot-сервиса обработки событий и отправки уведомлений.
 *
 * <p>Класс одновременно является конфигурацией Spring и не может быть utility-классом.
 */
@SuppressWarnings("PMD.UseUtilityClass")
@SpringBootApplication
public class NotificationServiceApplication {

  /** Запускает приложение обработки уведомлений.
   *
   * @param args аргументы командной строки
   */
  public static void main(String[] args) {
    SpringApplication.run(NotificationServiceApplication.class, args);
  }
}
