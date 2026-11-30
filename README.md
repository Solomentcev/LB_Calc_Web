# LB_CALC_WEB

## Описание

Приложение для расчёта размеров и визуализации автоматических камер хранения и постаматов.

Проект состоит из двух Spring Boot-приложений и инфраструктуры:
- `lb-calc-web` — основное web-приложение;
- `notification-service` — отдельное Spring Boot-приложение, обрабатывающее Kafka-события пользовательских учётных записей;
- MySQL 8.4 — хранение данных;
- Kafka 4.0 — асинхронная коммуникация.

MySQL и Kafka запускаются только в Docker. Оба приложения можно запускать в Docker Compose или независимо из IntelliJ IDEA.

## Технологии

- Java 17, Spring Boot 3.5.3
- Spring Data JPA / Hibernate, Spring Security / JWT
- Spring Kafka, Thymeleaf
- MySQL 8.4, Apache Kafka 4.0
- Docker / Docker Compose, Flyway, Maven

## Два стенда

Используются два независимых стенда: DEV и TEST. Каждый размещается на отдельном ноутбуке и имеет собственные MySQL, Kafka и Docker volumes. Структура и имена параметров одинаковы, значения отличаются.

```text
environments/
├── dev/
│   ├── .env.example
│   └── docker-compose.yml
├── test/
│   ├── .env.example
│   └── docker-compose.yml
└── .secrets/              # локальные файлы, не коммитятся
    ├── dev.env
    └── test.env
```

Создать локальные файлы с секретами:
```bash
mkdir -p environments/.secrets
cp environments/dev/.env.example environments/.secrets/dev.env
cp environments/test/.env.example environments/.secrets/test.env
```

В каждом файле указывается LAN IP соответствующего Docker-хоста в `DOCKER_HOST_ADDRESS` (адрес желательно закрепить через DHCP reservation), а также собственные пароли и JWT-секреты. Файлы `environments/.secrets/*.env` не добавляются в Git. На разных ноутбуках можно использовать одинаковые номера портов.

## Единая адресация приложений

Адреса зависят от способа запуска:
- приложения из IntelliJ IDEA подключаются к MySQL и Kafka по адресу Docker-хоста: `DOCKER_HOST_ADDRESS:MYSQL_PORT` и `DOCKER_HOST_ADDRESS:KAFKA_EXTERNAL_PORT`;
- приложения внутри Docker Compose подключаются по внутренним адресам сети Compose: `mysql:3306` и `kafka:9092`.

Compose публикует внешние порты MySQL и Kafka на Docker-хосте. Kafka использует отдельные INTERNAL и EXTERNAL listeners: контейнеры обращаются к `kafka:9092`, а внешние клиенты — к адресу `DOCKER_HOST_ADDRESS:KAFKA_EXTERNAL_PORT`. Имя topic задаётся через `KAFKA_TOPIC_USER_EVENTS`, число partitions — через `KAFKA_TOPIC_USER_EVENTS_PARTITIONS`. В одноброкерной конфигурации replication factor равен 1.

## Запуск DEV из Docker

Для локальной Docker-сборки сначала собрать JAR-файлы из корня проекта:
```bash
mvn -B clean package -DskipTests
```

Затем запустить инфраструктуру и приложения:
```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml up -d --build
```

При ручном запуске Compose использует значения по умолчанию `APP_VERSION=0.1.0-SNAPSHOT` и `IMAGE_TAG=local`. Эти параметры не хранятся в `.env`; Jenkins передаёт собственные значения при deployment. Штатное развёртывание TEST выполняет Jenkins на втором ноутбуке и передаёт туда собранные JAR-файлы.

Остановка без удаления данных:
```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml down
```

## Независимый запуск приложений из IntelliJ IDEA

MySQL и Kafka остаются в Docker. Чтобы запустить приложение из IDEA, остановить только его контейнер:
```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml stop lb-calc-web
# или
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml stop notification-service
```

Запустить приложение из IDEA, передав переменные из `environments/.secrets/dev.env` (например, через EnvFile plugin или Environment variables в Run Configuration). Второе приложение и инфраструктура продолжают работать. Для возврата приложения в Docker:
```bash
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml up -d lb-calc-web
# или
docker compose --env-file environments/.secrets/dev.env \
  -f environments/dev/docker-compose.yml up -d notification-service
```

Для подключения контейнеров к LAN IP Docker-хоста опубликованные порты должны быть доступны с Docker bridge-сети и разрешены локальным firewall.

## Конфигурация

- `lb-calc-web/src/main/resources/application.properties` — настройки основного приложения.
- `notification-service/src/main/resources/application.properties` — настройки notification-service.
- `lb-calc-web/src/main/resources/size-bounds.properties` — доменные геометрические ограничения, не настройки стенда.
- Локальные файлы `environments/.secrets/dev.env` и `environments/.secrets/test.env` содержат параметры приложений и инфраструктуры; они не коммитятся. Jenkins получает соответствующие файлы из Credentials типа Secret file.

Flyway автоматически применяет миграции при запуске основного приложения. Hibernate использует `ddl-auto=validate`.

## CI/CD и версионирование

GitHub Actions выполняет CI-проверки: проверяет метку версии PR в `master`, собирает проект и запускает тесты. Развёртыванием занимаются две Jenkins Pipeline Job:

- `LB-CALC-DEV` — сборка выбранной рабочей ветки (`refactor-main`, `feature/*`, `refactor/*`, `bugfix/*`) и развёртывание DEV;
- `LB-CALC-TEST` — сборка `master` после merge PR, проверка единственной метки `version:patch|minor|major`, расчёт SemVer и развёртывание TEST.

DEV использует версию последнего релиза с суффиксом `-SNAPSHOT`. TEST создаёт release tag только после успешной сборки, развёртывания и smoke-проверки. Подробные инструкции по конфигурации Jenkins, Credentials, SSH, запуску и обслуживанию стендов, а также диагностике находятся в [руководстве по инфраструктуре](infrastructure/README.md).

## Сброс данных

`docker compose down -v` удаляет volumes и все данные текущего стенда. Выполнять только при осознанном полном сбросе.

## Документация

Навигация по документации, назначение каждого документа и правила разделения фактов реализации и целевых требований описаны в [индексе документации](docs/README.md). Инструкции по стендам и эксплуатации находятся в [руководстве по инфраструктуре](infrastructure/README.md).

| Документ | Назначение |
|---|---|
| [Техническое задание](docs/01-Техническое_задание.md) | Назначение системы, бизнес-правила и пользовательские сценарии |
| [Функциональные требования](docs/02-Функциональные_требования.md) | Проверяемые требования и критерии приёмки |
| [Доменная модель](docs/03-Доменная_модель.md) | Предметные сущности, связи и инварианты |
| [Бизнес-логика и состояние реализации](docs/04-Бизнес-логика_и_состояние_реализации.md) | Фактическое поведение и выявленные расхождения |
| [Архитектура и техническое проектирование](docs/05-Архитектура_и_техническое_проектирование.md) | Архитектура, API, безопасность, хранение данных и инфраструктура |
| [Инфраструктура и руководство по эксплуатации](infrastructure/README.md) | DEV/TEST, Docker Compose, Jenkins, Credentials, SSH, CI/CD и диагностика |
