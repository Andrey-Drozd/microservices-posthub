# TESTING

Единая инструкция по тестированию без ручных IDE и deploy-сценариев.

## Уровни тестов

- `mvn test` — unit и обычные integration-тесты, которые входят в стандартный lifecycle
- `integration-tests` profile — расширенный интеграционный прогон для отдельных модулей
- `live-e2e` profile — сквозные проверки через реально поднятый Docker stack

## Базовый прогон

```bash
mvn test
```

Это основной тестовый сценарий и для локальной работы, и для GitHub Actions.

## Расширенный integration-профиль

```bash
mvn -pl apps/gateway-service,apps/iam-service,apps/post-service,apps/comment-service -am -P integration-tests test
```

## Live E2E через gateway

Сначала необходимо поднять весь стек:

```bash
docker compose up --build -d
```

После запустить live e2e:

```bash
mvn -pl apps/gateway-service -am -P live-e2e test \
  -Dgateway.e2e=true \
  -Dgateway.e2e.jwt.secret='7qg6Ch9e5X9mQ8i4t6v2f1Qd8n3aP0uZb4sY1rK7mJ5pL2cV9xT6hN3wQ8yR5uB2fD7sK4mV1pZ8nQ6tL3wX0aA=='
```

Что дополнительно покрывает live e2e:

- health-check всего стека через gateway и downstream
- perimeter-защиту от прямого обхода gateway
- anti-spoofing для `X-Gateway-Auth` и `X-User-*`
- registration/login/refresh flow
- CRUD/search сценарии постов и комментариев через реальный gateway routing

## Переопределение URL для live e2e

- `-Dgateway.url=...`
- `-Diam.url=...`
- `-Dpost.url=...`
- `-Dcomment.url=...`
- `-Daudit.url=...`
