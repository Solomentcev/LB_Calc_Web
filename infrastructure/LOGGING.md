# Постоянное файловое логирование

## Назначение

Документ описывает локальное файловое логирование Web, Notification, MySQL и Kafka на DEV и TEST, а также централизованный сбор журналов через Grafana Alloy и Loki. Docker stdout/stderr ограничены ротацией `json-file` для всех восьми контейнеров приложений и инфраструктуры.

## Docker stdout/stderr

Для каждого из четырёх сервисов в обоих окружениях задан Docker logging driver:
- driver: `json-file`;
- максимальный размер одного файла: 10 MB;
- количество файлов: 3 (текущий и два ротированных).

Ограничение применяется отдельно к каждому контейнеру: Web, Notification, MySQL и Kafka. Alloy получает Docker stdout/stderr через ограниченный socket-proxy и передаёт записи в Loki.

## Docker volumes

| Компонент | DEV | TEST | Каталог внутри контейнера |
|---|---|---|---|
| Web | `dev_web` | `test_web` | `/var/lib/web` |
| Notification | `dev_notification` | `test_notification` | `/var/lib/notification` |
| MySQL | `dev_mysql` | `test_mysql` | `/var/lib/mysql` |
| Kafka | `dev_kafka` | `test_kafka` | `/var/lib/kafka` |

Web и Notification используют отдельные named volumes. Прежние bind mounts `/opt/lb-calc/logs/...` удалены.

MySQL и Kafka продолжают использовать существующие volumes. Новые volumes для их журналов не создаются. Alloy монтирует только подкаталоги `logs` этих volumes в режиме read-only; для MySQL не монтируется весь datadir.

**Особенность Kafka 4.0:** штатный `docker/server.properties` задаёт `log.dirs=/tmp/kraft-combined-logs`. В текущем Compose `KAFKA_LOG_DIRS` не переопределён, поэтому смонтированный `dev_kafka` / `test_kafka` не используется для хранения топиков и KRaft-метаданных. В рамках настройки файловых журналов путь данных Kafka намеренно не меняется. Перевод broker data в volume требует отдельной проверки и миграции данных из работающего контейнера. Сейчас в существующий volume записываются файловые журналы Kafka.

## Web и Notification

Оба приложения используют штатный Spring Boot Logback.

- Web: `/var/lib/web/logs/application.log`.
- Notification: `/var/lib/notification/logs/application.log`.

Файлы находятся внутри соответствующих named volumes.
- Консольный вывод сохраняется.
- Максимальный размер активного файла: 20 MB.
- История: 14 дней.
- Максимальный суммарный размер архивов: 256 MB на приложение.
- Архивы сжимаются штатной rolling policy Spring Boot.

Текущие уровни логирования сохранены. Изменение уровней — отдельная настройка.

### Пользователи и права

- Web и Notification запускают Java от пользователя `app` с UID/GID `10001:10001`; пользователь создаётся в соответствующих Dockerfile.
- Перед запуском приложений одноразовый сервис `prepare-log-permissions` с UID/GID `0:0` подготавливает только каталоги `logs` существующих volumes: назначает владельца `10001:10001`, каталогу задаёт `755`, файлам — `644`.
- Приложения не запускаются от root и не получают права на запись в корень volumes. Подготовка прав повторяется при запуске Compose и не затрагивает другие данные томов.

## MySQL 8.4

MySQL записывает Error Log в файл `/var/lib/mysql/logs/error.log`; путь задаётся параметром `--log-error`. Slow Query Log и General Query Log выключены.

Перед запуском официального entrypoint Compose:
- создаёт каталог `/var/lib/mysql/logs` внутри существующего datadir;
- назначает владельца `mysql:mysql` только самому каталогу;
- устанавливает права `750` на каталог. Существующие файлы datadir рекурсивно не меняются.

Изменение прав ограничено только каталогом `logs`: весь datadir и файлы базы данных рекурсивно не изменяются. MySQL запускается штатным официальным entrypoint, а Error Log находится внутри уже существующего named volume.

Для MySQL используется только существующий named volume:
- DEV: `dev_mysql:/var/lib/mysql`;
- TEST: `test_mysql:/var/lib/mysql`.

Файл `error.log` сохраняется при пересоздании контейнера. Alloy получает доступ только к подкаталогу `logs` через read-only volume subpath. Отдельный volume для MySQL-логов не создаётся.

Docker logging driver `json-file` ограничивает stdout/stderr контейнера размером 10 MB и тремя файлами. Поскольку MySQL направляет Error Log в файл через `--log-error`, Docker stdout/stderr не является его вторым получателем. Файловая ротация MySQL Error Log отдельно не настроена.

## Kafka 4.0

Kafka работает от штатного пользователя образа `appuser` (UID/GID `1000:1000`); тот же UID/GID явно зафиксирован в Compose DEV и TEST. Kafka использует штатный Log4j2 и конфигурацию `infrastructure/config/kafka/log4j2.yaml`. Каталог журналов задаётся переменной `LOG_DIR=/var/lib/kafka/logs`. Kafka volume монтируется в `/var/lib/kafka`; каталог `logs` находится в корне volume. Существующее содержимое не переносится и не удаляется.

Файлы штатных категорий: `server.log`, `controller.log`, `state-change.log`, `kafka-request.log`, `log-cleaner.log`, `kafka-authorizer.log`.

Для каждого Appender:
- ротация по времени и при достижении 20 MB;
- архивы сжимаются;
- старые архивы удаляются после 14 дней;
- суммарный размер архивов в каталоге ограничивается 256 MB;
- консольный Appender сохраняется.

Конфигурация монтируется read-only в `/mnt/shared/config`; официальный образ Apache Kafka переносит предоставленный `log4j2.yaml` в конфигурацию Kafka.

## Централизованный сбор

Центральные Grafana, Loki и Prometheus работают на DEV. Alloy и socket-proxy работают на DEV и TEST.

Alloy собирает:
- файлы Web и Notification из соответствующих подкаталогов `logs`;
- MySQL Error Log из `dev_mysql/logs` или `test_mysql/logs`;
- Log4j2-файлы Kafka из `dev_kafka/logs` или `test_kafka/logs`;
- Docker stdout/stderr Web, Notification, MySQL и Kafka.

Socket-proxy ограничивает Docker API чтением контейнеров и их логов; POST-запросы запрещены. Порт proxy не публикуется на хост. Alloy не получает прямой доступ к Docker socket.

Локальные данные Grafana, Loki, Prometheus и Alloy хранятся в отдельных named volumes. Срок хранения Loki — 30 дней, Prometheus — 15 дней.

## Развёртывание и сохранность данных

Изменение пути MySQL Error Log требует пересоздания контейнеров MySQL, но не пересоздания volumes. Порядок:
1. Проверить Compose приложения командой `docker compose ... config -q`.
2. Пересоздать только сервис MySQL командой `docker compose ... up -d --force-recreate mysql`.
3. Убедиться, что `/var/lib/mysql/logs/error.log` создан и MySQL healthy.
4. Запустить соответствующий Alloy stack из `infrastructure/monitoring`.

Не выполнять `docker compose down -v`, `docker volume rm` или ручное удаление каталогов volumes. Не менять `KAFKA_LOG_DIRS` в рамках этой задачи.

Для проверки локальных файлов:
```bash
docker exec lb-calc-dev-web find /var/lib/web/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-notification find /var/lib/notification/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-mysql find /var/lib/mysql/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-kafka find /var/lib/kafka/logs -maxdepth 1 -type f -ls
```
Для TEST использовать соответствующие TEST-имена контейнеров.
