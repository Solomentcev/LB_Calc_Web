# Мониторинг и Actuator

## Схема размещения

Центральный стек работает только на DEV:
- Grafana — интерфейс просмотра логов и метрик;
- Loki — централизованное хранение логов;
- Prometheus — сбор и хранение метрик;
- Alloy — агент сбора логов с DEV-контейнеров;
- socket-proxy — ограниченный read-only доступ Alloy к Docker API.

На TEST устанавливаются только Alloy и socket-proxy. TEST не получает отдельные Grafana, Loki или Prometheus.

Итого: пять контейнеров мониторинга на DEV и два на TEST. Socket-proxy — вспомогательный контейнер, необходимый для ограничения доступа Alloy к Docker API. Он не устраняет риск чтения метаданных контейнеров, поэтому Alloy должен оставаться доверенным компонентом.

## Пользователи и права контейнеров

В Compose явно зафиксированы UID/GID сервисов, для которых это поддерживается официальными образами:

| Контейнер | UID:GID | Назначение |
|---|---:|---|
| Grafana | `472:0` | Запись в `grafana_data` |
| Loki | `10001:10001` | Запись в `loki_data` |
| Prometheus | `65534:65534` | Запись в `prometheus_data` |
| Alloy | `473:473` | Запись в `alloy_data`; дополнительные группы `999` (MySQL) и `1000` (Kafka) для чтения журналов |
| Socket-proxy | `0:0` | Доступ к root-owned Docker socket; API ограничен настройками proxy и отдельной внутренней сетью |

Alloy запускается от непривилегированного пользователя `473:473`. Дополнительные группы дают только чтение файлов MySQL и Kafka в сочетании с правами каталогов и файлов. Файлы Web и Notification доступны на чтение по правам `644`.

Socket-proxy остаётся root внутри контейнера, поскольку Docker socket на DEV/TEST принадлежит root и имеет режим `0660`. Его root-доступ ограничен ролью прокси: Alloy не монтирует socket напрямую, proxy не публикует порт на хост, POST-запросы запрещены. Это осознанное исключение, а не запуск прикладных сервисов от root.

Инициализация named volumes для Grafana, Loki, Prometheus и Alloy использует владельцев, заданных официальными образами. Не выполнять рекурсивный `chown` этих volumes вручную.

## Сбор логов

Alloy собирает оба типа источников:
1. Файловые журналы Web, Notification, MySQL и Kafka из существующих named volumes.
2. Docker stdout/stderr этих же четырёх контейнеров через Docker API.

Файловые журналы монтируются в Alloy только read-only подкаталогами `logs` через volume subpath. В частности, Alloy не получает доступ ко всему datadir MySQL. Для работы subpath каталог должен существовать до запуска Alloy.

Для Docker API используется socket-proxy:
- Alloy подключается к proxy по внутренней Docker-сети;
- доступ к API ограничен чтением списка/метаданных контейнеров и их логов;
- POST-запросы запрещены;
- Docker socket не монтируется непосредственно в Alloy;
- порт proxy не публикуется на хост и доступен только Alloy через отдельную внутреннюю сеть.

Docker API inspect возвращает метаданные контейнеров, в том числе значения переменных окружения. Поэтому Alloy и socket-proxy рассматриваются как доверенные компоненты; доступ к внутренней сети `docker_api` не следует предоставлять другим сервисам. Это ограничение read-only доступа, а не изоляция от чтения конфигурации контейнеров.

На каждом хосте путь к Docker socket задаётся в соответствующем локальном env-файле: `dev.env` или `test.env`. Для Docker Desktop на DEV используется `/run/host-services/docker.proxy.sock`; на TEST — `/var/run/docker.sock`.

Alloy DEV отправляет журналы в локальный Loki по внутренней сети. Alloy TEST отправляет их на `http://${DEV_HOST}:3100`, где `DEV_HOST` задаётся в локальном `test.env`. Порты Grafana и Loki на DEV привязываются к адресу `DEV_HOST` из локального `dev.env`. Порт 3100 должен быть доступен с TEST-хоста (`TEST_HOST` из `dev.env`) и закрыт для остальных источников правилами firewall. Не публиковать его в Интернет. Порт Grafana 3000 также следует ограничить доверенной административной сетью.

## Хранение

| Компонент | DEV volume | TEST volume | Retention |
|---|---|---|---:|
| Grafana | `dev_grafana_data` | — | По заполнению |
| Loki | `dev_loki_data` | — | 30 дней |
| Prometheus | `dev_prometheus_data` | — | 15 дней |
| Alloy positions | `dev_alloy_data` | `test_alloy_data` | Пока используется агентом |

Для файловых журналов используются существующие volumes `dev_web`, `dev_notification`, `dev_mysql`, `dev_kafka` и их TEST-аналоги. Новые volumes для MySQL или Kafka не создаются.

## Actuator и Prometheus

Оба приложения публикуют служебные endpoints на отдельном management-порту. Основной HTTP-порт приложения и пользовательские маршруты не меняются.

| Приложение | DEV | TEST | Management port |
|---|---|---|---:|
| Web | `${DEV_HOST}:9081` | `${TEST_HOST}:9081` | 9081 |
| Notification | `${DEV_HOST}:9082` | `${TEST_HOST}:9082` | 9082 |

Публикуются только:
- `/actuator/health`;
- `/actuator/health/liveness`;
- `/actuator/health/readiness`;
- `/actuator/info`;
- `/actuator/prometheus`.

Prometheus на DEV опрашивает Web и Notification на обоих окружениях с интервалом 15 секунд. Адреса `DEV_HOST` и `TEST_HOST` передаются через `extra_hosts` Compose как `dev-host` и `test-host`; в `config/prometheus.yml` используются эти имена. Это позволяет Prometheus применять адреса из env-файла без неподдерживаемой подстановки переменных окружения в собственный YAML.

Подробности и список health-компонентов в HTTP-ответах отключены. Остальные Actuator endpoints не публикуются.

**Сетевая защита обязательна:** порты 9081 и 9082 на DEV должны быть доступны только Prometheus на DEV; на TEST — только Prometheus на DEV-хосте (`DEV_HOST`). Не открывать эти порты для всей сети или Интернета. Для DEV необходимо разрешить источник Docker-сети, в которой работает Prometheus; её подсеть следует брать из фактической конфигурации Docker, а не задавать предположительно.

Файлы `dev.env` и `test.env` содержат параметры, специфичные для соответствующего хоста: IP-адреса, путь к Docker socket и, для DEV, пароль администратора Grafana. Значения `DEV_HOST` и `TEST_HOST` должны совпадать с адресами `DOCKER_HOST_ADDRESS` в env-файлах приложений на соответствующих стендах. Общие настройки сбора логов остаются в одном `config/alloy.alloy`; отдельные копии конфигурации Alloy для окружений не создаются.

## Развёртывание

### DEV

Создать локальный файл окружения из шаблона, указать реальные IP-адреса DEV и TEST в `DEV_HOST` и `TEST_HOST`, а также задать надёжный пароль Grafana:

```bash
cp infrastructure/monitoring/dev.env.example infrastructure/monitoring/dev.env
```

Проверить и запустить центральный стек:

```bash
docker compose --env-file infrastructure/monitoring/dev.env -f infrastructure/monitoring/compose.dev.yml config -q
docker compose --env-file infrastructure/monitoring/dev.env -f infrastructure/monitoring/compose.dev.yml up -d
```

Перед первым запуском Alloy необходимо пересоздать MySQL DEV по обновлённому Compose приложения, чтобы entrypoint создал `/var/lib/mysql/logs` в существующем volume. Пересоздание контейнера выполняется без удаления volume.

### TEST

Создать локальный файл окружения и указать в `DEV_HOST` адрес DEV-хоста, на котором доступен Loki:

```bash
cp infrastructure/monitoring/test.env.example infrastructure/monitoring/test.env
```

Проверить и запустить агент:

```bash
docker compose --env-file infrastructure/monitoring/test.env -f infrastructure/monitoring/compose.test.yml config -q
docker compose --env-file infrastructure/monitoring/test.env -f infrastructure/monitoring/compose.test.yml up -d
```

Перед первым запуском Alloy TEST необходимо пересоздать MySQL TEST по обновлённому Compose приложения, чтобы каталог `logs` появился в существующем volume.

Обычная остановка мониторинга выполняется командой `docker compose down` без `-v`. Удаление volumes недопустимо при штатном обслуживании.

## Проверки после запуска

1. Grafana доступна на порту 3000, вход выполняется локальной учётной записью admin.
2. В Grafana оба datasource — Prometheus и Loki — имеют статус `OK`.
3. Prometheus показывает четыре цели: Web и Notification на DEV и TEST.
4. Loki получает логи с метками `environment`, `service` и `source`.
5. В Loki присутствуют файловые записи и Docker stdout/stderr для Web, Notification, MySQL и Kafka обоих окружений.
6. Alloy не имеет прямого mount Docker socket.
7. Socket-proxy не публикует порт на хост и отклоняет POST-запросы.
8. Порт Loki 3100 доступен с TEST, но не открыт для посторонних источников.
9. После перезапуска Alloy позиции чтения сохраняются в его named volume.

Конфигурация в Git сама по себе не подтверждает успешность запуска. После развертывания нужно выполнить проверки на DEV и TEST.
