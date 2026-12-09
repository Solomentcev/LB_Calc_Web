# Проверки качества и CI/CD

## Общая схема

Проверки качества централизованы в корневом `pom.xml` и выполняются для двух Maven-модулей:

- `lb-calc-web`;
- `notification-service`.

Локально используется единая команда:

```bash
bash scripts/quality/verify.sh
```

Она выполняет `mvn clean verify`, затем собирает доступные отчёты обоих модулей в единый каталог `.quality-reports/latest/`. Сбор отчётов выполняется и при неуспешном Maven-запуске, чтобы сохранить диагностику этапов, которые успели завершиться.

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

### JUnit / Surefire

Maven Surefire выполняет автоматические тесты и сохраняет XML-результаты в `target/surefire-reports/`. HTML-отчёт формируется в `target/site/surefire-report.html`, если соответствующий report goal успешно выполнен.

## Единый локальный каталог отчётов

Скрипты:

- `scripts/quality/verify.sh` — единая локальная команда проверки и последующей сборки отчётов; параметр `--maven-only` запускает только Maven-проверку для раздельных шагов CI;
- `scripts/quality/collect-reports.sh` — сбор доступных отчётов из `target/` обоих модулей и генерация HTML-индекса.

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
6. Выполнить `mvn clean verify`: Checkstyle запускается на фазе `validate`, затем Maven выполняет компиляцию и тесты, а на фазе `verify` — PMD, SpotBugs, JaCoCo и формирование отчётов тестов.
7. Собрать доступные отчёты качества. Шаг выполняется и при ошибке Maven.
8. Опубликовать единый artifact `java-quality-reports` на 14 дней. Шаг также выполняется при ошибке предыдущих проверок, если runner дошёл до публикации.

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

DEV и TEST pipelines выполняют `mvn clean verify` до сборки Docker-образов и развёртывания. Maven-анализаторы подключены к lifecycle в корневом POM, поэтому Jenkins использует те же версии и правила без отдельной конфигурации анализаторов в Jenkinsfile.

## Критерий подтверждения

Результат считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Локальный dashboard показывает результаты локального запуска и не подменяет статус CI.
