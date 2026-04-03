# Postman: коллекции из Swagger/OpenAPI

В PostHub коллекции Postman проще всего генерировать автоматически из **OpenAPI**.

## Импорт коллекции (без ручного создания запросов)

1) Поднять стек: `docker compose up --build -d`
2) Открыть в Postman: **Import** → **Link**.
3) Вставь ссылку на OpenAPI:
   - `gateway-service`: `http://localhost:8100/v3/api-docs/swagger-config`
   - `iam-service`: `http://localhost:8179/v3/api-docs`
   - `post-service`: `http://localhost:8182/v3/api-docs`
   - `comment-service`: `http://localhost:8183/v3/api-docs`
   - `audit-service`: `http://localhost:8185/v3/api-docs`

Postman создаст **Collection** со всеми эндпоинтами сервиса.

Actuator-эндпоинты не всегда попадают в “основную” группу API.
Почему:
- в сервисах используется `GroupedOpenApi` с ограничением `packagesToScan(...)`, чтобы Swagger не засорялся лишним;
- поэтому Actuator вынесен в отдельную OpenAPI-группу.

Импорт Actuator-эндпоинтов:
- `iam-service`: `http://localhost:8179/v3/api-docs/iam-service-actuator`
- `post-service`: `http://localhost:8182/v3/api-docs/post-service-actuator`
- `comment-service`: `http://localhost:8183/v3/api-docs/comment-service-actuator`
- `audit-service`: `http://localhost:8185/v3/api-docs/audit-service-actuator`

## Экспорт коллекции (если нужно сохранить в репозиторий)

1) ПКМ по коллекции → **Export**
2) Формат: **Collection v2.1**
3) Сохранится файл `*.postman_collection.json`
