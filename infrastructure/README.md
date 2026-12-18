# Инфраструктура и руководство по эксплуатации

Документ описывает общий порядок настройки DEV/TEST, Docker Compose и Jenkins для LB_Calc_Web. Конкретные адреса, имена машин, SSH fingerprints, персональные пути и внутренние реквизиты намеренно вынесены из публичного репозитория. Для выполнения операций используйте значения из внутреннего защищённого реестра инфраструктуры. При расхождении сначала проверяется реализация в Compose/Jenkinsfile, затем актуализируется документация.

> Секреты, приватные ключи, пароли и содержимое `.env` в репозиторий не добавляются. В документации указаны только расположение файлов и идентификаторы Jenkins Credentials.

## 1. Схема окружений

Используются два изолированных окружения:

- **DEV** — среда разработки и проверки изменений; на ней также может работать Jenkins.
- **TEST** — среда интеграционной проверки релизного кандидата.

Физические адреса, имена хостов, учётные записи, SSH fingerprints и персональные пути не хранятся в публичном репозитории. Эти сведения должны находиться во внутреннем защищённом реестре инфраструктуры. В конфигурациях CI/CD используются переменные окружения и Jenkins Credentials.

## 2. Структура инфраструктурных файлов

| Путь | Назначение |
|---|---|
| `infrastructure/jenkins/jenkins/docker-compose.yml` | Запуск Jenkins-контейнера на DEV-хосте |
| `infrastructure/jenkins/jenkins/Dockerfile` | Сборка собственного Jenkins image с инструментами |
| `infrastructure/jenkins/jenkins/plugins.txt` | Список устанавливаемых Jenkins plugins |
| `infrastructure/Jenkinsfile.dev` | Pipeline сборки и развёртывания DEV |
| `infrastructure/Jenkinsfile.test` | Pipeline сборки, проверки и развёртывания TEST |
| `infrastructure/Jenkinsfile.monitoring` | Pipeline развёртывания централизованного мониторинга DEV/TEST |
| `.github/workflows/build-and-quality.yml` | CI-проверки PR и качества кода |
| `.github/workflows/release-version.yml` | Последовательное SemVer-версионирование PR-коммитов в `master` |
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
| Параметры | `SOURCE_BRANCH` (Git Parameter, по умолчанию `master`) | нет |
| Триггер | ручной запуск | ручной запуск |

Оба pipeline загружают Jenkinsfile из `master`. DEV использует Jenkinsfile и инфраструктурную конфигурацию из `master`, но исходный код приложения получает из ветки `SOURCE_BRANCH`. Параметр должен быть типа **Git Parameter** с типом `PT_BRANCH`, фильтром `origin/(.*)` и значением по умолчанию `master`; в Git SCM Branch Specifier остаётся `*/master`, чтобы Jenkinsfile всегда загружался из основной ветки. TEST работает только с `master`: Jenkins получает последний опубликованный SemVer-тег, проверяет его принадлежность истории `master` и собирает именно этот commit. TEST не запускается по Poll SCM и не содержит параметра очистки основной БД. Плагин `git-parameter` устанавливается из `plugins.txt`; после его добавления Jenkins image необходимо пересобрать командой из раздела 3.2. Pipeline сам объявляет параметр DEV, поэтому после первого запуска обновлённого Jenkinsfile в форме **Build with Parameters** появляется актуальный список веток.

Отдельная Pipeline Job `LB_Calc_Web-Monitoring` использует `infrastructure/Jenkinsfile.monitoring` и запускается вручную. Она развёртывает центральные Grafana/Loki/Prometheus/Alloy на DEV и Alloy/exporters/cAdvisor на TEST. Job не запускается из GitHub Actions и не должна автоматически выполняться при проверке PR.

Оба pipeline создают отдельную временную схему `lb_calc_web_ci_<BUILD_NUMBER>` для Maven-проверок и удаляют её после сборки. Рабочие схемы `lb_calc_web_dev` и `lb_calc_web_test` не используются тестами. Поэтому в `dev-env-file` и `test-env-file` должны быть заданы `MYSQL_ROOT_PASSWORD`, `MYSQL_DATABASE`, `DB_USERNAME`, `DB_PASSWORD` и `DB_URL`; TEST pipeline дополнительно использует `test-host-ssh` для создания и удаления временной схемы в MySQL-контейнере TEST.

### 4.2. Credentials

В Jenkins используются следующие Credentials. Они создаются в **Manage Jenkins → Credentials**; идентификаторы должны совпадать с Jenkinsfile.

| ID | Тип Jenkins Credential | Назначение |
|---|---|---|
| `github-ssh` | SSH Username with private key | Checkout/fetch репозитория и Git-тегов |
| `github-api-token` | Secret text | Больше не используется Jenkins pipeline; GitHub Actions использует встроенный `GITHUB_TOKEN` |
| `test-host-ssh` | SSH Username with private key | SSH Pipeline Steps (SFTP/команды) и защищённые SQL-команды по SSH на TEST-хосте |
| `dev-env-file` | Secret file | Переменные окружения DEV |
| `test-env-file` | Secret file | Переменные окружения TEST |
| `grafana-admin-password` | Secret text | Пароль администратора Grafana для Monitoring pipeline |

GitHub Actions получает права на чтение PR и создание Git-тегов через `permissions` workflow и встроенный `GITHUB_TOKEN`. Отдельный PAT в Jenkins для версионирования не требуется; существующий Credential `github-api-token` можно удалить из Jenkins после перехода обновлённых Jenkinsfiles.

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
ssh-keyscan -t ed25519 <TEST_HOST> >> /var/jenkins_home/.ssh/known_hosts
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

### 6.2. Ручной DEV pipeline

Job `LB-CALC-DEV`:

1. Загружает Jenkinsfile из `master`; параметр `SOURCE_BRANCH` по умолчанию выбирает `master`, но позволяет выбрать любую существующую ветку репозитория из списка Git Parameter.
2. Получает commit выбранной ветки и Git-теги.
3. Берёт последнюю опубликованную SemVer-версию и формирует Maven-версию с суффиксом `-SNAPSHOT`; Jenkins не вычисляет следующую релизную версию.
4. Формирует Docker tag из SNAPSHOT-версии и номера Jenkins build.
5. Запускает MySQL и Kafka DEV и ожидает их healthcheck.
6. Создаёт отдельную временную MySQL-схему `lb_calc_web_ci_<BUILD_NUMBER>`, выдаёт приложению доступ только к этой схеме и выполняет `mvn clean verify` на ней. Схема удаляется после завершения сборки независимо от результата.
7. Собирает Docker-образы двух приложений.
8. Пересоздаёт только приложения, не затрагивая MySQL/Kafka и их volumes.
9. Ожидает Actuator readiness web и notification-service по management endpoints `/actuator/health/readiness` на портах 9081 и 9082; при таймауте выводит логи обоих приложений.

DEV pipeline не создаёт release tags.

## 7. TEST: запуск и развёртывание

### 7.1. Подготовка TEST-хоста

TEST-хост: `<TEST_HOSTNAME>`, IP `<TEST_HOST>`, пользователь `<SSH_USER>`.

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

### 7.3. Ручной TEST pipeline

Job `LB-CALC-TEST` запускается вручную и работает только с `master`.

1. Получает актуальную ветку `master` и Git-теги.
2. Выбирает последний опубликованный SemVer-тег и проверяет, что его commit входит в историю `master`.
3. Переключается на commit выбранного тега; именно эта версия, а не ещё не выпущенный HEAD `master`, собирается и развёртывается.
4. По SSH создаёт каталог TEST, передаёт env-файл и Compose-конфигурацию.
5. Запускает MySQL и Kafka TEST и ожидает healthcheck.
6. Через SSH выполняет административные SQL-команды в контейнере `lb-calc-test-mysql`: создаёт отдельную временную схему `lb_calc_web_ci_<BUILD_NUMBER>`, выдаёт `DB_USERNAME` доступ только к ней и запускает `mvn clean verify` с URL этой схемы. Временная схема удаляется после сборки независимо от результата.
7. Передаёт Dockerfile и собранные JAR-файлы на TEST.
8. Пересоздаёт приложения без пересоздания MySQL/Kafka и основной схемы `MYSQL_DATABASE`. При первом запуске основной схемы она должна быть предварительно создана пустой с правами `DB_USERNAME`; Flyway применяет миграции с V1. Последующие деплои используют существующую схему и применяют только новые миграции. `baseline-on-migrate` не используется.
9. Ожидает Actuator readiness web и `notification-service` по `/actuator/health/readiness` на портах 9081 и 9082; при таймауте выводит логи обоих приложений.

Jenkins не рассчитывает SemVer и не создаёт Git-теги. Docker tag TEST содержит релизную версию и номер Jenkins build.

## 8. GitHub Actions и Jenkins: разделение ответственности

Workflow `.github/workflows/build-and-quality.yml` запускается для PR в `master`, push в `master` и вручную. Push в feature-ветки без PR не создаёт дублирующий запуск. Проверка единственной метки версии PR выполняется отдельной лёгкой job до запуска MySQL/Kafka и полного Maven CI; итоговая обязательная job `Сборка и проверки` агрегирует результаты. Полный CI дополнительно проверяет workflow через actionlint и shell-скрипты через `bash -n`/ShellCheck. Workflow не развёртывает приложения.

Workflow `.github/workflows/release-version.yml` запускается при push в `master` или вручную из `master`. Перед тегированием он ожидает успешный CI для того же commit SHA и выполняет checkout именно этого SHA. Далее последовательно обрабатывает первые-parent-коммиты, находит связанный merged PR, проверяет метку версии, рассчитывает SemVer и создаёт аннотированный Git-тег. Ручной запуск по умолчанию работает в режиме `dry_run` и не публикует теги. Повторный запуск продолжает обработку после последнего опубликованного тега; Jenkins не участвует в расчёте SemVer и публикации тегов.

Jenkins отвечает за сборку и развёртывание:
- DEV — ручной запуск; сборка выбранной ветки с `SNAPSHOT`;
- TEST — ручной запуск; сборка и развёртывание последнего опубликованного SemVer-тега;
- Monitoring — ручной запуск; развёртывание компонентов мониторинга DEV/TEST.

Прямые push в `master` не используются. Изменения проходят через PR и объединяются методом Squash. Для каждого PR в `master` задаётся ровно одна метка версии.

## 9. Диагностика

### Jenkins

```bash
docker ps --filter name=jenkins
docker logs --tail=200 jenkins
docker exec -u jenkins jenkins sh -lc 'echo "$HOME"; ls -la "$HOME/.ssh"; ssh-keygen -F <TEST_HOST> -f "$HOME/.ssh/known_hosts"'
```

### DEV

```bash
docker ps --filter name=lb-calc-dev
docker volume ls | grep -E 'dev_mysql_data|dev_kafka_data'
```

### TEST

```bash
ssh <SSH_USER>@<TEST_HOST>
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
