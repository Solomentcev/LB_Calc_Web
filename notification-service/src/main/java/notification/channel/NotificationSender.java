package notification.channel;
/** Контракт отправителя отдельного канала. */
public interface NotificationSender {
  NotificationChannel channel();
  void send(NotificationMessage message);
}
