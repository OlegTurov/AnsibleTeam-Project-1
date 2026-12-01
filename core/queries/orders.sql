-- name: ListOrders :many
select
    order_id,
	order_total,
	order_status,
	order_insdt as order_create_dt,
	order_upddt  as order_upd_dt
from core.orders
where order_deleted = false
order by order_id desc
limit 5;

-- name: LastOrder :one

select
    order_id,
	order_total,
	order_status,
	order_insdt as order_create_dt,
	order_upddt  as order_upd_dt
from core.orders
where order_deleted = false
and account_id = $1
order by order_id desc
limit 1;
