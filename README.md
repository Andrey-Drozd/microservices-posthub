# service-post-hub

Java microservices на Spring Boot и Spring Cloud.

## Состав

- `gateway-service` — единая точка входа, JWT edge-auth, unified Swagger, `:8100`
- `iam-service` — auth, users, refresh flow, `:8179`
- `post-service` — CRUD и поиск постов, `:8182`
- `comment-service` — комментарии и связи с post/iam, `:8183`
- `audit-service` — consumer action logs из Kafka, `:8185`
- `shared/posthub-contract` — общий Kafka-контракт

## Архитектура

- Внешний трафик идёт только через `gateway-service`.
- Gateway валидирует JWT и прокидывает trusted `X-User-*`.
- Downstream-сервисы дополнительно защищены perimeter-header `X-Gateway-Auth`.
- Discovery и service-to-service routing идут через Consul.
- Action logs публикуются в Kafka и читаются `audit-service`.

## Запуск

Основной сценарий для репозитория один:

```bash
docker compose up --build -d
```

Команда поднимает весь локальный стек:

- `postgres`
- `consul`
- `kafka-service`
- `kafka-ui`
- `iam-service`
- `post-service`
- `comment-service`
- `audit-service`
- `gateway-service`

Остановка:

```bash
docker compose down
```

Остановка с удалением volumes:

```bash
docker compose down -v
```

## Что открывать после старта

- Unified Swagger UI: `http://localhost:8100/swagger-ui.html`
- Gateway health: `http://localhost:8100/actuator/health`
- Consul UI: `http://localhost:8500/ui`
- Kafka UI: `http://localhost:8080`

Если нужен прямой Swagger конкретного сервиса:

- IAM: `http://localhost:8179/swagger-ui.html`
- Post: `http://localhost:8182/swagger-ui.html`
- Comment: `http://localhost:8183/swagger-ui.html`
- Audit: `http://localhost:8185/swagger-ui.html`

## Переменные окружения

Для локального showcase-запуска compose уже содержит рабочие дефолты. При необходимости их можно переопределить:

```bash
POSTGRES_DB=post_hub_local
POSTGRES_USER=posthub
POSTGRES_PASSWORD=posthub_local_password
SECURITY_JWT_SECRET=<base64-secret>
GATEWAY_INTERNAL_HEADER_VALUE=<shared-perimeter-key>
GATEWAY_CORS_ALLOWED_ORIGIN_PATTERNS=http://localhost:*
```

Если необходимо хранить overrides в файле, используй [.env.example](.env.example) как шаблон для локального `.env` и замени плейсхолдеры своими значениями.

## Тесты

- локально: `mvn test`
- полный стек для live e2e: `docker compose up --build -d`
- детали: [docs/TESTING.md](docs/TESTING.md)

## CI

GitHub Actions в репозитории прогоняет Maven tests без deploy-слоя и без registry publish.

## Документация

- [docs/GATEWAY.md](docs/GATEWAY.md)
- [docs/CONSUL.md](docs/CONSUL.md)
- [docs/KAFKA.md](docs/KAFKA.md)
- [docs/POSTMAN.md](docs/POSTMAN.md)
- [docs/TESTING.md](docs/TESTING.md)
