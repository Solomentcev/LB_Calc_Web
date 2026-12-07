# Инфраструктура и руководство по эксплуатации

Документ описывает общий порядок настройки DEV/TEST, Docker Compose и Jenkins для LB_Calc_Web. Конкретные адреса, имена машин, SSH fingerprints, персональные пути и внутренние реквизиты намеренно вынесены из публичного репозитория. Для выполнения операций используйте значения из внутреннего защищённого реестра инфраструктуры. При расхождении сначала проверяется реализация в Compose/Jenkinsfile, затем актуализируется документация.

> Секреты, приватные ключи, пароли и содержимое `.env` в репозиторий не добавляются. В документации указаны только расположение файлов и идентификаторы Jenkins Credentials.

## 1. Схема стендов

Используются два физических хоста в локальной сети. Jenkins запущен в Docker на DEV-хосте и управляет DEV-развёртыванием локально, а TEST — по SSH.

| Назначение | Хост | Адрес | ОС / пользователь | Рабочий каталог |
|---|---|---|---|---|
| DEV + Jenkins | `<DEV_HOSTNAME>` | `192.168.88.210` | Ubuntu; пользователь `<SSH_USER>` | `<DEV_PROJECT_DIR>` |
| TEST | `<TEST_HOSTNAME>` | `192.168.88.183` | Ubuntu 24.04.5; пользователь `<SSH_USER>` | `<TEST_PROJECT_DIR>` |
| Jenkins | Docker-контейнер `jenkins` на DEV | `http://localhost:8080` на DEV | контейнер `jenkins-jenkins` | `/var/jenkins_home` |

Jenkins доступен с DEV-хоста по адресу `http://localhost:8080`; при доступе из локальной сети — `http://192.168.88.210:8080`. Порт `50000` опубликован для inbound agents.

### Состав окружений

Каждый стенд имеет собственные контейнеры приложений, MySQL и Kafka:

- `lb-calc-web` — основное web-приложение;
- `notification-service` — обработчик событий;
- `mysql` — база данных;
- `kafka` — брокер сообщений.

Внутри Docker Compose приложения используют адреса сервисов `mysql:3306` и `kafka:9092`. Внешние порты задаются переменными окружения `WEB_PORT`, `NOTIFICATION_PORT`, `MYSQL_PORT` и `KAFKA_EXTERNAL_PORT`.

DEV и TEST изолированы друг от друга: отдельные Compose-файлы, имена контейнеров, Docker volumes, базы данных, Kafka и секретные env-файлы. Не переносите volumes между стендами и не удаляйте их при обычном перезапуске.

| Ресурс | DEV | TEST |
|---|---|---|
| Compose | `environments/dev/docker-compose.yml` | `environments/test/docker-compose.yml` |
| Env-шаблон | `environments/dev/.env.example` | `environments/test/.env.example` |
| MySQL container | `lb-calc-dev-mysql` | `lb-calc-test-mysql` |
| Kafka container | `lb-calc-dev-kafka` | `lb-calc-test-kafka` |
| Web container | `lb-calc-dev-web` | `lb-calc-test-web` |
| Notification container | `lb-calc-dev-notification` | `lb-calc-test-notification` |
| MySQL volume | `dev_mysql_data` | `test_mysql_data` |
| Kafka volume | `dev_kafka_data` | `test_kafka_data` |
| База по шаблону | `lb_calc_web_dev` | `lb_calc_web_test` |

Значения портов в `.env.example` являются примерами. Фактические значения стендов находятся в соответствующих секретных env-файлах Jenkins и не должны копироваться в Git.

## 2. Структура инфраструктурных файлов

| Путь | Назначение |
|---|---|
| `infrastructure/jenkins/jenkins/docker-compose.yml` | Запуск Jenkins-контейнера на DEV-хосте |
| `infrastructure/jenkins/jenkins/Dockerfile` | Сборка собственного Jenkins image с инструментами |
| `infrastructure/jenkins/jenkins/plugins.txt` | Список устанавливаемых Jenkins plugins |
| `infrastructure/Jenkinsfile.dev` | Pipeline сборки и развёртывания DEV |
| `infrastructure/Jenkinsfile.test` | Pipeline сборки, проверки и развёртывания TEST |
| `environments/dev/docker-compose.yml` | Состав DEV-окружения |
| `environments/test/docker-compose.yml` | Состав TEST-окружения |
| `environments/dev/.env.example` | Шаблон переменных DEV без секретов |
| `environments/test/.env.example` | Шаблон переменных TEST без секретов |
| `infrastructure/docker/` | Dockerfile обоих Java-приложений |

## 3. Jenkins: установка и запуск

### 3.1. Состав контейнера

Jenkins собирается из `jenkins/jenkins:lts` по файлу `infrastructure/jenkins/jenkins/Dockerfile`. В образ дополнительно устанавливаются:

- Git, Maven, Python 3;
- Docker CLI и Docker Compose V2;
- Google Chrome и ChromeDriver;
- Allure CLI;
- плагины из `infrastructure/jenkins/jenkins/plugins.txt`.

Compose-конфигурация Jenkins:

- имя контейнера: `jenkins`;
- имя локального образа после сборки: `jenkins-jenkins`;
- порт UI: `8080:8080`;
- порт inbound agents: `50000:50000`;
- постоянный named volume: `jenkins_home:/var/jenkins_home`;
- Docker socket хоста: `/var/run/docker.sock:/var/run/docker.sock`;
- bind mount локального DEV env-файла, оставшийся в Jenkins Compose: `<DEV_PROJECT_DIR>/environments/dev/.env:/var/jenkins_env/dev/.env:ro`. Jenkinsfile не читает этот mount: оба pipeline получают DEV/TEST env-файлы через Credentials типа Secret file.

В Compose задан пользователь контейнера `root`; Docker socket даёт Jenkins широкие полномочия на Docker-хосте. Доступ к Jenkins и его Credentials необходимо ограничивать.

### 3.2. Запуск и обслуживание

Команды выполняются на DEV-хосте из корня репозитория `<DEV_PROJECT_DIR>`.

Собрать образ и запустить Jenkins:

```bash
docker compose -f infrastructure/jenkins/jenkins/docker-compose.yml up -d --build
```

Проверить состояние:

```bash
docker compose -f infrastructure/jenkins/jenkins/docker-compose.yml ps
docker logs --tail=100 jenkins
```

Следить за логом запуска:

```bash
docker logs -f jenkins
```

Перезапустить контейнер:

```bash
docker restart jenkins
```

Остановить Jenkins без удаления данных:

```bash
docker compose -f infrastructure/jenkins/jenkins/docker-compose.yml down
```

Jenkins сохраняет конфигурацию, jobs, Credentials и историю сборок в named volume `jenkins_home`. Не использовать `docker compose down -v` при обычном обслуживании: удаление volume уничтожит данные Jenkins.

Открыть shell контейнера:

```bash
docker exec -u jenkins -it jenkins bash
```

Для административных операций с правами root:

```bash
docker exec -u root -it jenkins bash
```

Внутри контейнера домашний каталог Jenkins — `/var/jenkins_home`. Maven settings, используемый pipeline, расположен по адресу `/var/jenkins_home/.m2/settings.xml`.

## 4. Настройка Jenkins

### 4.1. Jobs

Обе jobs имеют тип **Pipeline script from SCM** и используют репозиторий `git@github.com:Solomentcev/LB_Calc_Web.git`.

| Настройка | `LB-CALC-DEV` | `LB-CALC-TEST` |
|---|---|---|
| SCM credentials | `github-ssh` | `github-ssh` |
| Branch для загрузки Jenkinsfile | `*/master` | `*/master` |
| Script Path | `infrastructure/Jenkinsfile.dev` | `infrastructure/Jenkinsfile.test` |
| Параметры | `SOURCE_BRANCH` (Git Parameter, по умолчанию `master`) | `INITIALIZE_TEST_DATABASE` (по умолчанию `false`) |
| Триггер | ручной запуск | Poll SCM: `H/2 * * * *` |

Оба pipeline загружают Jenkinsfile из `master`. DEV использует Jenkinsfile и инфраструктурную конфигурацию из `master`, но исходный код приложения получает из ветки `SOURCE_BRANCH`. Параметр должен быть типа **Git Parameter** с типом `PT_BRANCH`, фильтром `origin/(.*)` и значением по умолчанию `master`; в Git SCM Branch Specifier остаётся `*/master`, чтобы Jenkinsfile всегда загружался из основной ветки. TEST работает только с `master`, дополнительно проверяет merged PR и метки версии. Параметр `INITIALIZE_TEST_DATABASE` разрешает только однократную ручную переинициализацию основной TEST-схемы с отдельным подтверждением. Плагин `git-parameter` устанавливается из `plugins.txt`; после его добавления Jenkins image необходимо пересобрать командой из раздела 3.2. Pipeline сам объявляет параметр DEV, поэтому после первого запуска обновлённого Jenkinsfile в форме **Build with Parameters** появляется актуальный список веток.

TEST pipeline запускается по изменениям `master` и дополнительно проверяет, что commit получен из merge ровно одного PR в `master`. Тесты обоих pipeline не подключаются к рабочим схемам `lb_calc_web_dev` и `lb_calc_web_test`: для каждой сборки создаётся отдельная схема с номером Jenkins build, после тестов она удаляется. Поэтому в `dev-env-file` и `test-env-file` должны быть заданы `MYSQL_ROOT_PASSWORD`, `MYSQL_DATABASE`, `DB_USERNAME`, `DB_PASSWORD` и `DB_URL`; TEST pipeline дополнительно использует `test-host-ssh` для создания и удаления временной схемы в MySQL-контейнере TEST.

### 4.2. Credentials

В Jenkins используются следующие Credentials. Они создаются в **Manage Jenkins → Credentials**; идентификаторы должны совпадать с Jenkinsfile.

| ID | Тип Jenkins Credential | Назначение |
|---|---|---|
| `github-ssh` | SSH Username with private key | Checkout/fetch репозитория и публикация release tags |
| `github-api-token` | Secret text | HTTP Request plugin: GitHub REST API, чтение PR и меток |
| `test-host-ssh` | SSH Username with private key | SSH Pipeline Steps (SFTP/команды) и защищённые SQL-команды по SSH на TEST-хосте |
| `dev-env-file` | Secret file | Переменные окружения DEV |
| `test-env-file` | Secret file | Переменные окружения TEST |

Для `github-api-token` используется fine-grained PAT с доступом только к репозиторию `Solomentcev/LB_Calc_Web` и разрешением `Pull requests: Read-only`. SSH-ключ `github-ssh` не заменяет API token.

Файлы `dev-env-file` и `test-env-file` формируются на основе соответствующих `.env.example`, но содержат реальные пароли и JWT-секреты. Не добавлять их в Git и не выводить содержимое в Jenkins console log.

Фактический источник env-файлов в pipeline — Credentials `dev-env-file` и `test-env-file`. Bind mount в Jenkins Compose не используется Jenkinsfile и не является источником конфигурации pipeline. При изменении пути локального файла необходимо синхронно проверить bind mount в `infrastructure/jenkins/jenkins/docker-compose.yml`.

### 4.3. Глобальные настройки Jenkins

В **Manage Jenkins → System → Global properties → Environment variables** задаются внутренние адреса стендов. Их фактические значения хранятся в настройках Jenkins и не публикуются в документации:

| Переменная | Значение / назначение |
|---|---|
| `TEST_HOST` | `<TEST_HOST>` — адрес TEST-хоста |

В Jenkinsfile также задан путь к Maven settings:

```text
/var/jenkins_home/.m2/settings.xml
```

Внешние секреты не задаются обычными глобальными переменными — для них используются Jenkins Credentials.

## 5. SSH-доступ Jenkins к TEST

### 5.1. Подключение

Jenkins использует Credential `test-host-ssh` (SSH Username with private key). В TEST pipeline имя пользователя берётся из этого Credential, адрес — из `TEST_HOST`.

На TEST-хосте публичная часть соответствующего ключа должна быть добавлена в `~/.ssh/authorized_keys` пользователя Credential.

### 5.2. Проверка host key

Host key TEST-сервера должен быть проверен по ED25519 fingerprint непосредственно на TEST-хосте. Фактический fingerprint хранится только во внутреннем защищённом реестре, в публичной документации он не приводится:

```text
<ПРОВЕРЕННЫЙ_SSH_HOST_KEY_FINGERPRINT>
```

На DEV-хосте ключ сервера добавлен в файл Jenkins:

```text
/var/jenkins_home/.ssh/known_hosts
```

Проверка fingerprint на TEST-хосте:

```bash
sudo ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub
```

Получение ключа из Jenkins-контейнера выполняется после сверки fingerprint:

```bash
docker exec -u root -it jenkins bash
mkdir -p /var/jenkins_home/.ssh
chmod 700 /var/jenkins_home/.ssh
ssh-keyscan -t ed25519 192.168.88.183 >> /var/jenkins_home/.ssh/known_hosts
chown -R jenkins:jenkins /var/jenkins_home/.ssh
chmod 600 /var/jenkins_home/.ssh/known_hosts
ssh-keygen -lf /var/jenkins_home/.ssh/known_hosts
```

Не добавлять ключ сервера без предварительной проверки fingerprint по доверенному каналу.

`infrastructure/Jenkinsfile.test` использует SSH Pipeline Steps для удалённых команд и передачи файлов. В конфигурацию подключения передаётся `/var/jenkins_home/.ssh/known_hosts`, `allowAnyHosts=false`, а перед началом работы pipeline проверяет наличие записи через `ssh-keygen -F`. Проверка подлинности TEST-сервера не отключается. Для административных SQL-команд пароль MySQL передаётся через stdin OpenSSH-соединения, не попадая в аргументы команды или Jenkins log.

## 6. DEV: запуск и развёртывание

### 6.1. Локальный запуск через Docker Compose

На DEV-хосте в корне репозитория подготовить локальный файл `environments/.secrets/dev.env` на основе `environments/dev/.env.example`. Файл должен содержать актуальный LAN IP Docker-хоста, параметры MySQL/Kafka и уникальные JWT-секреты.

Проверить Compose-конфигурацию:

```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml config -q
```

Запустить весь DEV:

```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml up -d --build
```

Проверить контейнеры и логи:

```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml ps

docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml logs -f
```

Остановить контейнеры, сохранив данные:

```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml down
```

Не добавлять `-v` к `down`, если нет отдельной задачи на удаление данных. MySQL и Kafka хранят данные в `dev_mysql_data` и `dev_kafka_data`.

### 6.2. Автоматический DEV pipeline

Job `LB-CALC-DEV`:

1. Загружает Jenkinsfile из `master`; параметр `SOURCE_BRANCH` по умолчанию выбирает `master`, но позволяет выбрать любую существующую ветку репозитория из списка Git Parameter.
2. Получает commit выбранной ветки и Git tags.
3. Проверяет базовую SemVer-версию по последнему release tag и формирует Maven-версию с суффиксом `-SNAPSHOT`.
3. Формирует Docker tag из версии и номера Jenkins build.
4. Запускает MySQL и Kafka DEV и ожидает их healthcheck.
5. Создаёт отдельную временную MySQL-схему `lb_calc_web_ci_<BUILD_NUMBER>`, выдаёт приложению доступ только к этой схеме и выполняет `mvn clean verify` на ней. Схема удаляется после завершения сборки независимо от результата.
6. Собирает Docker-образы двух приложений.
7. Пересоздаёт только приложения, не затрагивая MySQL/Kafka и их volumes.
8. Проверяет доступность web login endpoint и состояние notification-service.

DEV pipeline не создаёт release tags.

## 7. TEST: запуск и развёртывание

### 7.1. Подготовка TEST-хоста

TEST-хост: `<TEST_HOSTNAME>`, IP `192.168.88.183`, пользователь `<SSH_USER>`.

Jenkins не клонирует репозиторий на TEST-хост. Он передаёт необходимые файлы через SSH Pipeline Steps (SFTP). Рабочий каталог создаётся автоматически:

```text
<TEST_PROJECT_DIR>
```

Внутри каталога pipeline размещает:

- `environments/test/.env` — секретный файл, переданный Jenkins из Credential `test-env-file`;
- `environments/test/docker-compose.yml`;
- Dockerfile основного приложения и notification-service;
- собранные JAR-файлы в каталогах соответствующих модулей.

На TEST-хосте должны быть установлены Docker Engine и Docker Compose V2. GitHub credentials на TEST не нужны.

### 7.2. Ручная проверка TEST

Команды выполняются на TEST-хосте:

```bash
cd <TEST_PROJECT_DIR>

docker compose --env-file environments/test/.env \
  -f environments/test/docker-compose.yml ps

docker compose --env-file environments/test/.env \
  -f environments/test/docker-compose.yml logs -f
```

Остановить TEST, сохранив данные:

```bash
docker compose --env-file environments/test/.env \
  -f environments/test/docker-compose.yml down
```

Не использовать `down -v` при обычном обслуживании: данные хранятся в `test_mysql_data` и `test_kafka_data`.

### 7.3. Автоматический TEST pipeline

Job `LB-CALC-TEST` работает только с `master`.

1. Получает commit из `master` и Git tags.
2. Через GitHub REST API находит merged PR для commit.
3. Находит merged PR, входящие в историю deploy commit, и проверяет, что у каждого ровно одна метка: `version:patch`, `version:minor` или `version:major`.
4. Выбирает наиболее высокий уровень изменения версии среди найденных PR.
5. Рассчитывает SemVer-версию от последнего release tag.
6. По SSH создаёт каталог TEST, передаёт env-файл и Compose-конфигурацию.
7. Запускает MySQL и Kafka TEST и ожидает healthcheck.
8. Через SSH выполняет административные SQL-команды в контейнере `lb-calc-test-mysql`: создаёт отдельную временную схему `lb_calc_web_ci_<BUILD_NUMBER>`, выдаёт `DB_USERNAME` доступ только к ней и запускает `mvn clean verify` с URL этой схемы. Временная схема удаляется после сборки независимо от результата.
9. Передаёт Dockerfile и собранные JAR-файлы на TEST.
10. Пересоздаёт приложения без пересоздания MySQL/Kafka и основной схемы `MYSQL_DATABASE`. При первом запуске основной схемы она должна быть предварительно создана пустой с правами `DB_USERNAME`; Flyway применяет миграции с V1. Последующие деплои используют существующую схему и применяют только новые миграции. `baseline-on-migrate` не используется.
11. Проверяет HTTP-доступность web endpoint `/login` и состояние `notification-service` (контейнер должен быть запущен; отдельная HTTP health-проверка сервиса в pipeline не выполняется).
12. Только после успешной проверки создаёт и отправляет в GitHub tag `vX.Y.Z`.

Docker tag TEST содержит релизную версию и номер Jenkins build. Ошибка на любом этапе до smoke-проверки не должна приводить к публикации нового release tag.

## 8. GitHub Actions и Jenkins: разделение ответственности

Workflow `.github/workflows/java-ci.yml` выполняет CI-проверки на GitHub Actions: проверку PR и Maven build/test. Он не развёртывает приложения.

Jenkins отвечает за развёртывание:
- DEV — только `master`, ручной запуск;
- TEST — только `master` после merge PR и проверки version labels.

Прямые push в `master` не используются. Изменения проходят через PR. Для каждого PR в `master`, который должен попасть в TEST, задаётся ровно одна метка версии.

## 9. Диагностика

### Jenkins

```bash
docker ps --filter name=jenkins
docker logs --tail=200 jenkins
docker exec -u jenkins jenkins sh -lc 'echo "$HOME"; ls -la "$HOME/.ssh"; ssh-keygen -F 192.168.88.183 -f "$HOME/.ssh/known_hosts"'
```

### DEV

```bash
docker ps --filter name=lb-calc-dev
docker volume ls | grep -E 'dev_mysql_data|dev_kafka_data'
```

### TEST

```bash
ssh denis@192.168.88.183
docker ps --filter name=lb-calc-test
docker volume ls | grep -E 'test_mysql_data|test_kafka_data'
```

Если pipeline завершается ошибкой, сначала смотреть полный console log Jenkins и определять конкретный stage/команду. Не отключать `StrictHostKeyChecking`, не удалять volumes и не пересоздавать Credentials наугад.

## 10. Состояние и актуализация документа

Документ фиксирует конфигурацию, подтверждённую актуальными файлами репозитория и сведениями о стендах на **30.11.2026**.

После изменения любого из следующих элементов обновлять этот документ в том же PR:
- IP/hostname стендов и пути размещения;
- Jenkins Compose/Dockerfile/plugins;
- Jenkins jobs, Script Path, SCM branch и triggers;
- Credentials IDs и глобальные переменные Jenkins;
- SSH host key / known_hosts;
- порядок запуска, проверки и развёртывания;
- схема версионирования и release tags.

Фактические значения секретных env-файлов и содержимое Jenkins Credentials в документацию не копировать.

## 11. SonarQube на DEV

SonarQube разворачивается отдельным Compose-стеком и не включается в `environments/dev/docker-compose.yml`. Это изолирует его жизненный цикл от приложений и сохраняет данные при обновлении DEV-приложений.

### 11.1. Состав и доступ

| Компонент | Контейнер | Назначение |
|---|---|---|
| SonarQube Community Build | `lb-calc-dev-sonarqube` | Анализ качества и безопасности кода |
| PostgreSQL 17 | `lb-calc-dev-sonarqube-db` | Постоянное хранилище данных SonarQube |

Используется зафиксированный образ `sonarqube:26.12.0.136340-community`. Веб-интерфейс после запуска доступен по внутреннему адресу DEV-хоста. Фактический адрес не публикуется:

```text
http://192.168.88.210:9000
```

Порт 9000 публикуется только на LAN-адресе DEV-хоста. Не открывать его в Интернет; доступ ограничить доверенной локальной сетью и правилами firewall. При необходимости локального доступа поменять `SONARQUBE_BIND_ADDRESS` на `127.0.0.1` и использовать SSH-туннель.

Compose-файл: `infrastructure/sonarqube/docker-compose.yml`.

### 11.2. Подготовка DEV-хоста

Для небольшого экземпляра SonarQube ориентир — не менее 4 ГБ RAM, 2 CPU и 30 ГБ свободного диска только под SonarQube. На DEV также работают Jenkins, MySQL, Kafka и приложения, поэтому до запуска проверить общий запас ресурсов:

```bash
free -h
nproc
df -h
docker stats --no-stream
```

Для Elasticsearch на Linux требуется настроить параметры ядра. Выполнить на DEV-хосте:

```bash
sudo tee /etc/sysctl.d/99-sonarqube.conf >/dev/null <<'EOF'
vm.max_map_count=524288
fs.file-max=131072
EOF

sudo sysctl --system
sysctl vm.max_map_count
sysctl fs.file-max
```

Значение `vm.max_map_count` должно быть не меньше `524288`. Не ограничивать контейнер SonarQube памятью менее 4 ГБ.

### 11.3. Секреты и запуск

Создать отдельный секретный env-файл на DEV-хосте:

```bash
mkdir -p environments/.secrets
cp infrastructure/sonarqube/.env.example environments/.secrets/sonarqube.env
chmod 600 environments/.secrets/sonarqube.env
```

Заменить `SONAR_DB_PASSWORD` на длинный случайный пароль. Не использовать пароль MySQL, JWT или Jenkins. Env-файл не хранить в Git и не передавать в логи.

Проверить Compose и запустить сервисы:

```bash
docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml config -q

docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml up -d
```

Проверить состояние и запуск:

```bash
docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml ps

docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml logs -f sonarqube
```

Первый запуск может занять несколько минут. Healthcheck SonarQube станет успешным после перехода API состояния в `UP`. Начальные учётные данные официального образа — `admin/admin`; при первом входе необходимо сменить пароль администратора.

### 11.4. Данные и обслуживание

Постоянные данные хранятся в отдельных Docker volumes:

- `dev_sonarqube_postgres_data` — база PostgreSQL;
- `dev_sonarqube_data` — данные и поисковые индексы;
- `dev_sonarqube_extensions` — расширения;
- `dev_sonarqube_logs` — журналы SonarQube.

Обычная остановка без удаления данных:

```bash
docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml down
```

Обновление образа выполняется только после резервного копирования PostgreSQL и проверки пути обновления SonarQube:

```bash
docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml pull

docker compose --env-file environments/.secrets/sonarqube.env \
  -f infrastructure/sonarqube/docker-compose.yml up -d
```

Не использовать `down -v`, `docker volume prune` и удаление перечисленных volumes: это уничтожит результаты анализа и конфигурацию SonarQube. Для резервного копирования PostgreSQL использовать `pg_dump` и хранить копию вне Docker volumes.

### 11.5. Подключение CI/CD

После запуска создать в SonarQube отдельный технический токен для CI (не использовать пароль администратора). Токен сохранить в Jenkins Credentials как Secret text, например с ID `sonarqube-token`. Внутренний адрес сервера для Jenkins-контейнера задаётся в конфигурации Jenkins и не публикуется:

```text
http://192.168.88.210:9000
```

До настройки токена и интеграции в Jenkins/GitHub Actions Quality Gate не считается подключённым и не может блокировать сборки. Настройка Maven Scanner, Quality Gate и проверка доступности из Jenkins выполняются отдельным этапом после подтверждения запуска сервера.

