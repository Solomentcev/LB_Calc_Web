# Мониторинг и Actuator

## Схема размещения

Центральные Grafana, Loki и Prometheus работают на DEV. На обоих стендах работают локальные агенты и exporters:
- Grafana — интерфейс просмотра логов и метрик;
- Loki — централизованное хранение логов;
- Prometheus — сбор и хранение метрик;
- Alloy — сбор файловых логов и Docker stdout/stderr;
- cAdvisor — метрики CPU, RAM, сети и дискового I/O контейнеров;
- mysqld-exporter — метрики MySQL;
- kafka-exporter — метрики Kafka и consumer groups;
- Node Exporter — метрики ОС Linux, установлен как systemd-служба непосредственно на каждом хосте;
- socket-proxy — ограниченный read-only доступ Alloy и cAdvisor к Docker API.

На TEST нет отдельной Grafana, Loki или Prometheus. TEST Alloy отправляет логи на DEV, а локальные exporters и cAdvisor опрашиваются центральным Prometheus на DEV.

Socket-proxy — вспомогательный контейнер. Он ограничивает доступ Alloy и cAdvisor к Docker API, но не устраняет риск чтения метаданных контейнеров, поэтому Alloy, cAdvisor и socket-proxy остаются доверенными компонентами. cAdvisor требует привилегированного доступа к метрикам ядра и файловым системам хоста; его сетевой endpoint должен быть доступен только Prometheus на DEV.

## Пользователи и права контейнеров

В Compose явно зафиксированы UID/GID сервисов, для которых это поддерживается официальными образами:

| Контейнер | UID:GID | Назначение |
|---|---:|---|
| Grafana | `472:0` | Запись в `grafana_data` |
| Loki | `10001:10001` | Запись в `loki_data` |
| Prometheus | `65534:65534` | Запись в `prometheus_data` |
| Alloy | `473:473` | Запись в `alloy_data`; дополнительные группы `999` (MySQL) и `1000` (Kafka) для чтения журналов |
| Socket-proxy | `0:0` | Доступ к root-owned Docker socket; API ограничен настройками proxy и отдельной внутренней сетью |
| mysqld-exporter | Пользователь образа | Только чтение метрик MySQL через отдельную учётную запись |
| kafka-exporter | Пользователь образа | Чтение метаданных брокера и consumer groups |
| cAdvisor | Привилегированный контейнер | Чтение cgroups и Docker runtime для метрик контейнеров |
| Node Exporter | `node_exporter` | Непривилегированный системный пользователь Linux-хоста |

Alloy запускается от непривилегированного пользователя `473:473`. Дополнительные группы дают только чтение файлов MySQL и Kafka в сочетании с правами каталогов и файлов. Файлы Web и Notification доступны на чтение по правам `644`.

Socket-proxy остаётся root внутри контейнера, поскольку Docker socket на DEV/TEST принадлежит root и имеет режим `0660`. Его root-доступ ограничен ролью прокси: Alloy не монтирует socket напрямую, proxy не публикует порт на хост, POST-запросы запрещены. Это осознанное исключение, а не запуск прикладных сервисов от root.

Инициализация named volumes для Grafana, Loki, Prometheus и Alloy использует владельцев, заданных официальными образами. Не выполнять рекурсивный `chown` этих volumes вручную.

## Сбор логов

Alloy собирает оба типа источников:
1. Файловые журналы Web, Notification, MySQL и Kafka из существующих named volumes.
2. Docker stdout/stderr этих же четырёх контейнеров через Docker API.

Файловые журналы монтируются в Alloy только read-only подкаталогами `logs` через volume subpath. В частности, Alloy не получает доступ ко всему datadir MySQL. Для работы subpath каталог должен существовать до запуска Alloy.

Для Docker API используется socket-proxy:
- Alloy и cAdvisor подключаются к proxy по внутренней Docker-сети;
- доступ к API ограничен чтением списка/метаданных контейнеров, статистики контейнеров, информации о Docker-хосте и логов;
- POST-запросы запрещены;
- Docker socket не монтируется непосредственно в Alloy или cAdvisor;
- порт proxy не публикуется на хост и доступен только Alloy и cAdvisor через отдельную внутреннюю сеть.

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

Prometheus на DEV опрашивает Web и Notification на обоих окружениях с интервалом 15 секунд. Адреса `DEV_HOST` и `TEST_HOST` передаются через `extra_hosts` Compose как `dev-host` и `test-host`; в `config/prometheus.yml` используются эти имена. Это позволяет Prometheus применять адреса из env-файла без подстановки переменных окружения в собственный YAML.

Дополнительно Prometheus опрашивает на обоих стендах:
- MySQL Exporter — порт 9104;
- Kafka Exporter — порт 9308;
- cAdvisor — порт 8080;
- Node Exporter — порт 9100.

Всего настроено 12 targets: четыре Actuator endpoints и по два target для каждого из четырёх инфраструктурных exporters.

Подробности и список health-компонентов в HTTP-ответах отключены. Остальные Actuator endpoints не публикуются.

**Сетевая защита обязательна:** порты 9081, 9082, 8080, 9100, 9104 и 9308 должны быть доступны только Prometheus на DEV. На TEST эти порты доступны только с DEV-хоста (`DEV_HOST`). На DEV для локальных targets необходимо разрешить источник Docker-сети Prometheus; её подсеть следует брать из фактической конфигурации Docker, а не задавать предположительно. Не открывать endpoints exporters для всей сети или Интернета.

Файлы `dev.env` и `test.env` содержат параметры, специфичные для соответствующего хоста: IP-адреса, путь к Docker socket и, для DEV, пароль администратора Grafana. Значения `DEV_HOST` и `TEST_HOST` должны совпадать с адресами `DOCKER_HOST_ADDRESS` в env-файлах приложений на соответствующих стендах. Общие настройки сбора логов остаются в одном `config/alloy.alloy`; отдельные копии конфигурации Alloy для окружений не создаются.

## Инфраструктурные метрики

### MySQL

На каждом стенде запускается `mysqld-exporter`, который подключается к MySQL под отдельной учётной записью `metrics`. Учётная запись создаётся один раз локально через `docker exec` внутри соответствующего MySQL-контейнера. Это позволяет не открывать удалённый root-доступ и не передавать пароль root в monitoring Compose. Для учётной записи используются права:
- `PROCESS`;
- `REPLICATION CLIENT`;
- `SELECT ON *.*`;
- ограничение `MAX_USER_CONNECTIONS 3`.

Пароль `MYSQL_EXPORTER_PASSWORD` задаётся отдельно для DEV и TEST в соответствующих secrets env-файлах приложений. Он должен быть длинным случайным hex-значением: такой формат исключает проблемы экранирования в SQL и Compose. Пароль root не передаётся в monitoring Compose. Сам exporter получает только пароль пользователя `metrics` через `MYSQLD_EXPORTER_PASSWORD`.

Exporter слушает порт 9104. Не использовать root или прикладную учётную запись приложения для сбора метрик.

Перед первым запуском exporter нужно создать учётную запись в существующей базе локально, без удалённого root-доступа. Пароль берётся из соответствующего secrets env-файла:

```sql
CREATE USER 'metrics'@'%' IDENTIFIED BY '<MYSQL_EXPORTER_PASSWORD>' WITH MAX_USER_CONNECTIONS 3;
GRANT PROCESS, REPLICATION CLIENT, SELECT ON *.* TO 'metrics'@'%';
```

Если пользователь уже создан, для смены пароля выполнить `ALTER USER 'metrics'@'%' IDENTIFIED BY '<MYSQL_EXPORTER_PASSWORD>' WITH MAX_USER_CONNECTIONS 3;`. Для генерации отдельного пароля можно использовать `openssl rand -hex 32`; значение нужно сохранить в `environments/.secrets/dev.env` и `environments/.secrets/test.env` отдельно. SQL выполняется в локальном клиенте внутри контейнера:
- DEV: `docker exec -it lb-calc-dev-mysql mysql -uroot -p`
- TEST: `docker exec -it lb-calc-test-mysql mysql -uroot -p`

### Kafka

На каждом стенде запускается `kafka-exporter` версии 1.10.0. Он подключается к внешнему listener Kafka по `KAFKA_EXTERNAL_PORT` и публикует метрики на порту 9308:
- доступность и количество брокеров;
- топики и partitions;
- consumer groups;
- consumer lag;
- текущие offsets partitions.

Kafka в проекте работает без SASL/TLS на внешнем listener, поэтому endpoint exporter и порт Kafka должны оставаться внутри доверенной сети и быть закрыты firewall от посторонних источников.

### Контейнеры и хосты

cAdvisor версии 0.61.1 запускается контейнером на DEV и TEST. Он собирает CPU, RAM, сеть и дисковую активность Docker-контейнеров. Контейнеру требуется privileged-доступ и read-only mounts системных каталогов; Docker API доступен через существующий socket-proxy по внутренней сети, прямого mount Docker socket у cAdvisor нет. Для работы cAdvisor socket-proxy разрешает чтение информации о Docker-хосте (`INFO=1`) и контейнерах. Endpoint 8080 открыт только для Prometheus на DEV.

Node Exporter версии 1.13.1 устанавливается непосредственно на Ubuntu/Linux-хост, а не в контейнере. Это принципиально для DEV с Docker Desktop: Node Exporter должен измерять ресурсы Ubuntu-хоста, а не Linux VM Docker Desktop. Установка выполняется на каждом хосте из корня репозитория:

```bash
sudo bash infrastructure/monitoring/node-exporter/install-node-exporter.sh
```

Служба работает от системного пользователя `node_exporter` и публикует метрики на порту 9100. Доступ к нему ограничивается firewall: только с DEV-хоста/сети Prometheus.

### Grafana

Prometheus и Loki уже provisioned как datasource. Дополнительно автоматически загружаются JSON dashboards:
- «LB Calc — Инфраструктура» — CPU/RAM хостов, CPU/RAM контейнеров, доступность targets и свободное место;
- «LB Calc — Java и Spring Boot» — heap, потоки, HTTP rate, 5xx и CPU JVM;
- «LB Calc — MySQL» — подключения, запросы и InnoDB;
- «LB Calc — Kafka» — брокеры, partitions, offsets и consumer lag;
- «LB Calc — Логи» — централизованные логи из Loki.

Dashboards provisioned из Git и доступны после запуска Grafana без ручного импорта. Alert rules, Contact Points и уведомления намеренно не настраиваются.

## Развёртывание

### DEV

Создать локальный файл окружения из шаблона, указать реальные IP-адреса DEV и TEST в `DEV_HOST` и `TEST_HOST`, а также задать надёжный пароль Grafana:

```bash
cp infrastructure/monitoring/dev.env.example infrastructure/monitoring/dev.env
```

Проверить и запустить центральный стек:

```bash
# В environments/.secrets/dev.env должны быть MYSQL_PORT, KAFKA_EXTERNAL_PORT
# и отдельный MYSQL_EXPORTER_PASSWORD.
docker compose --env-file infrastructure/monitoring/dev.env --env-file environments/.secrets/dev.env -f infrastructure/monitoring/compose.dev.yml config -q
docker compose --env-file infrastructure/monitoring/dev.env --env-file environments/.secrets/dev.env -f infrastructure/monitoring/compose.dev.yml up -d
```

Перед первым запуском Alloy необходимо пересоздать MySQL DEV по обновлённому Compose приложения, чтобы entrypoint создал `/var/lib/mysql/logs` в существующем volume. Пересоздание контейнера выполняется без удаления volume.

### TEST

Создать локальный файл окружения и указать в `DEV_HOST` адрес DEV-хоста, на котором доступен Loki:

```bash
cp infrastructure/monitoring/test.env.example infrastructure/monitoring/test.env
```

Проверить и запустить агент:

```bash
# В environments/.secrets/test.env должны быть MYSQL_PORT, KAFKA_EXTERNAL_PORT
# и отдельный MYSQL_EXPORTER_PASSWORD.
docker compose --env-file infrastructure/monitoring/test.env --env-file environments/.secrets/test.env -f infrastructure/monitoring/compose.test.yml config -q
docker compose --env-file infrastructure/monitoring/test.env --env-file environments/.secrets/test.env -f infrastructure/monitoring/compose.test.yml up -d
```

Перед первым запуском Alloy TEST необходимо пересоздать MySQL TEST по обновлённому Compose приложения, чтобы каталог `logs` появился в существующем volume.

Обычная остановка мониторинга выполняется командой `docker compose down` без `-v`. Удаление volumes недопустимо при штатном обслуживании.

## Проверки после запуска

1. Grafana доступна на порту 3000, вход выполняется локальной учётной записью admin.
2. В Grafana оба datasource — Prometheus и Loki — имеют статус `OK`.
3. Prometheus показывает 12 targets: четыре Actuator endpoints и по два target MySQL Exporter, Kafka Exporter, cAdvisor и Node Exporter.
4. Loki получает логи с метками `environment`, `service` и `source`.
5. В Loki присутствуют файловые записи и Docker stdout/stderr для Web, Notification, MySQL и Kafka обоих окружений.
6. Alloy не имеет прямого mount Docker socket.
7. Socket-proxy не публикует порт на хост и отклоняет POST-запросы.
8. Порт Loki 3100 доступен с TEST, но не открыт для посторонних источников.
9. MySQL Exporter подключается под пользователем `metrics`, Kafka Exporter видит брокер и consumer groups.
10. cAdvisor показывает контейнеры DEV/TEST, Node Exporter — системные метрики обоих Linux-хостов.
11. После перезапуска Alloy позиции чтения сохраняются в его named volume.

Конфигурация в Git сама по себе не подтверждает успешность запуска. После развертывания нужно выполнить проверки на DEV и TEST.
