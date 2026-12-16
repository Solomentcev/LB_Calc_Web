# Постоянное файловое логирование

## Назначение

Документ описывает локальное файловое логирование Web, Notification, MySQL и Kafka на DEV и TEST. Централизованный сбор Alloy/Loki, Grafana и Prometheus в этот этап не входят. Docker stdout/stderr ограничены ротацией `json-file` для всех восьми контейнеров DEV и TEST.

## Docker stdout/stderr

Для каждого из четырёх сервисов в обоих окружениях задан Docker logging driver:
- driver: `json-file`;
- максимальный размер одного файла: 10 MB;
- количество файлов: 3 (текущий и два ротированных).

Ограничение применяется отдельно к каждому контейнеру: Web, Notification, MySQL и Kafka. Оно не заменяет файловую ротацию Logback, Log4j2 или управление файлами MySQL внутри named volumes.

## Docker volumes

| Компонент | DEV | TEST | Каталог внутри контейнера |
|---|---|---|---|
| Web | `dev_web` | `test_web` | `/var/lib/web` |
| Notification | `dev_notification` | `test_notification` | `/var/lib/notification` |
| MySQL | `dev_mysql` | `test_mysql` | `/var/lib/mysql` |
| Kafka | `dev_kafka` | `test_kafka` | `/var/lib/kafka` (`data/` и `logs/` рядом) |

Web и Notification используют отдельные named volumes. Прежние bind mounts `/opt/lb-calc/logs/...` удалены.

MySQL и Kafka продолжают использовать существующие volumes данных. Их текущие файлы не перемещаются в новый каталог `data`: каталог `logs` создаётся рядом с существующим содержимым volume. Это сохраняет совместимость с уже инициализированными хранилищами.

**Особенность Kafka 4.0:** штатный `docker/server.properties` задаёт `log.dirs=/tmp/kraft-combined-logs`. В текущем Compose `KAFKA_LOG_DIRS` не переопределён, поэтому смонтированный `dev_kafka` / `test_kafka` может не использоваться для хранения топиков и KRaft-метаданных. В рамках настройки файловых журналов путь данных Kafka намеренно не меняется: перевод broker data в volume требует отдельной проверки и миграции данных из работающего контейнера до его пересоздания. Сейчас в существующий volume записываются именно файловые журналы Kafka.

## Web и Notification

Оба приложения используют штатный Spring Boot Logback.

- Web: `/var/lib/web/logs/application.log`.
- Notification: `/var/lib/notification/logs/application.log`.

Web и Notification монтируют собственные named volumes соответственно в `/var/lib/web` и `/var/lib/notification`. Файлы `logs/application.log` находятся внутри соответствующих volumes; данные приложений физически разделены.
- Консольный вывод сохраняется.
- Максимальный размер активного файла: 20 MB.
- История: 14 дней.
- Максимальный суммарный размер архивов: 256 MB на приложение.
- Архивы сжимаются штатной rolling policy Spring Boot.

Текущие уровни логирования сохранены. Изменение уровней — отдельная настройка, не связанная с переносом хранилищ.

## MySQL 8.4

MySQL записывает Error Log в файл `/var/lib/mysql/logs/error.log`; путь задаётся параметром `--log-error`. Slow Query Log и General Query Log выключены.

Перед запуском официального entrypoint Compose:
- создаёт каталог `/var/lib/mysql/logs` внутри существующего datadir;
- назначает владельца `mysql:mysql` каталогу и его содержимому;
- устанавливает права `750` на каталог.

Изменение прав ограничено только каталогом `logs`: весь datadir и файлы базы данных рекурсивно не изменяются. MySQL запускается штатным официальным entrypoint, а Error Log теперь находится внутри уже существующего named volume вместе с datadir. Это позволяет сохранять журнал при пересоздании контейнера и предоставлять сборщику логов доступ только к подкаталогу `logs`, а не ко всему хранилищу БД.

Для MySQL используется только существующий named volume:
- DEV: `dev_mysql:/var/lib/mysql`;
- TEST: `test_mysql:/var/lib/mysql`.

Отдельный volume для MySQL-логов не создаётся. Файл `/var/lib/mysql/logs/error.log` сохраняется в существующем `dev_mysql` / `test_mysql` volume. При подключении Alloy следует монтировать только подкаталог `logs` в режиме read-only через volume subpath; монтировать весь datadir в сборщик логов нельзя.

Docker logging driver `json-file` ограничивает stdout/stderr контейнера размером 10 MB и тремя файлами. Поскольку MySQL направляет Error Log в файл через `--log-error`, Docker stdout/stderr не является его вторым получателем. Файловая ротация MySQL Error Log отдельно не настроена.

## Kafka 4.0

Kafka использует штатный Log4j2 и конфигурацию `infrastructure/config/kafka/log4j2.yaml`. Каталог журналов задаётся переменной `LOG_DIR=/var/lib/kafka/logs`. Kafka volume монтируется в `/var/lib/kafka`: каталоги `data` и `logs` находятся на одном уровне. Существующий каталог `logs` в корне volume сохраняется; его содержимое не переносится и не удаляется.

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

Jenkins DEV и TEST запускает MySQL и Kafka как инфраструктурные сервисы отдельно от приложений.

Для обычной остановки использовать `docker compose down` без `-v`. Удаление volumes недопустимо при штатном обслуживании.

## Проверка

```bash
docker exec lb-calc-dev-web find /var/lib/web/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-notification find /var/lib/notification/logs -maxdepth 1 -type f -ls
docker exec lb-calc-dev-kafka find /var/lib/kafka/logs -maxdepth 1 -type f -ls
```

Проверка должна дополнительно включать перезапуск и пересоздание контейнеров без удаления volumes. Для Web, Notification и Kafka проверяется создание архивов при срабатывании штатной политики ротации. Для MySQL проверяется сохранение и продолжение записи в `error.log` после перезапуска; автоматическая ротация для него не заявляется. Для TEST используются соответствующие TEST-имена контейнеров и volumes.
