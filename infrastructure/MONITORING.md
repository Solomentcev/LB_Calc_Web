# Мониторинг и Actuator

## Схема размещения

Центральные Grafana, Loki и Prometheus работают на DEV. На обоих стендах работают локальные агенты и exporters:
- Grafana — интерфейс просмотра логов и метрик;
- Loki — централизованное хранение логов;
- Prometheus — сбор и хранение метрик;
- Alloy — сбор файловых логов, Docker stdout/stderr и системных метрик Linux через встроенный `prometheus.exporter.unix`;
- cAdvisor — метрики CPU, RAM, сети и дискового I/O контейнеров;
- mysqld-exporter — метрики MySQL;
- kafka-exporter — метрики Kafka и consumer groups;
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

Alloy запускается от непривилегированного пользователя `473:473`. Дополнительные группы дают только чтение файлов MySQL и Kafka в сочетании с правами каталогов и файлов. Файлы Web и Notification доступны на чтение по правам `644`. Для `prometheus.exporter.unix` Alloy получает read-only mounts `/`, `/proc` и `/sys` хоста.

Socket-proxy остаётся root внутри контейнера, поскольку Docker socket на DEV/TEST принадлежит root и имеет режим `0660`. Его root-доступ ограничен ролью прокси: Alloy не монтирует socket напрямую, proxy не публикует порт на хост, POST-запросы запрещены. Это осознанное исключение, а не запуск прикладных сервисов от root.

Конфигурация Grafana, Loki, Prometheus и Alloy перед запуском копируется Jenkins Pipeline в отдельный named volume `dev_monitoring_config`; сервисы подключают его только для чтения. Это исключает bind mounts из workspace Jenkins, который не обязан быть доступен Docker daemon Docker Desktop. Данные Grafana, Loki, Prometheus и Alloy хранятся отдельно. Инициализация named volumes для Grafana, Loki, Prometheus и Alloy использует владельцев, заданных официальными образами. Не выполнять рекурсивный `chown` этих volumes вручную.

## Сбор логов

Alloy собирает оба типа источников:
1. Файловые журналы Web, Notification, MySQL и Kafka из существующих named volumes.
2. Docker stdout/stderr этих же четырёх контейнеров через Docker API.

Файловые журналы монтируются в Alloy только read-only подкаталогами `logs` через volume subpath. В частности, Alloy не получает доступ ко всему datadir MySQL. Для работы subpath каталог должен существовать до запуска Alloy.

Для Docker API используется socket-proxy:
- Alloy и cAdvisor подключаются к proxy по внутренней Docker-сети;
- доступ к API ограничен чтением списка/метаданных контейнеров, Docker networks (Alloy использует их для network labels), статистики контейнеров, информации о Docker-хосте и логов;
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
| Конфигурация мониторинга | `dev_monitoring_config` | — | Обновляется Jenkins Pipeline |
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
- cAdvisor — порт 8080. На DEV Prometheus обращается к cAdvisor по внутреннему DNS-имени `cadvisor` в общей Docker-сети, без публикации порта на хосте; на TEST порт 8080 опубликован для доступа центрального Prometheus с DEV.

Всего настроено 10 scrape targets: четыре Actuator endpoints и по два target MySQL Exporter, Kafka Exporter и cAdvisor. Системные метрики не входят в этот список: Alloy собирает их локально и передаёт в Prometheus через Remote Write.

Подробности и список health-компонентов в HTTP-ответах отключены. Остальные Actuator endpoints не публикуются.

**Сетевая защита обязательна:** на DEV порты 9081, 9082, 9104 и 9308 должны быть доступны Prometheus; endpoint cAdvisor доступен ему только во внутренней Docker-сети и не публикуется на хост. На TEST порты 9081, 9082, 8080, 9104 и 9308 доступны только с DEV-хоста (`DEV_HOST`). Порт 9090 Prometheus на DEV используется для приёма Remote Write от Alloy на TEST и должен быть разрешён только с TEST-хоста (`TEST_HOST`). На этом же порту доступны UI и HTTP API Prometheus; Remote Write endpoint не имеет отдельной аутентификации. Поэтому ограничение firewall обязательно для всего порта 9090. На DEV для локальных scrape targets необходимо разрешить источник Docker-сети Prometheus; её подсеть следует брать из фактической конфигурации Docker, а не задавать предположительно. Не открывать endpoints exporters и Prometheus для посторонних источников или Интернета.

Файлы `dev.env` и `test.env` содержат параметры, специфичные для соответствующего хоста: IP-адреса, путь к Docker socket и, для DEV, пароль администратора Grafana. Значения `DEV_HOST` и `TEST_HOST` должны совпадать с адресами `DOCKER_HOST_ADDRESS` в env-файлах приложений на соответствующих стендах. Общие настройки сбора логов остаются в одном `config/alloy.alloy`; отдельные копии конфигурации Alloy для окружений не создаются.

## Инфраструктурные метрики

### MySQL

На каждом стенде запускается `mysqld-exporter`, который подключается к MySQL под отдельной учётной записью `metrics`. Учётная запись автоматически создаётся или обновляется отдельным Jenkins pipeline `LB_Calc_Web-Monitoring`:
- DEV: Jenkins выполняет локальный `docker exec` для `lb-calc-dev-mysql`;
- TEST: Jenkins передаёт команду на TEST по существующему SSH credential `test-host-ssh` и выполняет `docker exec` для `lb-calc-test-mysql`.

Pipeline использует `MYSQL_ROOT_PASSWORD` и `MYSQL_EXPORTER_PASSWORD` из существующих Jenkins file credentials `dev-env-file` и `test-env-file`. Пароль root передаётся только в окружении команды `docker exec`; он не передаётся в monitoring Compose. Пароль пользователя `metrics` должен быть отдельным длинным случайным hex-значением. Общая функция `metricsUserProvisioningCommand` в `Jenkinsfile.monitoring` проверяет формат пароля и идемпотентно выполняет `CREATE USER IF NOT EXISTS`, `ALTER USER` и выдачу минимально необходимых прав:
- `PROCESS`;
- `REPLICATION CLIENT`;
- `SELECT ON *.*`;
- ограничение `MAX_USER_CONNECTIONS 3`.

Пароль `MYSQL_EXPORTER_PASSWORD` также передаётся exporter через поддерживаемую переменную окружения `MYSQLD_EXPORTER_PASSWORD`. Не использовать root или прикладную учётную запись приложения для сбора метрик.

Exporter слушает порт 9104. Ручное выполнение SQL для создания пользователя не требуется.

### Kafka

На каждом стенде запускается `kafka-exporter` версии 1.10.0. Он подключается к внешнему listener Kafka по `KAFKA_EXTERNAL_PORT` и публикует метрики на порту 9308:
- доступность и количество брокеров;
- топики и partitions;
- consumer groups;
- consumer lag;
- текущие offsets partitions.

Kafka в проекте работает без SASL/TLS на внешнем listener, поэтому endpoint exporter и порт Kafka должны оставаться внутри доверенной сети и быть закрыты firewall от посторонних источников.

### Контейнеры и хосты

cAdvisor версии 0.61.1 запускается контейнером на DEV и TEST. Он собирает CPU, RAM, сеть и дисковую активность Docker-контейнеров. Контейнеру требуется privileged-доступ и read-only mounts системных каталогов; Docker API доступен через существующий socket-proxy по внутренней сети, прямого mount Docker socket у cAdvisor нет. Для работы cAdvisor socket-proxy разрешает чтение информации о Docker-хосте (`INFO=1`) и контейнерах. На DEV endpoint cAdvisor доступен Prometheus по внутренней Docker-сети и не публикуется на хост; на TEST порт 8080 опубликован для опроса центральным Prometheus с DEV.

Alloy использует встроенный `prometheus.exporter.unix`, поэтому отдельный бинарный файл, systemd-служба, SSH-установка и порт 9100 не нужны. Exporter читает файловые системы, `/proc` и `/sys`, смонтированные в контейнер только для чтения. `prometheus.scrape` собирает метрики локально, `prometheus.relabel` добавляет метки `environment` и `instance`, а `prometheus.remote_write` отправляет их в центральный Prometheus на DEV. Сборщики сетевой статистики отключены: Alloy остаётся в сетевом namespace контейнера, поэтому такие показатели не отражали бы сетевую активность хоста.

На DEV и TEST Docker работает через Docker Desktop (контекст `desktop-linux`). Поэтому mounts `/`, `/proc` и `/sys` относятся к Linux VM Docker Desktop, а не к Ubuntu-хостам. Следовательно, системные метрики обоих окружений в текущей конфигурации характеризуют соответствующие VM Docker Desktop. Это ограничение варианта без отдельного агента непосредственно на Ubuntu-хостах. Собираются CPU, память, дисковый ввод-вывод и файловые системы; сетевые метрики именно физических хостов не собираются.

### Grafana

Prometheus и Loki уже provisioned как datasource. Дополнительно автоматически загружаются JSON dashboards:
- «LB Calc — Инфраструктура» — CPU/RAM хостов, CPU/RAM контейнеров, доступность targets и свободное место;
- «LB Calc — Java и Spring Boot» — heap, потоки, HTTP rate, 5xx и CPU JVM;
- «LB Calc — MySQL» — подключения, запросы и InnoDB;
- «LB Calc — Kafka» — брокеры, partitions, offsets и consumer lag;
- «LB Calc — Логи» — централизованные логи из Loki.

Dashboards provisioned из Git и доступны после запуска Grafana без ручного импорта. Для DEV и TEST созданы отдельные наборы из пяти дашбордов: «Инфраструктура», «Java и Spring Boot», «MySQL», «Kafka» и «Логи». Дополнительно есть общий дашборд «LB Calc — Состояние DEV и TEST»: он показывает статусы пяти ожидаемых targets, подключения MySQL и Kafka, свежесть host metrics и метрик контейнеров, активность прикладных логов и недавнее подтверждение доставки диагностических записей в Loki. Таблица показывает состояние каждого Prometheus endpoint. «ОШИБКА», «РАБОТАЕТ», «НЕТ ДАННЫХ», «НЕТ АКТИВНОСТИ» и «НЕТ НЕДАВНЕЙ ПРОВЕРКИ» имеют разный смысл: отсутствие прикладных событий не означает отказ доставки, а отсутствие недавнего Jenkins probe означает, что проверка давно не запускалась. Дашборды DEV используют только метку `environment="dev"`, дашборды TEST — только `environment="test"`; переключателя стенда внутри детальных дашбордов нет. Alert rules, Contact Points и уведомления намеренно не настраиваются.

## Развёртывание

Мониторинг развёртывается независимо от сборки и публикации приложения отдельной Jenkins Pipeline Job `LB_Calc_Web-Monitoring`. Pipeline запускается вручную и последовательно обновляет оба окружения:

- DEV: формирует защищённый env-файл, извлекает новую конфигурацию в staging-каталог внутри named volume `dev_monitoring_config`, проверяет наличие обязательных файлов и копирует проверенную конфигурацию в рабочий каталог. Затем проверяет `/var/lib/mysql/logs`, создаёт/обновляет MySQL metrics user, валидирует Compose, запускает стек и пересоздаёт Grafana, Loki, Prometheus и Alloy с актуальным config volume.
- TEST: проверяет SSH host key, передаёт архив конфигурации и env-файл по SSH, распаковывает архив во временный staging-каталог, проверяет наличие Compose и Alloy config, валидирует Compose с переданными env-файлами и только после успешной проверки устанавливает их в рабочие пути. Далее проверяет переменные и MySQL metrics user, проверяет каталог логов MySQL, валидирует Compose и запускает Alloy/exporters/socket-proxy. Временные env-файлы и архив удаляются в `finally`; невозможность очистки считается ошибкой pipeline.

После запуска DEV pipeline ограниченно ожидает HTTP readiness Grafana (`/api/health`), Loki (`/ready`) и Prometheus (`/-/ready`). Для DEV и TEST проверяется каждый из пяти ожидаемых scrape targets по паре job/instance и состоянию UP, а не только общий счётчик. Отдельно проверяются фактическое соединение MySQL (`mysql_up=1`), наличие брокеров Kafka (`kafka_brokers>0`), метрики cAdvisor и актуальность host metrics Alloy (не старше 120 секунд). Для проверки доставки логов pipeline создаёт уникальную контрольную запись в подкаталоге `probes` уже существующего named volume Alloy (`dev_alloy_data` или `test_alloy_data`). Alloy читает её отдельным file source и отправляет в Loki; pipeline ищет именно этот маркер. Новые volumes для диагностики не создаются. Проверка не зависит от активности пользователей или наличия прикладных событий: отсутствие обычных логов само по себе не считается ошибкой доставки. Одного статуса контейнера `running` для успешного завершения недостаточно.

Каждый этап пишет сообщения `[MONITORING][DEV|TEST][START|DONE|ERROR]` с временными метками Jenkins. При ошибке проверки pipeline выводит состояние Compose и последние строки логов соответствующих контейнеров. Все ожидания ограничены таймаутами; бесконечного ожидания готовности нет. Каталог `/var/lib/mysql/logs` monitoring pipeline не создаёт и не меняет: он должен быть подготовлен entrypoint MySQL при пересоздании прикладного MySQL-контейнера. Если каталога нет, pipeline останавливается с инструкцией пересоздать только сервис MySQL, не затрагивая volume.

Pipeline использует существующие Jenkins credentials:

- `dev-env-file` — secrets env-файл DEV, включая `MYSQL_ROOT_PASSWORD`, `MYSQL_EXPORTER_PASSWORD`, `MYSQL_PORT` и `KAFKA_EXTERNAL_PORT`;
- `test-env-file` — соответствующий secrets env-файл TEST;
- `test-host-ssh` — существующий SSH-доступ к TEST для развёртывания агента;
- `grafana-admin-password` — Secret text с паролем администратора Grafana.

Адреса `DEV_HOST` и `TEST_HOST` pipeline получает из `DOCKER_HOST_ADDRESS` соответствующих env-файлов. Проверка SSH host key TEST выполняется по `/var/jenkins_home/.ssh/known_hosts`; отключать проверку host key нельзя. SSH-пользователь TEST должен иметь доступ к Docker для выполнения команд развёртывания. Для DEV SSH-доступ не используется: Jenkins управляет Docker Compose локально.

Для создания Job в Jenkins:

1. Создать Pipeline Job с именем `LB_Calc_Web-Monitoring`.
2. Выбрать Pipeline script from SCM и тот же GitHub repository/credential, что используются существующими pipeline.
3. Указать ветку, содержащую изменения мониторинга, и Script Path `infrastructure/Jenkinsfile.monitoring`.
4. Проверить наличие Jenkins credentials и запустить Job вручную.

Локальные файлы `infrastructure/monitoring/dev.env` и `test.env` не коммитятся. Pipeline формирует их из Jenkins credentials и адресов стендов. На TEST передаются только Compose и Alloy config; DEV secrets и Grafana password на TEST не копируются.

Остановка или обновление мониторинга не удаляет volumes. Не использовать `docker compose down -v`; pipeline выполняет только `up -d` и не пересоздаёт прикладные, MySQL или Kafka контейнеры.

## Проверки после запуска

1. Grafana доступна на порту 3000, вход выполняется локальной учётной записью admin.
2. В Grafana оба datasource — Prometheus и Loki — имеют статус `OK`.
3. Prometheus показывает 10 scrape targets: четыре Actuator endpoints и по два target MySQL Exporter, Kafka Exporter и cAdvisor. Системные метрики DEV/TEST поступают через Remote Write от Alloy.
4. Loki получает логи с метками `environment`, `service` и `source`.
5. В Loki присутствуют файловые записи и Docker stdout/stderr для Web, Notification, MySQL и Kafka обоих окружений.
6. Alloy не имеет прямого mount Docker socket.
7. Socket-proxy не публикует порт на хост и отклоняет POST-запросы.
8. Порт Loki 3100 доступен с TEST, но не открыт для посторонних источников.
9. MySQL Exporter подключается под пользователем `metrics`, Kafka Exporter видит брокер и consumer groups.
10. cAdvisor показывает контейнеры DEV/TEST, Alloy передаёт системные метрики через встроенный unix exporter. На обоих стендах с Docker Desktop это метрики соответствующих Linux VM Docker Desktop, а не физических Ubuntu-хостов.
11. После перезапуска Alloy позиции чтения сохраняются в его named volume.

Jenkins pipeline выполняет последовательные проверки DEV и TEST. Для каждого окружения отдельно проверяются все пять ожидаемых пар job/instance и их состояние UP, фактическое подключение MySQL (mysql_up=1), обнаружение хотя бы одного Kafka broker (kafka_brokers>0), свежесть метрик cAdvisor и host metrics (не старше 120 секунд). Для проверки доставки логов pipeline создаёт уникальную диагностическую запись в существующем named volume Alloy и ожидает появления именно этого маркера в Loki за последние 5 минут. Проверка не зависит от пользовательской активности и не принимает старые записи за подтверждение доставки. Обычное отсутствие прикладных логов не считается ошибкой: это отсутствие активности, а не отказ канала доставки.

При ожидании pipeline выводит отдельные статусы MySQL, Kafka, cAdvisor, host metrics и Alloy → Loki. При ошибке печатает фактическое состояние каждого scrape target вместе с lastError, ответы Prometheus по backend-метрикам и ожидаемые условия. Итоговая сводка показывает результаты DEV и TEST отдельно. Успешный Jenkins run подтверждает только те же критерии, которые отражены в общем Grafana dashboard; он не заменяет проверку визуальной корректности всех графиков и детализации в Grafana.

В общем dashboard статусы targets рассчитываются по тем же пяти парам job/instance, MySQL — по mysql_up, Kafka — по числу доступных брокеров, host metrics и cAdvisor — по свежести рядов за 120 секунд. Значение «НЕТ ДАННЫХ» означает отсутствие ряда, «ОШИБКА» — полученное нулевое/неуспешное состояние, «РАБОТАЕТ» — выполнение критерия. Для прикладных логов отдельно отображается «ЕСТЬ АКТИВНОСТЬ» или «НЕТ АКТИВНОСТИ» за последние 5 минут; для канала доставки — «ДОСТАВКА ПОДТВЕРЖДЕНА» или «НЕТ НЕДАВНЕЙ ПРОВЕРКИ». Отсутствие пользовательской активности не является ошибкой доставки; фактический отказ доставки фиксируется Jenkins при проверке уникального маркера.
