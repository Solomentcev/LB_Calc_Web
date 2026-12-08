# Notification Service

Сервис принимает события пользователей из Kafka и поддерживает каналы EMAIL, SMS, TELEGRAM и MAX.

## Архитектура

- UserEventConsumer — входная точка Kafka.
- NotificationService — выбор получателей и включённых каналов.
- NotificationTemplateService — формирование содержания.
- NotificationDispatcher — маршрутизация.
- NotificationSender — контракт канала.
- HttpNotificationSender — адаптер нормализованного HTTP-шлюза.
- YandexCloudPostboxSender — отправитель Email через AWS SESv2-совместимый API Yandex Cloud Postbox.

## Email через Yandex Cloud Postbox

Для Email используется AWS SDK for Java 2.x (SESv2). SDK формирует AWS Signature Version 4, а запросы отправляются на официальный endpoint Postbox. Остальные каналы и обработка Kafka-событий не зависят от поставщика Email.

Параметры окружения:

| Переменная | Назначение |
| --- | --- |
| NOTIFICATION_EMAIL_PROVIDER | `yandex-postbox` для Postbox или `http` для универсального шлюза |
| NOTIFICATION_EMAIL_YANDEX_POSTBOX_ENDPOINT | API endpoint, по умолчанию `https://postbox.cloud.yandex.net` |
| NOTIFICATION_EMAIL_YANDEX_POSTBOX_REGION | Регион подписи, по умолчанию `ru-central1` |
| NOTIFICATION_EMAIL_YANDEX_POSTBOX_FROM | Подтверждённый адрес отправителя, например `no-reply@example.ru` |
| NOTIFICATION_EMAIL_YANDEX_POSTBOX_ACCESS_KEY_ID | Идентификатор статического ключа сервисного аккаунта |
| NOTIFICATION_EMAIL_YANDEX_POSTBOX_SECRET_ACCESS_KEY | Секрет статического ключа сервисного аккаунта |

Перед включением канала необходимо:

1. Зарегистрировать домен и подтвердить его владение в Yandex Cloud Postbox.
2. Настроить DNS-записи, которые выдаст Postbox (включая DKIM; также рекомендуется SPF и DMARC).
3. Создать сервисный аккаунт в том же каталоге, где зарегистрирован адрес отправителя.
4. Назначить сервисному аккаунту роль `postbox.sender`.
5. Создать статический ключ доступа и сохранить его идентификатор и секрет.
6. Указать подтверждённый адрес отправителя и ключи в секретах окружения.

Для включения отправки:

```properties
NOTIFICATION_CHANNELS=EMAIL
NOTIFICATION_EMAIL_ENABLED=true
NOTIFICATION_EMAIL_PROVIDER=yandex-postbox
NOTIFICATION_EMAIL_YANDEX_POSTBOX_FROM=no-reply@example.ru
NOTIFICATION_EMAIL_YANDEX_POSTBOX_ACCESS_KEY_ID=<идентификатор-ключа>
NOTIFICATION_EMAIL_YANDEX_POSTBOX_SECRET_ACCESS_KEY=<секрет-ключа>
```

Не добавляйте реальные ключи в Git. До подтверждения домена и адреса оставляйте Email выключенным.

## Универсальный HTTP-шлюз

Для остальных каналов и альтернативных интеграций поддерживается POST с JSON-полями recipient, subject и text. Заголовок Idempotency-Key имеет вид eventId:CHANNEL. При наличии токена используется Bearer-аутентификация. Это внутренний нормализованный контракт, а не формат API конкретного поставщика.

Для Email можно выбрать `NOTIFICATION_EMAIL_PROVIDER=http` и задать `NOTIFICATION_EMAIL_ENDPOINT` и при необходимости `NOTIFICATION_EMAIL_TOKEN`.

## Настройка остальных каналов

По умолчанию каналы выключены. Для SMS, TELEGRAM и MAX используются переменные NOTIFICATION_<CHANNEL>_ENABLED, NOTIFICATION_<CHANNEL>_ENDPOINT и NOTIFICATION_<CHANNEL>_TOKEN.

Включённый канал без endpoint приводит к ошибке запуска. Если у события нет адреса получателя для канала, канал пропускается. Telegram Chat ID и MAX recipient ID нельзя вывести из email или телефона — они должны поступать из подтверждённой привязки.

## Надёжность

Consumer отключает auto-commit. Ошибки обработки повторяются три раза с интервалом 1 секунда, затем событие публикуется в <topic>.DLT. Ошибки валидации и HTTP 4xx не повторяются; сетевые ошибки и HTTP 5xx повторяются.

При повторной обработке уже доставленные каналы могут быть вызваны повторно. Для универсального HTTP-шлюза внешний шлюз должен атомарно поддерживать Idempotency-Key. Yandex Cloud Postbox не использует этот заголовок как ключ идемпотентности, поэтому после неопределённого сетевого сбоя повторная обработка может привести к повторному письму. Kafka не обеспечивает атомарность между фиксацией offset и внешним API.

Событие содержит eventId, type, userId, email и необязательные phone, telegramChatId, maxRecipientId. eventId создаётся при формировании события в основном приложении и сохраняется при повторной доставке.
