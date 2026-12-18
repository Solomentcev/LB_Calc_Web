# Проверки качества и CI/CD

## Общая схема

Проверки качества централизованы в корневом `pom.xml` и применяются к двум Maven-модулям:

- `lb-calc-web`;
- `notification-service`.

Локальная полная проверка:

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

Она запускает Checkstyle, PMD, SpotBugs, модульные и интеграционные тесты, а также формирует отчёты Maven и JaCoCo. Чтобы дополнительно собрать единый HTML-дашборд, используйте локальный сценарий:

```bash
bash .github/scripts/quality/verify.sh
```

Сценарий выполняет `clean verify`, затем собирает все доступные отчёты. Сбор отчётов выполняется и при ошибке Maven, чтобы сохранить результаты уже завершившихся этапов. Для запуска только Maven-проверок без подготовки дашборда используйте непосредственно `mvn clean verify`.

Локальный результат находится в `.quality-reports/latest/index.html`. Каталог исключён из Git и пересоздаётся при каждом запуске; история локальных запусков не хранится.

## Анализаторы и тестирование

### Checkstyle

- Maven Checkstyle Plugin: 3.6.0.
- Checkstyle engine: 10.21.2.
- Конфигурация: `config/quality/checkstyle.xml`, основана на Google Java Style и адаптирована к соглашениям проекта.
- Проверяются основные и тестовые Java-исходники обоих модулей.
- Максимальная длина строки Java-кода — 100 символов.
- Проверка подключена к фазе `validate`; нарушения блокируют Maven-сборку.
- XML-отчёт каждого модуля: `target/checkstyle-result.xml`.

### PMD

- Maven PMD Plugin: 3.28.0.
- Набор правил: `config/quality/pmd-ruleset.xml`, основан на `rulesets/java/quickstart.xml`.
- Исключены правила `GuardLogStatement` и `UnnecessaryConstructor`; остальные подавления задаются точечно в исходном коде.
- Анализ и проверка подключены к фазе `process-sources`.
- XML-отчёт каждого модуля: `target/pmd.xml`.

Версия PMD engine отдельно в корневом POM не зафиксирована.

### SpotBugs

- SpotBugs Maven Plugin: 4.10.5.0.
- Анализируется скомпилированный байткод.
- Исключения ограничены конфигурацией `config/quality/spotbugs-exclude.xml`.
- Анализ и проверка подключены к фазе `process-classes`.
- XML-отчёт каждого модуля: `target/spotbugsXml.xml`.

### JaCoCo

- JaCoCo: 0.8.13.
- Агент подключается к тестам.
- HTML/XML-отчёт покрытия формируется на фазе `verify` в `target/site/jacoco/`.
- Порог покрытия и блокирующий coverage gate пока не настроены.

### Модульные тесты / Surefire

- Maven Surefire Plugin: 3.5.2.
- Выполняет модульные тесты по стандартным шаблонам Surefire.
- Классы с суффиксом `*IntegrationTest` исключены из Surefire.
- XML-результаты: `target/surefire-reports/`.

### Интеграционные тесты / Failsafe

- Maven Failsafe Plugin: 3.5.2.
- Запускает классы `*IntegrationTest` на фазах `integration-test` и `verify`.
- Интеграционные тесты основного приложения используют тестовую MySQL 8.4; инфраструктурные зависимости GitHub Actions включают Kafka 4.0.0.
- XML-результаты: `target/failsafe-reports/`.

Surefire и Failsafe имеют отдельные шаги в GitHub Actions. При локальном `mvn clean verify` оба набора выполняются в одном Maven lifecycle.

## Единый локальный каталог отчётов

Скрипты расположены в `.github/scripts/quality/`:

- `verify.sh` — локальный сценарий Maven-проверки с последующей сборкой отчётов;
- `collect-reports.sh` — сбор доступных отчётов обоих Maven-модулей и генерация HTML-дашборда;
- `generate-html-reports.py` — формирование HTML-представлений статического анализа;
- `create-summary.py` — формирование Markdown-сводки результатов.

Структура результата:

```text
.quality-reports/
└── latest/
    ├── index.html
    ├── summary.md
    ├── checkstyle/
    ├── pmd/
    ├── spotbugs/
    ├── jacoco/
    └── tests/
        ├── lb-calc-web/
        └── notification-service/
```

Открыть дашборд в Linux:

```bash
xdg-open .quality-reports/latest/index.html
```

Исходные Maven-отчёты в `target/` не изменяются. HTML-дашборд содержит ссылки на читаемые отчёты; XML сохраняются как исходные машинно-читаемые результаты. Если этап не успел сформировать отчёт, это явно отображается в индексе.

## GitHub Actions

Workflow: `.github/workflows/build-and-quality.yml`.

Запуск выполняется при каждом push в любую ветку, при PR в `master` и вручную. Для PR дополнительно проверяется наличие ровно одной метки версии: `version:patch`, `version:minor` или `version:major`.

В workflow проверки вынесены в отдельные шаги, чтобы в интерфейсе GitHub Actions были видны самостоятельные результаты:

1. Получение исходного кода.
2. Настройка JDK 17 и кеша Maven.
3. Проверка метки версии PR.
4. Проверка Docker Compose приложений DEV.
5. Проверка Docker Compose приложений TEST.
6. Проверка Docker Compose мониторинга DEV.
7. Проверка Docker Compose мониторинга TEST.
8. Checkstyle для `lb-calc-web`.
9. Checkstyle для `notification-service`.
10. PMD — статический анализ исходного кода обоих модулей.
11. Компиляция основного и тестового исходного кода обоих модулей.
12. SpotBugs — анализ и проверка байткода обоих модулей.
13. Модульные тесты `lb-calc-web` (Surefire).
14. Модульные тесты `notification-service` (Surefire).
15. Интеграционные тесты `lb-calc-web` (Failsafe).
16. Формирование отчётов тестов и покрытия JaCoCo.
17. Сбор доступных отчётов, включая результаты этапов до возможного сбоя.
18. Публикация Markdown-сводки в GitHub Actions Step Summary.
19. Публикация артефакта `java-quality-reports` сроком на 14 дней.

Команды Maven разделены по типу проверки. Флаги пропуска исключают повторный запуск Checkstyle, PMD, SpotBugs и модульных тестов на последующих этапах. Интеграционные тесты выполняются отдельно от модульных. Отчёты и сводка собираются с условием `always()`, поэтому доступны и при ошибке одного из предыдущих этапов, если сам runner продолжает работу.

Используемые GitHub Actions:

- `actions/checkout@v5`;
- `actions/setup-java@v5`;
- `actions/github-script@v8`;
- `actions/upload-artifact@v6`.

GitHub Actions публикует HTML/XML-отчёты как артефакт конкретного запуска. Отчёты не коммитятся в ветку и не публикуются в GitHub Pages. Отдельный SonarQube Server не используется.

## SonarJava локально

Для дополнительного анализа правилами SonarJava применяется плагин SonarQube for IDE (ранее SonarLint) в IntelliJ IDEA. Он работает локально без SonarQube Server, Cloud, токена и контейнеров. SonarJava не включён в Maven lifecycle или GitHub Actions.

## Версионирование релизов

Workflow: `.github/workflows/release-version.yml`.

После push в `master` workflow последовательно обрабатывает коммиты первой родительской цепочки после исходного commit версионирования. Для каждого коммита GitHub API находит связанный merged PR; workflow проверяет наличие ровно одной метки `version:patch`, `version:minor` или `version:major`, рассчитывает следующую SemVer-версию и создаёт аннотированный Git-тег на commit PR.

Параллельные запуски сериализованы. Каждый запуск повторно сканирует все коммиты после последнего опубликованного тега, поэтому новый push не приводит к потере ожидающих событий. При отсутствии PR, некорректной метке или конфликте тега workflow завершается ошибкой; версия не назначается молча. Повторный запуск продолжает обработку с последнего созданного тега.

Исходная точка новой схемы — commit `66233a10eb22ac3a5dbaeb94ef84390a42b44a7e`; предыдущие коммиты не получают новые теги задним числом. Базовая версия — `v0.2.1`, поэтому первый PR с `version:patch` после этой точки получает `v0.2.2`.

## Jenkins CI/CD

Jenkins pipelines отвечают за сборку Docker-образов и развёртывание:
- DEV — ручная сборка выбранной ветки с суффиксом `-SNAPSHOT`, основанная на последнем опубликованном SemVer-теге;
- TEST — ручная сборка и развёртывание последнего опубликованного SemVer-тега из истории `master`;
- Monitoring — ручное развёртывание компонентов мониторинга DEV/TEST.

DEV и TEST перед сборкой образов выполняют Maven `clean verify`. Для проверок используется отдельная временная схема MySQL, которая удаляется после сборки; рабочие схемы стендов не используются. Jenkins не рассчитывает SemVer и не создаёт Git-теги. Конкретные параметры стендов и Jenkins credentials задаются в Jenkins и env-файлах, а не в этом документе.

## Критерий подтверждения

Результат считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Локальный дашборд показывает результаты локального запуска и не подменяет статус CI.
