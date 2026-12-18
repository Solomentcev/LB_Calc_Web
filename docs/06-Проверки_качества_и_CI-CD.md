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

Полная CI-сборка запускается при push в `master`, при изменениях PR в `master` и вручную. Push в feature-ветки без PR не запускает второй идентичный workflow-run; изменения PR проверяются событием `pull_request`.

Проверка метки версии PR вынесена в отдельную лёгкую job и выполняется до запуска MySQL, Kafka и Maven. Каждый PR обязан иметь ровно одну метку: `version:patch`, `version:minor` или `version:major`. Метка обязательна независимо от состава изменений и явно определяет тип увеличения SemVer. Отсутствие метки, несколько меток или неизвестная метка блокируют CI. Отдельная job `Проверка синтаксиса Jenkinsfile` запускается независимо от результата проверки метки и проверяет Groovy-синтаксис всех трёх Jenkinsfile. Итоговая job `Сборка и проверки` агрегирует результаты проверки метки, Jenkinsfile и полного набора проверок; именно её статус используется как обязательный check для `master`.

Java-проверки выполняются тремя Maven jobs: статический анализ, Surefire (`test`) и Failsafe (`integration-test` + `failsafe:verify`). Job статического анализа сначала один раз компилирует оба модуля до `process-classes` с отключёнными анализаторами, затем запускает Checkstyle, PMD и SpotBugs параллельно тремя Maven-процессами на одном runner. Анализаторы работают в offline-режиме: их плагины и зависимости предварительно разрешаются на этапе Maven lifecycle, а параллельные процессы используют общий уже заполненный Maven cache. Так устраняется повторная компиляция и сохраняется один Maven cache без одновременной загрузки зависимостей из Maven Central. Unit и Integration остаются отдельными jobs с независимыми MySQL и Kafka services. Сводная job скачивает результаты, использует уже скомпилированные классы из Unit job, объединяет данные JaCoCo и формирует единый комплект HTML/XML-отчётов без повторного `test-compile`. HTML-отчёты PMD и SpotBugs строятся общим скриптом из XML: соответствующие Maven-плагины в текущей конфигурации не создают `target/site/pmd.html` и `target/site/spotbugs.html`.

Отдельные jobs проверяют синтаксис GitHub Actions, shell-скрипты, Jenkinsfile, Docker Compose и конфигурации мониторинга. Результаты агрегируются job `Сборка и проверки`. Отдельный SonarQube Server не используется.

Используемые GitHub Actions:

- `actions/checkout@v5`;
- `actions/setup-java@v5`;
- `actions/github-script@v8`;
- `actions/upload-artifact@v6`;
- `reviewdog/action-actionlint@v1`.

## SonarJava локально

Для дополнительного анализа правилами SonarJava применяется плагин SonarQube for IDE (ранее SonarLint) в IntelliJ IDEA. Он работает локально без SonarQube Server, Cloud, токена и контейнеров. SonarJava не включён в Maven lifecycle или GitHub Actions.

## Версионирование релизов

Workflow: `.github/workflows/release-version.yml`.

После push в `master` workflow сначала ожидает успешное завершение `Сборка и проверки` для того же commit SHA. Только после этого запускается расчёт SemVer и публикация тегов. Checkout закреплён за SHA события, поэтому более поздний push не может попасть в релиз до прохождения собственного CI.

Workflow последовательно обрабатывает коммиты первой родительской цепочки после исходного commit версионирования. Для каждого коммита GitHub API находит связанный merged PR. Для каждого PR обязательна ровно одна метка `version:patch`, `version:minor` или `version:major`; соответствующая версия увеличивается и создаётся аннотированный Git-тег. Отсутствие метки, несколько меток или неизвестная метка завершают workflow ошибкой — коммит не пропускается без версионирования.

Параллельные запуски сериализованы. Каждый запуск повторно сканирует все коммиты после последнего опубликованного тега, поэтому новый push не приводит к потере ожидающих событий. При отсутствии PR, некорректной метке, неуспешном CI или конфликте тега workflow завершается ошибкой; версия не назначается молча. Повторный запуск продолжает обработку с последнего созданного тега.

Ручной запуск из `master` имеет параметр `dry_run`, включённый по умолчанию. В этом режиме workflow рассчитывает версии и показывает план тегирования, но не публикует теги. Для фактической ручной публикации параметр нужно явно отключить.

Исходная точка новой схемы — commit `66233a10eb22ac3a5dbaeb94ef84390a42b44a7e`; предыдущие коммиты не получают новые теги задним числом. Базовая версия — `v0.2.1`, поэтому первый PR с `version:patch` после этой точки получает `v0.2.2`.

## Jenkins CI/CD

Jenkins pipelines отвечают за сборку Docker-образов и развёртывание:

- DEV — ручная сборка выбранной ветки с суффиксом `-SNAPSHOT`, основанная на последнем опубликованном SemVer-теге;
- TEST — ручная сборка и развёртывание последнего опубликованного SemVer-тега из истории `master`;
- Monitoring — ручное развёртывание компонентов мониторинга DEV/TEST.

Все три Jenkins pipeline имеют ограничение максимальной длительности. DEV и TEST перед сборкой образов параллельно выполняют пять независимых Maven jobs: Checkstyle (`validate`), PMD (`process-sources`), SpotBugs (`process-classes`), модульные тесты (`test`) и интеграционные тесты (`verify`). Каждая job работает в отдельном workspace и с отдельным локальным Maven repository; исходники всех jobs соответствуют одному commit SHA. Unit и Integration используют разные временные MySQL-схемы с автоматической очисткой. Kafka используется совместно; интеграционный тест создаёт уникальные имена топика и consumer group. После параллельных jobs объединяются JaCoCo exec-файлы, формируются отчёты, а JAR из integration workspace передаётся в существующий этап развёртывания. Рабочие схемы стендов не используются.

После развёртывания DEV и TEST проверяют не только состояние контейнера, но и Actuator readiness обоих Spring Boot приложений: `/actuator/health/readiness` на management-портах 9081 и 9082. При таймауте pipeline выводит логи обоих приложений.

Monitoring pipeline перед обновлением конфигурации DEV проверяет staged-копию обязательных файлов в named volume и копирует её в рабочую конфигурацию. На TEST архив сначала распаковывается во временный staging-каталог; Compose и Alloy config проверяются на наличие, а Compose валидируется с TEST env до установки в рабочие пути. После запуска DEV проверяются HTTP readiness Grafana, Loki и Prometheus, пять DEV scrape targets и реальные записи DEV в Loki за последние 24 часа. Затем pipeline запускает TEST agent/exporters и проверяет HTTP-доступность MySQL exporter, Kafka exporter и cAdvisor. Финальный этап проверяет пять TEST scrape targets, свежие host metrics TEST через Remote Write (выборка не старше 120 секунд) и реальные записи TEST в Loki за последние 24 часа. В сумме проверяются все 10 scrape targets. Временные TEST env-файлы и архив удаляются в `finally`; ошибка очистки завершает pipeline ошибкой.

Jenkins не рассчитывает SemVer и не создаёт Git-теги. Конкретные параметры стендов и Jenkins credentials задаются в Jenkins и env-файлах, а не в этом документе.

## Критерий подтверждения

Результат GitHub CI считается подтверждённым только по завершённому run для конкретного commit SHA. Результат развёртывания считается подтверждённым только по успешному Jenkins build соответствующей job и стенда. Локальный дашборд показывает результаты локального запуска и не подменяет статусы CI/CD.
