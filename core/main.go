package main

import (
	"context"
	"log"
	"log/slog"
	"os"

	"fastorder/config"
	"fastorder/controller"

	"github.com/gin-gonic/gin"
)

func main() {
	log.SetOutput(os.Stdout)

	cfg, err := config.Load()
	if err != nil {
		slog.Error("load config", "error", err)
		os.Exit(1)
	}

	ctx := context.Background()

	writePool, err := config.ConnectDatabase(ctx, "write", cfg.WriteDSN)
	if err != nil {
		slog.Error("connect to database", "error", err)
		os.Exit(1)
	}
	defer writePool.Close()

	readPool, err := config.ConnectDatabase(ctx, "read", cfg.ReadDSN)
	if err != nil {
		slog.Error("connect to database", "error", err)
		os.Exit(1)
	}
	defer readPool.Close()

	r := gin.Default()
	registerRoutes(
		r,
		controller.NewMenuController(),
		controller.NewAddressController(),
		controller.NewOrderController(),
		controller.NewReportController(),
		controller.NewPaymentController(),
	)

	if err := r.Run(":" + cfg.Port); err != nil {
		slog.Error("server failed", "error", err)
		os.Exit(1)
	}
}
