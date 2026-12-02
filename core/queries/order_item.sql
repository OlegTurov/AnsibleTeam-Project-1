-- name: OrderDetails :many
select
	oi.order_id,
	oi.order_item_id,
	oi.item_price,
	oi.item_qty,
	m.menu_name,
	m.menu_desc
from core.order_item oi
inner join core.menu m on m.menu_id = oi.menu_id
where item_deleted = false
and order_id  = $1
order by order_item_id asc;
