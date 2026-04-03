# gateway-service

Единая точка входа (Spring Cloud Gateway, WebFlux).

## Что делает сервис

- Принимает все внешние HTTP-запросы и маршрутизирует их в микросервисы.
- Проверяет JWT для protected-маршрутов.
- Для authenticated-запросов выставляет trusted user-context headers (`X-User-*`) вниз.
- Поддерживает CORS и `X-Correlation-Id`.
- Отдаёт единый Swagger UI (`/swagger-ui.html`) с OpenAPI всех сервисов.

## Как работает в архитектуре

- Внешний неймспейс:
  - `/iam/**` → `lb://iam-service`
  - `/post/**` → `lb://post-service`
  - `/comment/**` → `lb://comment-service`
  - `/audit/**` → `lb://audit-service`
- Для downstream используется `StripPrefix=1`.
- Service discovery идёт через Consul; gateway регистрируется как `gateway-service`.

## Взаимодействие с другими сервисами

- **Исходящие вызовы:** `iam-service`, `post-service`, `comment-service`, `audit-service` через Consul.
- **Входящие вызовы:** Postman/curl, Swagger UI на gateway и любые внешние клиенты.
- **Зависимости:** Consul (discovery), downstream-сервисы, общий JWT-secret.

## Запуск

Gateway поднимается через root compose вместе со всем стеком:

```bash
docker compose up --build -d
```

Swagger: `http://localhost:8100/swagger-ui.html`

## Docker

Сервисный Docker flow описан в [DOCKER.md](DOCKER.md).

## Дополнительная документация

- Общий контракт gateway: [../../../docs/GATEWAY.md](../../../docs/GATEWAY.md)
- Тестирование: [../../../docs/TESTING.md](../../../docs/TESTING.md)
