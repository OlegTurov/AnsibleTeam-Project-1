package main

import "log/slog"

func (a *App) sendWebhook(orderID int64) {
	slog.Info("webhook not implemented yet", "order_id", orderID)
}
