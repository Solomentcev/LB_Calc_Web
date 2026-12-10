# Постоянное файловое логирование

## Назначение

Документ описывает локальное файловое логирование Web, Notification, MySQL и Kafka на DEV и TEST. Централизованный сбор Alloy/Loki, Grafana, Prometheus и настройка Docker stdout/stderr в этот этап не входят.

## Docker volumes

| Компонент | DEV | TEST | Каталог внутри контейнера |
|---|---|---|---|
| Web | `dev_web` | `test_web` | `/var/log/lb-calc-web` |
| Notification | `dev_notification` | `test_notification` | `/var/log/notification-service` |
| MySQL | `dev_mysql_data` | `test_mysql_data` | `/var/lib/mysql` |
| Kafka | `dev_kafka_data` | `test_kafka_data` | `/var/lib/kafka/data` |

Web и Notification используют отдельные named volumes. Прежние bind mounts `/opt/lb-calc/logs/...` удалены.

MySQL и Kafka продолжают использовать существующие volumes данных. Их текущие файлы не перемещаются в новый каталог `data`: каталог `logs` создаётся рядом с существующим содержимым volume. Это сохраняет совместимость с уже инициализированными хранилищами.

**Особенность Kafka 4.0:** штатный `docker/server.properties` задаёт `log.dirs=/tmp/kraft-combined-logs`. В текущем Compose `KAFKA_LOG_DIRS` не переопределён, поэтому смонтированный `dev_kafka_data` / `test_kafka_data` может не использоваться для хранения топиков и KRaft-метаданных. В рамках настройки файловых журналов путь данных Kafka намеренно не меняется: перевод broker data в volume требует отдельной проверки и миграции данных из работающего контейнера до его пересоздания. Сейчас в существующий volume записываются именно файловые журналы Kafka.

## Web и Notification

Оба приложения используют штатный Spring Boot Logback.

- Web: `/var/log/lb-calc-web/logs/application.log`.
- Notification: `/var/log/notification-service/logs/application.log`.
- Консольный вывод сохраняется.
- Максимальный размер активного файла: 20 MB.
- История: 14 дней.
- Максимальный суммарный размер архивов: 256 MB на приложение.
- Архивы сжимаются штатной rolling policy Spring Boot.

Текущие уровни логирования сохранены. Изменение уровней — отдельная настройка, не связанная с переносом хранилищ.

## MySQL 8.4

MySQL пишет штатный Error log в `/var/lib/mysql/logs/error.log`. Путь Slow Query Log заранее задан: `/var/lib/mysql/logs/slow-query.log`. Сам Slow Query Log оставлен выключенным. General Query Log не включается.

Официальный entrypoint MySQL создаёт каталог для пути `slow-query-log-file` и назначает владельца mysql. Этот путь используется для подготовки каталога `logs`, а Error log направляется туда отдельным параметром `--log-error`.

Ротацию выполняет служебный контейнер `mysql-logrotate`, собираемый из `infrastructure/docker/mysql-logrotate/Dockerfile`. Конфигурация находится в `infrastructure/config/mysql/logrotate.conf`; контейнер использует тот же volume:

- проверка каждые 10 минут;
- ежедневная ротация и дополнительная ротация при превышении 20 MB;
- не более 14 архивов на файл;
- gzip-сжатие;
- отсутствующие и пустые файлы не вызывают ошибку.

Используется `copytruncate`, чтобы не требовать удалённого административного подключения к MySQL для переоткрытия Error log. У этого режима есть короткое окно гонки между копированием и усечением файла; для низкоинтенсивного Error log это компромисс. При включении интенсивного Slow Query Log политику нужно повторно оценить.

## Kafka 4.0

Kafka использует штатный Log4j2 и конфигурацию `infrastructure/config/kafka/log4j2.yaml`. Каталог журналов задаётся переменной `LOG_DIR=/var/lib/kafka/data/logs`.

Файлы штатных категорий: `server.log`, `controller.log`, `state-change.log`, `kafka-request.log`, `log-cleaner.log`, `kafka-authorizer.log`.

Для каждого Appender:
- ротация по времени и при достижении 20 MB;
- архивы сжимаются;
- старые архивы удаляются после 14 дней;
- суммарный размер архивов в каталоге ограничивается 256 MB;
- консольный Appender сохраняется.

Конфигурация монтируется read-only в `/mnt/shared/config`; официальный образ Apache Kafka переносит предоставленный `log4j2.yaml` в конфигурацию Kafka.

## Развёртывание

DEV:
```bash
docker compose --env-file environments/.secrets/dev.env -f environments/dev/docker-compose.yml config -q
docker compose --env-file environments/.secrets/dev.env -f environments/dev/docker-compose.yml up -d --build
```

TEST:
```bash
docker compose --env-file environments/test/.env -f environments/test/docker-compose.yml config -q
docker compose --env-file environments/test/.env -f environments/test/docker-compose.yml up -d --build
```

Jenkins DEV и TEST передаёт Dockerfile и конфигурацию `mysql-logrotate` на соответствующий стенд и собирает служебный образ вместе с MySQL и Kafka. Pipeline поднимает инфраструктурные сервисы отдельно от приложений.

Для обычной остановки использовать `docker compose down` без `-v`. Удаление volumes недопустимо при штатном обслуживании.

## Проверка

```bash
docker exec lb-calc-dev-web find /var/log/lb-calc-web/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-notification find /var/log/notification-service/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-mysql find /var/lib/mysql/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-kafka find /var/lib/kafka/data/logs -maxdepth 1 -type f -ls
docker logs lb-calc-dev-mysql-logrotate
```

Проверка должна дополнительно включать перезапуск и пересоздание контейнеров без удаления volumes, а также контроль появления архивов после достижения порогов ротации. Для TEST используются соответствующие TEST-имена контейнеров и volumes.
