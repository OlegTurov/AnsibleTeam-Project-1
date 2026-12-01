.PHONY: up up-core up-db build down down-core restart clean logs logs-core logs-db docs dev-core-air dev-core

# Docker Compose
up:
	docker compose up -d

up-core:
	docker compose up -d --build core

up-db:
	docker compose up -d --build postgres db-migrate

build:
	docker compose build

down:
	docker compose down

down-core:
	docker compose down core

restart: down up

clean:
	docker compose down -t 0 -v

logs:
	docker compose logs -f

logs-core:
	docker compose logs -f core

logs-db:
	docker compose logs -f postgres

docs:
	PIZZA_BOT_TOKEN=swagger-only docker compose up -d swagger-ui

# Local
dev-core-air:
	cd core && air

dev-core:
	cd core && go run .
