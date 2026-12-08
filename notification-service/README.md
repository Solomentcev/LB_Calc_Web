# Notification Service

Сервис принимает события пользователей из Kafka и поддерживает каналы EMAIL, SMS, TELEGRAM и MAX.

## Архитектура

- UserEventConsumer — входная точка Kafka.
- NotificationService — выбор получателей и включённых каналов.
- NotificationTemplateService — формирование содержания.
- NotificationDispatcher — маршрутизация.
- NotificationSender — контракт канала.
- HttpNotificationSender — адаптер нормализованного HTTP-шлюза.

Для нового поставщика реализуется NotificationSender либо адаптируется HTTP-отправитель. Обработка пользовательских событий от API поставщика не зависит.

## HTTP-шлюз

POST с JSON-полями recipient, subject и text. Заголовок Idempotency-Key имеет вид eventId:CHANNEL. При наличии токена используется Bearer-аутентификация. Это внутренний нормализованный контракт, а не формат API конкретного поставщика.

## Настройка

По умолчанию каналы выключены. Для EMAIL задаются NOTIFICATION_CHANNELS=EMAIL, NOTIFICATION_EMAIL_ENABLED=true, NOTIFICATION_EMAIL_ENDPOINT и при необходимости NOTIFICATION_EMAIL_TOKEN. Аналогично используются SMS, TELEGRAM и MAX с переменными NOTIFICATION_<CHANNEL>_....

Включённый канал без endpoint приводит к ошибке запуска. Если у события нет адреса получателя для канала, канал пропускается. Telegram Chat ID и MAX recipient ID нельзя вывести из email или телефона — они должны поступать из подтверждённой привязки.

## Надёжность

Consumer отключает auto-commit. Ошибки обработки повторяются три раза с интервалом 1 секунда, затем событие публикуется в <topic>.DLT. Ошибки валидации и HTTP 4xx не повторяются; сетевые ошибки и HTTP 5xx повторяются.

При повторной обработке уже доставленные каналы могут быть вызваны повторно. Для защиты от дублей внешний шлюз должен атомарно поддерживать Idempotency-Key. Kafka не обеспечивает атомарность между фиксацией offset и внешним HTTP API.

Событие содержит eventId, type, userId, email и необязательные phone, telegramChatId, maxRecipientId. eventId создаётся при формировании события в основном приложении и сохраняется при повторной доставке.
