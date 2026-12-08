package notification.channel;

/** Контракт отправителя отдельного канала. */
public interface NotificationSender {

  /** Возвращает канал, обслуживаемый отправителем. */
  NotificationChannel channel();

  /** Отправляет подготовленное уведомление. */
  void send(NotificationMessage message);
}
