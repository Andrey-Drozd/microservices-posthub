# Gateway (Spring Cloud Gateway) в PostHub

Этот документ фиксирует **контракт входа** в систему через `gateway-service`:

- внешний неймспейс URL (какие префиксы использует клиент);
- маппинг `external path → service-id → internal path`;
- какие эндпоинты считаются **public** (без JWT) и какие **protected** (с JWT);
- базовые технические договорённости (например, `X-Correlation-Id`).

## Роль gateway-service

`gateway-service` — единая точка входа (entry point) для внешних HTTP-запросов:

- routing запросов к микросервисам;
- единые edge-функции (CORS, rate limiting, request size limits, retries/timeouts, наблюдаемость).

Сейчас gateway выполняет:

- routing;
- JWT-аутентификацию (public endpoints доступны без токена, остальное — protected);
- CORS (preflight обрабатывается на gateway и не уходит в микросервисы).

## Current vs Target (security)

**Current (реализовано сейчас):**
- модель edge-centric: JWT валидируется на gateway;
- в downstream передаётся trusted user-context (`X-User-*`);
- включён perimeter-контракт: downstream business-endpoint'ы требуют внутренний gateway-header (`X-Gateway-Auth`);
- сервисы выполняют fine-grained авторизацию через `@PreAuthorize`.

**Target (для более строгого production, опционально):**
- усилить сетевую границу “только через gateway” на уровне инфраструктуры (ingress/firewall/network policies);
- усилить service-to-service trust через mTLS/service-account подход;
- при необходимости перейти на локальную JWT-валидацию в каждом сервисе (Resource Server + JWKS).

## Service discovery (Consul)

Gateway маршрутизирует запросы на сервисы по их `service-id` через Spring Cloud LoadBalancer:

- `lb://iam-service`
- `lb://post-service`
- `lb://comment-service`
- `lb://audit-service`

Важно: `service-id` берётся из `spring.application.name` каждого сервиса.

## Внешний неймспейс URL (контракт для клиентов)

Схема внешних префиксов для внешних клиентов:

- `/iam/**`     → `iam-service`
- `/post/**`    → `post-service`
- `/comment/**` → `comment-service`
- `/audit/**`   → `audit-service`

Внутри gateway используется `StripPrefix=1`:

- `/iam/auth/login` → в `iam-service` уходит как `/auth/login`
- `/post/posts/1`   → в `post-service` уходит как `/posts/1`

Важно для локальной работы с API:
- внешние запросы должны идти на `gateway-service` (`localhost:8100`);
- внешние префиксы `/iam|/post|/comment|/audit` должны сохраняться без rewrite;
- прямые вызовы в downstream-сервисы ломают perimeter-модель и будут давать `403`.
- при `security.gateway.edge-only.enabled=true` прямой доступ к downstream Swagger
  (например, `http://localhost:8179/swagger-ui.html`) также будет `403`;
  использовать единый Swagger на gateway: `http://localhost:8100/swagger-ui.html`.

## Public / Protected matrix (baseline)

### Public (без JWT)

IAM (аутентификация/refresh):

- `POST /iam/auth/login`
- `POST /iam/auth/refreshToken`
- `POST /iam/auth/registration`

Важно:
- эти пути считаются public только в строгом виде, без trailing slash;
- `POST /iam/auth/login/` (со слешем в конце) не входит в public-контракт и обрабатывается как protected endpoint.

Инфраструктура (Consul health-check):

- `GET /iam/actuator/health/**`, `GET /iam/actuator/info`
- `GET /post/actuator/health/**`, `GET /post/actuator/info`
- `GET /comment/actuator/health/**`, `GET /comment/actuator/info`
- `GET /audit/actuator/health/**`, `GET /audit/actuator/info`

Примечание:
- в текущем `SecurityConfig` gateway эти public actuator-path разрешены по path-паттернам без привязки к HTTP-методу;
- в документации выше указан типовой пользовательский сценарий (`GET`).
- в production эти endpoint'ы должны быть доступны только из внутренней сети (Consul/infra), иначе модель "только через gateway" не будет строгой.

Swagger/OpenAPI (для dev):

- `/*/v3/**`
- `/*/swagger-ui/**`
- `/*/swagger-ui.html`
- `/*/webjars/**`
- `/swagger-ui/**`
- `/swagger-ui.html`
- `/v3/**`

Единая точка Swagger UI на gateway:

- `GET /swagger-ui.html` (или `/swagger-ui/index.html`)
- `GET /v3/api-docs/swagger-config` — конфиг UI с источниками OpenAPI

Собираемые OpenAPI-источники (через gateway):

- `/iam/v3/api-docs`
- `/post/v3/api-docs`
- `/comment/v3/api-docs`
- `/audit/v3/api-docs`

### Protected (требует JWT)

Всё остальное:

- любые `POST/PUT/DELETE/GET` на `/post/**`, `/comment/**`, `/audit/**` (кроме public из списка выше)
- любые `GET/POST/...` на `/iam/**` (кроме `/iam/auth/*` и инфраструктурных/Swagger путей)

Примечание: авторизация (fine-grained) остаётся в сервисах через `@PreAuthorize`.
JWT-парсинг из downstream-сервисов удалён: сервисы используют trusted user-context headers (current model).

## Correlation ID (наблюдаемость)

Gateway добавляет заголовок `X-Correlation-Id`:

- если клиент прислал — прокидываем дальше;
- если не прислал — генерируем UUID;
- возвращаем тот же `X-Correlation-Id` в ответе.

Зачем: downstream сервисы уже кладут `X-Correlation-Id` в MDC и логируют его как `cid=...`.

Техническая реализация в gateway:
- используем WebFlux `WebFilter`, чтобы `X-Correlation-Id` был не только на проксируемых запросах,
  но и на эндпоинтах самого gateway (например, `/actuator/health`).

## User context headers

После успешной JWT-аутентификации gateway пробрасывает user-context в downstream:

- `X-User-Id`
- `X-User-Email`
- `X-User-Username`
- `X-User-Roles` (строка ролей через запятую)

Важно:
- gateway всегда удаляет входящие `X-User-*` (anti-spoofing);
- значения выставляются только если запрос аутентифицирован.

Downstream-сервисы больше не валидируют JWT локально и работают по этому контракту.
Для production это дополняется сетевой границей: внешний трафик должен идти через gateway.

## Internal gateway header

Чтобы downstream-сервисы не принимали прямые вызовы в обход gateway:

- gateway на каждый проксируемый запрос ставит служебный header `X-Gateway-Auth`;
- перед установкой gateway удаляет входящий `X-Gateway-Auth` (anti-spoofing);
- downstream-сервисы проверяют значение этого header до бизнес-аутентификации;
- при отсутствии/невалидности возвращают `403 Forbidden`.
- поведение perimeter управляется флагом `security.gateway.edge-only.enabled` (обычно `true` в runtime, `false` в некоторых тестах).
- значение `X-Gateway-Auth` (`GATEWAY_INTERNAL_HEADER_VALUE`) для production хранится в secret/env и должно ротироваться; не использовать локальный дефолт.

Исключения в downstream:
- `/actuator/health/**` и `/actuator/info` (для Consul health-check);
- `/error` (для корректного internal error-dispatch).

## Как проверять сейчас

Используем только JUnit-автотесты:

```bash
cd apps/gateway-service
mvn test
```

Полный live e2e (при поднятых сервисах):

```bash
mvn -pl apps/gateway-service -am -P live-e2e test
```

Детали покрытия и режимов запуска: `docs/TESTING.md`.
