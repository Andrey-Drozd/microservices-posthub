# Docker for `gateway-service`

`gateway-service` собирается и запускается только через root compose.

## Основная команда

```bash
docker compose up --build -d
```

## Только этот сервис

```bash
docker compose up --build -d gateway-service
```

Для нормального routing через discovery должны быть доступны downstream-сервисы и Consul.

## Проверка

- Health: `http://localhost:8100/actuator/health`
- Swagger UI: `http://localhost:8100/swagger-ui.html`
- OpenAPI config: `http://localhost:8100/v3/api-docs/swagger-config`
