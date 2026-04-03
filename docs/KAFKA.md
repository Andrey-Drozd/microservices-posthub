# Kafka

В проекте используется Kafka в режиме KRaft, без ZooKeeper.

## Роль в проекте

- `iam-service`, `post-service`, `comment-service` публикуют action logs
- `audit-service` читает `posthub.action-logs.v1`
- весь событийный поток в локальном showcase идёт через один broker `kafka-service`

## Как запускать

Kafka поднимается частью общего стека:

```bash
docker compose up --build -d
```

Если нужен только broker:

```bash
docker compose up -d kafka-service
```

Kafka UI: `http://localhost:8080`

## Адреса подключения

- с хоста: `localhost:9092`
- из контейнеров стека: `kafka-service:9092`

## Проверка

```bash
docker exec kafka-service \
  /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 \
  --list
```

Топик `posthub.action-logs.v1` создаётся автоматически.
