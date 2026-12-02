package main

import (
	"log/slog"
	"os"
)

func main() {
	cfg, err := LoadConfig()
	if err != nil {
		slog.Error("failed to load config", "error", err)
		os.Exit(1)
	}

	slog.Info("payment-stub config loaded", "port", cfg.Port, "delay", cfg.Delay, "webhook_url", cfg.WebhookURL)
}
