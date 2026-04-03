# Consul в PostHub

Consul отвечает за service discovery и health-check всех микросервисов.

## Роль в проекте

- хранит registry сервисов
- даёт gateway и downstream-сервисам резолвить `service-id`
- проверяет `/actuator/health` и держит статус инстансов

## Как запускать

Consul поднимается частью общего стека:

```bash
docker compose up --build -d
```

Если нужен только Consul:

```bash
docker compose up -d consul
```

UI: `http://localhost:8500/ui/`

## Как подключаются сервисы

- gateway маршрутизирует на `lb://iam-service`, `lb://post-service`, `lb://comment-service`, `lb://audit-service`
- `post-service` вызывает IAM по `iam.service-id=iam-service`
- `comment-service` вызывает IAM и Post по `service-id`
- конкретный инстанс выбирает Spring Cloud LoadBalancer на основе данных из Consul

## Что считать нормой

- все сервисы в Consul должны быть в статусе `passing`
- при падении сервиса его routing через discovery становится невалидным
- live e2e стоит запускать только после того, как весь стек поднят и зарегистрирован

## Переопределение

Если нужно сменить адрес Consul, используй env:

```bash
CONSUL_HOST=...
CONSUL_PORT=...
```
