.PHONY: up down restart build clean logs logs-core docs

up:
	docker compose up -d

build:
	docker compose build

down:
	docker compose down

restart: down up

clean:
	docker compose down -t 0 -v

logs:
	docker compose logs -f

logs-core:
	docker compose logs -f core

docs:
	PIZZA_BOT_TOKEN=swagger-only docker compose up -d swagger-ui
