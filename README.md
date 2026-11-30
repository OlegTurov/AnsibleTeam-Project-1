# FastOrder

FastOrder is a Telegram bot and a Go service for placing pizza pickup orders.

## API documentation

The bot-to-core contract is stored in
[`api/openapi.yaml`](api/openapi.yaml). Start Swagger UI with:

```bash
make docs
```

Then open <http://localhost:8082>. See [`api/README.md`](api/README.md) for the
contract decisions and the remaining questions that require team approval.

## Local Docker environment

Create a local `.env` file containing the Telegram bot token:

```dotenv
PIZZA_BOT_TOKEN=replace-with-a-real-token
```

Build and start the services:

```bash
make build
make up
```

The core service is available at <http://localhost:8081>; Swagger UI is
available at <http://localhost:8082>. Stop the environment with `make down`.
