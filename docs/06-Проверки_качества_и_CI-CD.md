# Проверки качества и CI/CD

## Проверки Maven

Проверки качества подключены в корневом `pom.xml` и наследуются обоими Maven-модулями:

- `lb-calc-web`;
- `notification-service`.

### Checkstyle

Используется проектная конфигурация `config/checkstyle.xml`, основанная на Google Java Style. Она адаптирована к именам пакетов и сокращениям предметной области (ALS, LB, LC, DTO, REST, JWT и др.); максимальная длина строки — 100 символов. Конфигурация также задаёт правила отступов, импортов, порядка объявлений и Javadoc.

Версии: Maven Checkstyle Plugin 3.6.0, Checkstyle 10.21.2. Проверяются соглашения Google Java Style, включая форматирование, длину строк, импорты, модификаторы, объявления и документацию.

Проверка выполняется на фазе `validate` и включает основные и тестовые исходники. Параметры `failsOnError=true` и `failOnViolation=true`: ошибки конфигурации и найденные нарушения Checkstyle блокируют Maven-сборку.

```bash
mvn --batch-mode --no-transfer-progress validate
```

XML-отчёт: `target/checkstyle-result.xml` каждого модуля.

### PMD

Подключён Maven PMD Plugin 3.28.0. В основе используется стандартный набор `rulesets/java/quickstart.xml`, подключённый через `config/pmd-ruleset.xml`. В конфигурации явно исключены два правила: `GuardLogStatement` (параметризованное логирование SLF4J) и `UnnecessaryConstructor` (пустые конструкторы DTO и JPA-сущностей, необходимые для Jackson/JPA). Дополнительно точечно подавляются `PMD.UseUtilityClass` для точки входа Spring Boot, `PMD.DataClass` для Kafka DTO и `PMD.UncommentedEmptyConstructor` для пустого конструктора `UserEvent`, необходимого для десериализации. Остальные правила quickstart остаются включёнными.

PMD анализирует исходный Java-код и ищет распространённые проблемные конструкции: потенциальные ошибки, избыточность, неудачные практики и проблемы сопровождения.

На фазе `verify` формируются отчёт и проверка нарушений. Найденные нарушения блокируют Maven-сборку.

```bash
mvn --batch-mode --no-transfer-progress pmd:pmd pmd:check
```

Отчёт: `target/pmd.xml` и HTML-отчёт в `target/site/pmd.html`.

### SpotBugs (замена FindBugs)

FindBugs больше не развивается как актуальный анализатор; вместо него используется SpotBugs — его поддерживаемый преемник.

Подключён SpotBugs Maven Plugin 4.10.5.0 со стандартными детекторами. Файл `config/spotbugs-exclude.xml` содержит исключения только для конкретных классов и шаблонов: `CT_CONSTRUCTOR_THROW` для конструкторов доменных моделей и сервисов, проверяющих инварианты или обязательные зависимости; `EI_EXPOSE_REP` и `EI_EXPOSE_REP2` для изменяемых DTO и связей JPA-сущностей; `EI_EXPOSE_REP2` для конструкторов конкретных Spring-компонентов, сохраняющих внедрённые зависимости. Предупреждения о возможном разыменовании null не исключаются; остальные детекторы остаются включёнными. Анализ выполняется по скомпилированному байткоду.

На фазе `verify` запускаются анализ и проверка найденных дефектов.

```bash
mvn --batch-mode --no-transfer-progress spotbugs:spotbugs spotbugs:check
```

Отчёт: `target/spotbugsXml.xml` и HTML-отчёт в `target/site/spotbugs.html`.
### JaCoCo

Подключён JaCoCo 0.8.13. Агент подключается к тестам, отчёт формируется на фазе `verify`. Порог покрытия и блокирующий Quality Gate в Maven не заданы: процент покрытия публикуется как диагностический показатель и не влияет на результат сборки.

### Отчёты тестирования

Maven Surefire формирует XML-результаты в `target/surefire-reports/` и HTML-отчёт `target/site/surefire-report.html`.

## GitHub Actions

Workflow: `.github/workflows/java-ci.yml`.

При каждом push в любую ветку и при изменениях PR в `master` выполняются:

1. Проверка конфигураций Docker Compose для DEV, TEST и SonarQube.
2. Checkstyle по проектной конфигурации на основе Google Java Style; нарушения блокируют сборку.
3. PMD по quickstart ruleset с двумя исключёнными правилами и точечными подавлениями.
4. SpotBugs со стандартными детекторами и точечным exclude-файлом.
5. Компиляция, автоматические тесты и Maven verify.
6. Генерация отчётов JaCoCo, PMD, SpotBugs и Surefire.

Отчёты Checkstyle, PMD, SpotBugs, Surefire и JaCoCo публикуются как artifact `java-quality-reports` (срок хранения — 14 дней). Artifact загружается и при неуспешной сборке, если отчёты успели сформироваться.

## Jenkins CI/CD

DEV и TEST pipelines выполняют `mvn clean verify` до сборки Docker-образов и развёртывания. Поскольку Checkstyle, PMD, SpotBugs и JaCoCo подключены к Maven lifecycle в родительском POM, они запускаются и в Jenkins без дублирования конфигурации в Jenkinsfile. Нарушения Checkstyle, PMD, SpotBugs и ошибки тестов блокируют pipeline.

## SonarQube

Compose-конфигурация отдельного SonarQube и PostgreSQL находится в `infrastructure/sonarqube/`. Сервер не развёрнут, так как запуск на DEV-хосте отложен.

До развёртывания сервера, создания CI-токена и настройки сетевой доступности SonarQube analysis и Quality Gate не выполняются. Не считать SonarQube проверку пройденной и не использовать фиктивный успешный статус. После подготовки сервера подключить анализ в Jenkins либо через self-hosted GitHub Actions runner, затем сделать Quality Gate обязательным условием сборки и деплоя.

## Подтверждение результата

Статус качества считается подтверждённым только по завершённому GitHub Actions run для конкретного commit SHA. Успех отдельного Maven шага или предыдущего commit не подтверждает качество текущего состояния ветки.
