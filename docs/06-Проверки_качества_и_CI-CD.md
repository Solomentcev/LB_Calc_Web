# Проверки качества и CI/CD

## Общая схема

Проверки качества централизованы в корневом `pom.xml` и выполняются для двух Maven-модулей:

- `lb-calc-web`;
- `notification-service`.

Локально используется единая команда:

```bash
mvn clean verify
```

Она выполняет модульные и интеграционные тесты, анализаторы и формирование покрытия. Для подготовки единого HTML-дашборда после проверки используется скрипт сбора отчётов; локальный сценарий-обёртка `bash scripts/quality/verify.sh` также остаётся доступен. Сбор отчётов выполняется и при неуспешном Maven-запуске, чтобы сохранить диагностику этапов, которые успели завершиться.

В GitHub Actions Maven-команда запускается тем же скриптом в режиме `--maven-only`, а сбор отчётов вынесен в отдельный шаг. Это позволяет видеть в интерфейсе CI отдельно результат Maven и отдельно результат подготовки отчётов, не запуская Maven lifecycle повторно.

Локальная точка входа: `.quality-reports/latest/index.html`. Каталог находится внутри рабочей копии проекта, но исключён из Git через корневой `.gitignore`. Он пересоздаётся при каждом запуске сценария; история локальных запусков не хранится.

## Анализаторы и тестирование

### Checkstyle

- Maven Checkstyle Plugin: 3.6.0.
- Checkstyle engine: 10.21.2.
- Конфигурация: `config/checkstyle.xml`, основана на Google Java Style и адаптирована к соглашениям проекта.
- Проверяются основные и тестовые Java-исходники.
- Максимальная длина строки Java-кода — 100 символов.
- Проверка подключена к фазе `validate`; нарушения блокируют Maven-сборку.
- XML-отчёт каждого модуля: `target/checkstyle-result.xml`.

### PMD

- Maven PMD Plugin: 3.28.0.
- Набор правил: `config/pmd-ruleset.xml`, основан на `rulesets/java/quickstart.xml`.
- Исключены правила `GuardLogStatement` и `UnnecessaryConstructor`.
- Проверка и формирование XML-отчёта подключены к фазе `verify`.
- XML-отчёт каждого модуля: `target/pmd.xml`.

Версия самого PMD engine отдельно в корневом POM не зафиксирована; её не следует считать закреплённой до отдельного решения по dependency management.

### SpotBugs

- SpotBugs Maven Plugin: 4.10.5.0.
- Анализируется скомпилированный байткод.
- Исключения ограничены конфигурацией `config/spotbugs-exclude.xml`.
- Анализ и проверка подключены к фазе `verify`.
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
- В текущем наборе к интеграционным относятся `PersistenceIntegrationTest` и `FindOrCreateLockIntegrationTest`; они проверяют работу с реальной тестовой БД.
- В GitHub Actions интеграционные тесты выполняются при доступных MySQL 8.4 и Kafka 4.0.0.
- XML-результаты: `target/failsafe-reports/`.

Surefire и Failsafe имеют отдельные шаги в CI. При локальном `mvn clean verify` выполняются оба набора тестов.

## Единый локальный каталог отчётов

Скрипты:

- `scripts/quality/verify.sh` — локальный сценарий проверки с последующей сборкой отчётов;
- `scripts/quality/collect-reports.sh` — сбор доступных отчётов Surefire, Failsafe, Checkstyle, PMD, SpotBugs и JaCoCo из `target/` обоих модулей и генерация HTML-индекса.

Результат:

```text
.quality-reports/
└── latest/
    ├── index.html
    ├── checkstyle/
    ├── pmd/
    ├── spotbugs/
    ├── jacoco/
    └── tests/
```

Открыть dashboard в Linux:

```bash
xdg-open .quality-reports/latest/index.html
```

Исходные Maven-отчёты в `target/` не изменяются. Dashboard содержит ссылки на доступные отчёты по каждому модулю; отсутствующий отчёт обозначается как не сформированный, например если сборка остановилась на более раннем этапе.

## GitHub Actions

Workflow: `.github/workflows/java-ci.yml`.

Шаги workflow отображаются в следующем порядке:

1. Получить исходный код.
2. Настроить JDK 17 и кеш Maven.
3. Для PR проверить наличие ровно одной метки версии.
4. Проверить Docker Compose DEV.
5. Проверить Docker Compose TEST.
6. Очистить результаты предыдущей сборки (`mvn clean`).
7. Проверить стиль кода (Checkstyle).
8. Выполнить модульные тесты (Surefire).
9. Выполнить интеграционные тесты (Failsafe); на этом этапе также выполняются необходимые фазы компиляции и упаковки.
10. Выполнить статический анализ (PMD).
11. Проверить байткод (SpotBugs).
12. Сформировать отчёт покрытия (JaCoCo).
13. Собрать доступные отчёты качества. Шаг выполняется и при ошибке предыдущих проверок.
14. Опубликовать единый artifact `java-quality-reports` на 14 дней. Шаг также выполняется при ошибке предыдущих проверок, если runner дошёл до публикации.

Проверки запускаются отдельными Maven-командами. Флаги пропуска в шаге Failsafe предотвращают повторный запуск модульных тестов и повторное выполнение PMD/SpotBugs. JaCoCo собирает данные обоих наборов тестов и формирует отчёт на фазе `verify`. Шаги тестирования и анализаторов продолжают выполняться независимо от неуспеха предыдущей проверки, если workflow не отменён.

Используемые GitHub Actions:

- `actions/checkout@v5`;
- `actions/setup-java@v5`;
- `actions/github-script@v8`;
- `actions/upload-artifact@v6`.

JavaScript Actions обновлены до версий с поддержкой Node.js 24. Это runtime самих GitHub Actions и не меняет версию Java приложения (JDK 17).

Запуск выполняется при каждом push в любую ветку, при PR в `master` и вручную. Проверки Docker Compose остаются для DEV и TEST окружений. Отдельный SonarQube Server не используется.

Артефакт доступен на странице конкретного workflow run в разделе Artifacts. Отчёты не коммитятся в ветку и не публикуются в GitHub Pages.

## SonarJava локально

Для дополнительного анализа правилами SonarJava используется плагин SonarQube for IDE (ранее SonarLint) в IntelliJ IDEA. Он работает локально без SonarQube Server, Cloud, токена и контейнеров. SonarJava не включён в Maven lifecycle или GitHub Actions: автономного поддерживаемого CLI-режима этого движка без серверной части нет.

## Jenkins CI/CD

DEV и TEST pipelines выполняют `mvn clean verify` до сборки Docker-образов и развёртывания. Maven Surefire и Failsafe разделяют модульные и интеграционные тесты; Maven-анализаторы подключены к lifecycle в корневом POM, поэтому Jenkins использует те же версии и правила без отдельной конфигурации анализаторов в Jenkinsfile.

## Критерий подтверждения

Результат считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Локальный dashboard показывает результаты локального запуска и не подменяет статус CI.
