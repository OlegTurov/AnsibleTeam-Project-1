# Контракт API FastOrder

[`openapi.yaml`](openapi.yaml) — текущий контракт между Java-ботом и Go-сервисом.

По решению команды в контракт пока включены только операции, которые уже
использует бот:

- получение меню;
- получение адресов;
- создание заказа;
- получение истории заказов;
- удаление заказа.

Отчёт, обработчик оплаты, callback с чеком и остальные будущие операции будут
добавляться по мере реализации. Удаление текущего неоплаченного заказа
выполняется по `telegram_id` без передачи `order_id`.

## Swagger UI

From the repository root, run:

```bash
make docs
```

Open <http://localhost:8082>. Stop it with `make down`.

## Проверка

The same command used in CI can be run locally:

```bash
npx --yes @redocly/cli@2.84.0 lint api/openapi.yaml
```
