# iam-service

IAM / авторизация.

## Что делает сервис

- Регистрация и логин пользователей (`/auth/registration`, `/auth/login`).
- Обновление access token по refresh token (`/auth/refreshToken`).
- API пользователей (`/users/**`) для чтения/обновления профиля и служебных операций.
- Публикация action-логов в Kafka (`posthub.action-logs.v1`) для `audit-service`.

## Как работает в архитектуре

- Внешний вход идёт через `gateway-service` по префиксу `/iam/**`.
- JWT проверяется на gateway; в `iam-service` приходит trusted user-context (`X-User-*`).
- Тонкая авторизация остаётся внутри сервиса через `@PreAuthorize`.
- Сервис регистрируется в Consul как `iam-service`.

## Взаимодействие с другими сервисами

- **Входящие вызовы:** `gateway-service`.
- **Исходящие вызовы:** Kafka producer (action logs).
- **Без исходящих HTTP-вызовов** к другим микросервисам.

## Запуск

Сервис поднимается через root compose вместе со всем стеком:

```bash
docker compose up --build -d
```

Swagger: `http://localhost:8179/swagger-ui.html`

## Docker

Сервисный Docker flow описан в [DOCKER.md](DOCKER.md).
