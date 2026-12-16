package notification.service;

import jakarta.annotation.PostConstruct;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
  private final Set<NotificationChannel> duplicateChannels;

  /**
   * Регистрирует отправителей по поддерживаемым каналам.
   *
   * @param availableSenders доступные отправители
   */
  public NotificationDispatcher(List<NotificationSender> availableSenders) {
    Map<NotificationChannel, NotificationSender> registeredSenders =
        new EnumMap<>(NotificationChannel.class);
    Set<NotificationChannel> duplicates = EnumSet.noneOf(NotificationChannel.class);
    for (NotificationSender sender : availableSenders) {
      NotificationChannel channel = sender.channel();
      if (registeredSenders.putIfAbsent(channel, sender) != null) {
        duplicates.add(channel);
      }
    }
    this.senders = Map.copyOf(registeredSenders);
    this.duplicateChannels = Set.copyOf(duplicates);
  }

  /** Проверяет уникальность каналов после создания экземпляра. */
  @PostConstruct
  void validateSenders() {
    if (!duplicateChannels.isEmpty()) {
      throw new IllegalStateException(
          "Повторно зарегистрированы каналы " + duplicateChannels);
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
