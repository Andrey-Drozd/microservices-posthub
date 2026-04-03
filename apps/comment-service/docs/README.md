# comment-service

Сервис комментариев.

## Что делает сервис

- Создание комментариев (`/comments/create`).
- Получение комментария по id (`/comments/{id}`).
- Получение комментариев поста (`/comments/post/{postId}`).
- Публикация action-логов в Kafka (`posthub.action-logs.v1`) для `audit-service`.

## Как работает в архитектуре

- Внешний вход идёт через `gateway-service` по префиксу `/comment/**`.
- JWT проверяется на gateway; `comment-service` получает trusted headers `X-User-*`.
- Авторизация остаётся в сервисе через `@PreAuthorize`.
- Межсервисные проверки выполняются через Consul discovery:
  - `iam.service-id=iam-service` (owner/user),
  - `post.service-id=post-service` (проверка существования поста).

## Взаимодействие с другими сервисами

- **Зависимости по HTTP:** `iam-service`, `post-service`.
- **Кто вызывает comment-service:** `gateway-service` (внешние запросы).
- **Событийное взаимодействие:** Kafka producer в `posthub.action-logs.v1`.

## Зависимости для запуска

- `iam-service` должен быть запущен и зарегистрирован в Consul (`service-id=iam-service`).
- `post-service` должен быть запущен и зарегистрирован в Consul (`service-id=post-service`).

## Запуск

Сервис поднимается через root compose вместе со всем стеком:

```bash
docker compose up --build -d
```

Swagger: `http://localhost:8183/swagger-ui.html`

## Docker

Сервисный Docker flow описан в [DOCKER.md](DOCKER.md).
