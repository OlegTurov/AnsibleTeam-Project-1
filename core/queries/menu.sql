-- name: ListMenu :many
SELECT
    menu_id,
    menu_name,
    menu_price,
    menu_desc
FROM core.menu
WHERE menu_deleted = false
ORDER BY menu_id ASC;
