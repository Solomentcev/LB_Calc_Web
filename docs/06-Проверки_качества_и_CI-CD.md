# Проверки качества и CI/CD

## Проверки Maven

Проверки качества подключены в корневом `pom.xml` и наследуются обоими Maven-модулями:

- `lb-calc-web`;
- `notification-service`.

### Checkstyle

Используется стандартная конфигурация **Google Java Style**, поставляемая вместе с Checkstyle (`google_checks.xml`). Собственная урезанная конфигурация проекта больше не используется.

Версии: Maven Checkstyle Plugin 3.6.0, Checkstyle 10.21.2. Проверяются соглашения Google Java Style, включая форматирование, длину строк, импорты, модификаторы, объявления и документацию.

Проверка выполняется на фазе `validate`, включая тестовые исходники. На текущем этапе Google Java Style включён в режиме формирования отчёта без блокировки сборки: первый запуск выявил 18 379 существующих нарушений в `lb-calc-web`. Это временный режим миграции, а не отключение анализа. Ошибки конфигурации и запуска Checkstyle по-прежнему завершают сборку ошибкой. После устранения накопленных нарушений проверку следует перевести в блокирующий режим (`failOnViolation=true`).

```bash
mvn --batch-mode --no-transfer-progress validate
```

XML-отчёт: `target/checkstyle-result.xml` каждого модуля.

### PMD

Подключён Maven PMD Plugin 3.28.0 со стандартным набором PMD `rulesets/java/quickstart.xml`. Собственные правила и исключения не добавлялись.

PMD анализирует исходный Java-код и ищет распространённые проблемные конструкции: потенциальные ошибки, избыточность, неудачные практики и проблемы сопровождения.

На фазе `verify` формируются отчёт и проверка нарушений. Найденные нарушения блокируют Maven-сборку.

```bash
mvn --batch-mode --no-transfer-progress pmd:pmd pmd:check
```

Отчёт: `target/pmd.xml` и HTML-отчёт в `target/site/pmd.html`.

### SpotBugs (замена FindBugs)

FindBugs больше не развивается как актуальный анализатор; вместо него используется SpotBugs — его поддерживаемый преемник.

Подключён SpotBugs Maven Plugin 4.10.5.0 со стандартными детекторами и настройками. Анализ выполняется по скомпилированному байткоду, поэтому находит в том числе ошибки, которые нельзя надёжно определить только анализом исходного текста.

На фазе `verify` запускаются анализ и проверка найденных дефектов.

```bash
mvn --batch-mode --no-transfer-progress spotbugs:spotbugs spotbugs:check
```

Отчёт: `target/spotbugsXml.xml` и HTML-отчёт в `target/site/spotbugs.html`.
### Отчёты тестирования

Maven Surefire формирует XML-результаты в `target/surefire-reports/` и HTML-отчёт `target/site/surefire-report.html`.

## GitHub Actions

Workflow: `.github/workflows/java-ci.yml`.

При каждом push в любую ветку и при изменениях PR в `master` выполняются:

1. Проверка конфигураций Docker Compose для DEV, TEST и SonarQube.
2. Checkstyle по Google Java Style (пока неблокирующий отчёт для фиксации исходного уровня нарушений).
3. PMD по стандартному quickstart ruleset.
4. SpotBugs со стандартными детекторами.
5. Компиляция, автоматические тесты и Maven verify.
6. Генерация отчётов JaCoCo, PMD, SpotBugs и Surefire.

Отчёты Checkstyle, PMD, SpotBugs, Surefire и JaCoCo публикуются как artifact `java-quality-reports` (срок хранения — 14 дней). Artifact загружается и при неуспешной сборке, если отчёты успели сформироваться.

## Jenkins CI/CD

DEV и TEST pipelines выполняют `mvn clean verify` до сборки Docker-образов и развёртывания. Поскольку Checkstyle, PMD, SpotBugs и JaCoCo подключены к Maven lifecycle в родительском POM, они запускаются и в Jenkins без дублирования конфигурации в Jenkinsfile. На этапе миграции нарушения стиля Google Java Style формируют отчёт, но не блокируют pipeline; ошибки PMD, SpotBugs и тестов должны прерывать pipeline.

## SonarQube

Compose-конфигурация отдельного SonarQube и PostgreSQL находится в `infrastructure/sonarqube/`. Сервер не развёрнут, так как запуск на DEV-хосте отложен.

До развёртывания сервера, создания CI-токена и настройки сетевой доступности SonarQube analysis и Quality Gate не выполняются. Не считать SonarQube проверку пройденной и не использовать фиктивный успешный статус. После подготовки сервера подключить анализ в Jenkins либо через self-hosted GitHub Actions runner, затем сделать Quality Gate обязательным условием сборки и деплоя.

## Подтверждение результата

Статус качества считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Успех отдельного Maven шага или предыдущего commit не подтверждает качество текущего состояния ветки.
