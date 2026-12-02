package main

import (
	"context"
	"log"
	"log/slog"
	"os"

	"fastorder/internal/config"
	"fastorder/internal/controller"
	"fastorder/internal/repository"
	"fastorder/internal/router"
	"fastorder/internal/service"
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

	pools := repository.Pools{Write: writePool, Read: readPool}

	addressRepo := repository.NewAddressRepository(pools)
	menuRepo := repository.NewMenuRepository(pools)

	addressService := service.NewAddressService(addressRepo)
	menuService := service.NewMenuService(menuRepo)

	r := router.New(
		controller.NewMenuController(menuService),
		controller.NewAddressController(addressService),
		controller.NewOrderController(),
		controller.NewReportController(),
		controller.NewPaymentController(),
	)

	if err := r.Run(":" + cfg.Port); err != nil {
		slog.Error("server failed", "error", err)
		os.Exit(1)
	}
}
