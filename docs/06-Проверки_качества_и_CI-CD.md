# Проверки качества и CI/CD

## Проверки Maven

Проверки качества подключены в корневом `pom.xml` и наследуются обоими Maven-модулями:

- `lb-calc-web`;
- `notification-service`.

### Checkstyle

Конфигурация: `config/checkstyle/checkstyle.xml`.

Проверяются:
- отсутствие табуляции в Java-файлах;
- перевод строки в конце каждого Java-файла;
- отсутствие неиспользуемых импортов;
- отсутствие избыточных импортов из того же пакета;
- порядок модификаторов.

Нарушения блокируют фазу Maven `validate`. Правила намеренно не вводят обязательное раскрытие wildcard-import и ограничение длины строки: эти ограничения не соответствовали текущему стилю существующего кода и создавали бы большой несвязанный diff. Их можно вводить отдельным согласованным рефакторингом.

Локальный запуск:

```bash
mvn --batch-mode --no-transfer-progress validate
```

Результат для каждого модуля: `target/checkstyle-result.xml`.

### JaCoCo

JaCoCo подключает Java agent при выполнении тестов и формирует HTML/XML-отчёт на фазе `verify`.

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

Отчёты:
- `lb-calc-web/target/site/jacoco/index.html`;
- `lb-calc-web/target/site/jacoco/jacoco.xml`;
- аналогичные файлы в `notification-service/target/site/jacoco/`, если модуль выполняет тесты.

Порог покрытия пока не установлен: сначала необходимо зафиксировать подтверждённый baseline и определить реалистичные целевые значения для доменной логики, сервисов и контроллеров. Отсутствие порога не означает, что отчёт покрытия пропускается.

### Отчёты тестирования

Maven Surefire формирует XML-результаты в `target/surefire-reports/` и HTML-отчёт `target/site/surefire-report.html`.

## GitHub Actions

Workflow: `.github/workflows/java-ci.yml`.

При каждом push в любую ветку и при изменениях PR в `master` выполняются:

1. Проверка конфигураций Docker Compose для DEV, TEST и SonarQube.
2. Checkstyle для обоих модулей.
3. Компиляция, автоматические тесты и Maven verify.
4. Генерация отчётов JaCoCo и Surefire.

Отчёты Checkstyle, Surefire и JaCoCo публикуются как artifact `java-quality-reports` (срок хранения — 14 дней). Artifact загружается и при неуспешной сборке, если отчёты успели сформироваться.

## Jenkins CI/CD

DEV и TEST pipelines выполняют `mvn clean verify` до сборки Docker-образов и развёртывания. Поскольку Checkstyle и JaCoCo подключены к Maven lifecycle в родительском POM, они запускаются и в Jenkins без дублирования конфигурации в Jenkinsfile. Ошибка Checkstyle или тестов прерывает pipeline до этапа сборки/развёртывания приложения.

## SonarQube

Compose-конфигурация отдельного SonarQube и PostgreSQL находится в `infrastructure/sonarqube/`. Сервер не развёрнут, так как запуск на DEV-хосте отложен.

До развёртывания сервера, создания CI-токена и настройки сетевой доступности SonarQube analysis и Quality Gate не выполняются. Не считать SonarQube проверку пройденной и не использовать фиктивный успешный статус. После подготовки сервера подключить анализ в Jenkins либо через self-hosted GitHub Actions runner, затем сделать Quality Gate обязательным условием сборки и деплоя.

## Подтверждение результата

Статус качества считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Успех отдельного Maven шага или предыдущего commit не подтверждает качество текущего состояния ветки.
