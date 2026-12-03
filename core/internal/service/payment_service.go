package service

import (
	"fmt"
	"strings"

	"fastorder/internal/entity"
)

func formatBill(orderID int64, items []entity.OrderItem) string {
	lines := make([]string, 0, len(items)+5)
	lines = append(lines, fmt.Sprintf("Order #%d is paid!", orderID), "Show this message at the pizzeria", "")

	var total int64
	for i, item := range items {
		sum := item.Price * item.Qty
		total += sum
		lines = append(lines, fmt.Sprintf("%d. %s × %d — %d RUB", i+1, item.Name, item.Qty, sum))
	}

	lines = append(lines, "", fmt.Sprintf("Total: %d RUB", total))

	return strings.Join(lines, "\n")
}
