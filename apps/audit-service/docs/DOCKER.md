# Docker for `audit-service`

`audit-service` собирается и запускается только через root compose.

## Основная команда

```bash
docker compose up --build -d
```

## Только этот сервис

```bash
docker compose up --build -d audit-service
```

Это всё равно использует общий stack context: PostgreSQL, Kafka и Consul должны быть доступны в compose-сети.

Swagger: `http://localhost:8185/swagger-ui.html`
