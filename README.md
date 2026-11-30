# FastOrder

## Запуск проекта

Для запуска необходимы Docker и Docker Compose.

Создайте локальный файл с переменными окружения:

```bash
cp .env.example .env
```

Откройте `.env` и замените значение-заглушку на токен Telegram-бота, полученный
у [BotFather](https://t.me/BotFather):

```dotenv
PIZZA_BOT_TOKEN=replace-with-a-real-token
```

Соберите и запустите проект:

```bash
docker compose up -d --build
```

После запуска доступны:

- Core API: <http://localhost:8081>;
- проверка состояния: <http://localhost:8081/health>;
- Swagger UI: <http://localhost:8082>;
- Telegram-бот: [@PPPPPizzaBot](https://t.me/PPPPPizzaBot).

Посмотреть логи:

```bash
docker compose logs -f
```

Остановить проект:

```bash
docker compose down
```

Файл `.env` содержит секретный токен и не должен добавляться в Git.
