package notification.service;

import java.util.List;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.config.NotificationProperties;
import notification.event.UserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Преобразует событие в сообщения для включённых каналов. */
@Service
public class NotificationService {

  private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

  private final NotificationTemplateService templates;
  private final NotificationDispatcher dispatcher;
  private final List<NotificationChannel> enabledChannels;

  /**
   * Создаёт сервис обработки уведомлений.
   *
   * @param templates сервис подготовки шаблонов
   * @param dispatcher маршрутизатор отправки
   * @param properties настройки каналов
   */
  public NotificationService(
      NotificationTemplateService templates,
      NotificationDispatcher dispatcher,
      NotificationProperties properties) {
    this.templates = templates;
    this.dispatcher = dispatcher;
    this.enabledChannels = List.copyOf(properties.getEnabledChannels());
  }

  /**
   * Обрабатывает событие и отправляет уведомления по включённым каналам.
   *
   * @param event событие пользователя
   */
  public void process(UserEvent event) {
    validate(event);
    if (enabledChannels.isEmpty()) {
      logger.warn(
          "Каналы уведомлений не включены, событие пропущено: eventId={}",
          event.getEventId());
      return;
    }
    NotificationTemplateService.NotificationTemplate template = templates.create(event);
    for (NotificationChannel channel : enabledChannels) {
      String recipient = resolveRecipient(event, channel);
      if (recipient == null || recipient.isBlank()) {
        logger.warn(
            "Нет адреса получателя: channel={}, userId={}, eventId={}",
            channel,
            event.getUserId(),
            event.getEventId());
        continue;
      }
      dispatcher.dispatch(
          new NotificationMessage(
              event.getEventId(),
              event.getUserId(),
              channel,
              recipient,
              template.subject(),
              template.text()));
    }
  }

  private void validate(UserEvent event) {
    if (event == null
        || event.getType() == null
        || event.getUserId() == null
        || event.getEventId() == null
        || event.getEventId().isBlank()) {
      throw new IllegalArgumentException(
          "Событие должно содержать eventId, type и userId");
    }
  }

  private String resolveRecipient(UserEvent event, NotificationChannel channel) {
    return switch (channel) {
      case EMAIL -> event.getEmail();
      case SMS -> event.getPhone();
      case TELEGRAM -> event.getTelegramChatId();
      case MAX -> event.getMaxRecipientId();
    };
  }
}
