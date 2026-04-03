# post-service

Сервис постов.

## Что делает сервис

- CRUD постов (`/posts/create`, `/posts/{id}`, `/posts/all`, `/posts/search`, `/posts/my`).
- Проверка существования поста для других сервисов (`/posts/{id}/exists`).
- Публикация action-логов в Kafka (`posthub.action-logs.v1`) для `audit-service`.

## Как работает в архитектуре

- Внешний вход идёт через `gateway-service` по префиксу `/post/**`.
- JWT проверяется на gateway; `post-service` получает trusted headers `X-User-*`.
- Авторизация по ролям/правам остаётся внутри сервиса (`@PreAuthorize`).
- Для запросов к IAM использует Consul discovery (`iam.service-id=iam-service`) через `RestClient + @LoadBalanced`.

## Взаимодействие с другими сервисами

- **Зависимости по HTTP:** `iam-service` (получение owner/username).
- **Кто вызывает post-service:** `gateway-service` (внешние запросы), `comment-service` (`/posts/{id}/exists`).
- **Событийное взаимодействие:** Kafka producer в `posthub.action-logs.v1`.

## Зависимости для запуска

- `iam-service` должен быть запущен и зарегистрирован в Consul (`service-id=iam-service`).

## Запуск

Сервис поднимается через root compose вместе со всем стеком:

```bash
docker compose up --build -d
```

Swagger: `http://localhost:8182/swagger-ui.html`

## Docker

Сервисный Docker flow описан в [DOCKER.md](DOCKER.md).
