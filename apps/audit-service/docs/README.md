# audit-service

Сервис аудита / action logs.

## Что делает сервис

- Читает события из Kafka-топика `posthub.action-logs.v1`.
- Сохраняет action-логи в PostgreSQL.
- Даёт API для чтения/обновления статуса логов (`/actionLogs/**`).
- Основные методы предназначены для роли `SUPER_ADMIN`.

## Как работает в архитектуре

- Внешний вход идёт через `gateway-service` по префиксу `/audit/**`.
- JWT проверяется на gateway; `audit-service` получает trusted headers `X-User-*`.
- Авторизация по ролям выполняется в самом сервисе (`@PreAuthorize`).
- Сервис регистрируется в Consul как `audit-service`.

## Взаимодействие с другими сервисами

- **Входящие вызовы:** `gateway-service`.
- **Исходящие HTTP-вызовы:** отсутствуют.
- **Событийное взаимодействие:** Kafka consumer `posthub.action-logs.v1`.

## Запуск

Сервис поднимается через root compose вместе со всем стеком:

```bash
docker compose up --build -d
```

Swagger: `http://localhost:8185/swagger-ui.html`

## Docker

Сервисный Docker flow описан в [DOCKER.md](DOCKER.md).
