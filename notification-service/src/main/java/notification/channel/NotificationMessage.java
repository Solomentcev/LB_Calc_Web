package notification.channel;

/** Нормализованное сообщение для канала доставки. */
public record NotificationMessage(
    String eventId,
    Long userId,
    NotificationChannel channel,
    String recipient,
    String subject,
    String text) {
}
