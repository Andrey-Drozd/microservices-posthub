# Docker for `iam-service`

`iam-service` собирается и запускается только через root compose.

## Основная команда

```bash
docker compose up --build -d
```

## Только этот сервис

```bash
docker compose up --build -d iam-service
```

Для нормальной работы должны быть доступны PostgreSQL, Kafka и Consul.

Swagger: `http://localhost:8179/swagger-ui.html`
