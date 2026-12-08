package notification.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import notification.channel.NotificationChannel;
import notification.channel.NotificationMessage;
import notification.channel.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Маршрутизирует сообщение к отправителю соответствующего канала. */
@Service
public class NotificationDispatcher {

  private static final Logger logger =
      LoggerFactory.getLogger(NotificationDispatcher.class);

  private final Map<NotificationChannel, NotificationSender> senders;

  /**
   * Регистрирует отправителей по поддерживаемым каналам.
   *
   * @param senders доступные отправители
   */
  public NotificationDispatcher(List<NotificationSender> senders) {
    this.senders = new EnumMap<>(NotificationChannel.class);
    for (NotificationSender sender : senders) {
      if (this.senders.put(sender.channel(), sender) != null) {
        throw new IllegalStateException(
            "Повторно зарегистрирован канал " + sender.channel());
      }
    }
  }

  /**
   * Передаёт сообщение отправителю выбранного канала.
   *
   * @param message сообщение для доставки
   */
  public void dispatch(NotificationMessage message) {
    NotificationSender sender = senders.get(message.channel());
    if (sender == null) {
      throw new IllegalArgumentException(
          "Для канала " + message.channel() + " нет отправителя");
    }
    sender.send(message);
    logger.info(
        "Уведомление передано шлюзу: channel={}, userId={}, eventId={}",
        message.channel(),
        message.userId(),
        message.eventId());
  }
}
