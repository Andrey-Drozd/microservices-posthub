# Docker for `comment-service`

`comment-service` собирается и запускается только через root compose.

## Основная команда

```bash
docker compose up --build -d
```

## Только этот сервис

```bash
docker compose up --build -d comment-service
```

Для реальной работы сервиса вместе с ним должны быть доступны `iam-service`, `post-service`, PostgreSQL, Kafka и Consul.

Swagger: `http://localhost:8183/swagger-ui.html`
