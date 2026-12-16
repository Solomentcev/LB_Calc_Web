# Actuator, Prometheus и OpenAPI

## Actuator

Оба приложения публикуют служебные endpoints на отдельном management-порту. Основной HTTP-порт приложения и пользовательские маршруты не меняются.

| Приложение | DEV | TEST | Management port |
|---|---|---|---:|
| Web | `192.168.88.210:9081` | `192.168.88.183:9081` | 9081 |
| Notification | `192.168.88.210:9082` | `192.168.88.183:9082` | 9082 |

Публикуются только:
- `/actuator/health` — общее состояние приложения и его зависимостей;
- `/actuator/health/liveness` — liveness probe;
- `/actuator/health/readiness` — readiness probe;
- `/actuator/info` — информация о сборке;
- `/actuator/prometheus` — метрики Micrometer в формате Prometheus.

Подробности и список health-компонентов в HTTP-ответах отключены. Остальные Actuator endpoints не публикуются.

Prometheus Registry подключён в Web и Notification. Для `/actuator/prometheus` и остальных Actuator endpoints используется отдельный management-порт, а не пользовательские порты 8081/8082.

**Сетевая защита обязательна до развёртывания:** порты 9081 и 9082 на DEV должны быть доступны только Prometheus на этом сервере; на TEST — только Prometheus на DEV (`192.168.88.210`). Не открывать эти порты для всей сети или Интернета. Для DEV необходимо разрешить источник Docker-сети, в которой работает Prometheus; её подсеть следует брать из фактической конфигурации Docker, а не задавать предположительно. На TEST разрешить источник `192.168.88.210`.

## Цели Prometheus

Пример целей для центрального Prometheus на DEV:

```yaml
scrape_configs:
  - job_name: lb-calc-web
    metrics_path: /actuator/prometheus
    static_configs:
      - targets: ["192.168.88.210:9081"]
        labels:
          environment: dev
          service: web
      - targets: ["192.168.88.183:9081"]
        labels:
          environment: test
          service: web

  - job_name: notification-service
    metrics_path: /actuator/prometheus
    static_configs:
      - targets: ["192.168.88.210:9082"]
        labels:
          environment: dev
          service: notification
      - targets: ["192.168.88.183:9082"]
        labels:
          environment: test
          service: notification
```

Отдельные Prometheus и Grafana на TEST не устанавливаются.

## Swagger / OpenAPI

Swagger UI и OpenAPI относятся к Web API:
- DEV: `http://192.168.88.210:<WEB_PORT>/swagger-ui.html`;
- TEST: `http://192.168.88.183:<WEB_PORT>/swagger-ui.html`;
- спецификация: `/v3/api-docs`.

Документация доступна без JWT. Защищённые операции описывают JWT Bearer и cookie `jwtAccess`; публичные операции входа, регистрации, обновления и выхода не требуют авторизации.

Notification не содержит REST-контроллеров: он потребляет события Kafka и отправляет уведомления. Поэтому Swagger для него не подключается — отдельного HTTP API для документирования сейчас нет.

## Проверки после развёртывания

Для каждого приложения и окружения проверить:
1. `/actuator/health` возвращает HTTP 200 и только агрегированный статус без деталей компонентов.
2. `/actuator/health/liveness` и `/actuator/health/readiness` доступны.
3. `/actuator/info` возвращает информацию о сборке.
4. `/actuator/prometheus` возвращает текст метрик Prometheus.
5. Другие Actuator endpoints, например `/actuator/env`, не доступны.
6. Management-порты недоступны с рабочих станций и из внешней сети.
7. Swagger UI загружает спецификацию, а авторизованные операции поддерживают Bearer JWT и cookie.

Проверки реальных DEV/TEST контейнеров выполняются после настройки сетевых правил и развёртывания. Добавление конфигурации в репозиторий само по себе не подтверждает доступность endpoints на серверах.
