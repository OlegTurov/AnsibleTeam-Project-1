-- name: CreateOrderItems :exec
insert into core.order_item (
    order_id,
    menu_id,
    item_qty,
    item_price
)
select
    $1,
    unnest($2::bigint[]),
    unnest($3::integer[]),
    unnest($4::bigint[]);
