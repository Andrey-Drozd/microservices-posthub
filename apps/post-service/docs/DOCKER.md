# Docker for `post-service`

`post-service` собирается и запускается только через root compose.

## Основная команда

```bash
docker compose up --build -d
```

## Только этот сервис

```bash
docker compose up --build -d post-service
```

Для реальной работы сервиса вместе с ним должны быть доступны `iam-service`, PostgreSQL, Kafka и Consul.

Swagger: `http://localhost:8182/swagger-ui.html`
