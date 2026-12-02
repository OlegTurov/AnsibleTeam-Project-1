-- name: CreateOrder :one
insert into core.orders (
    account_id,
    address_id,
    order_status,
    order_total
) values (
    $1,
    $2,
    'link_ready',
    $3
)
returning order_id;
