package main

import (
	"log/slog"
	"os"

	"fastorder/controller"

	"github.com/gin-gonic/gin"
)

func main() {
	port := os.Getenv("CORE_HTTP_PORT")
	if port == "" {
		port = "8080"
	}

	r := gin.Default()
	registerRoutes(
		r,
		controller.NewMenuController(),
		controller.NewAddressController(),
		controller.NewOrderController(),
		controller.NewReportController(),
		controller.NewPaymentController(),
	)

	if err := r.Run(":" + port); err != nil {
		slog.Error("server failed", "error", err)
		os.Exit(1)
	}
}
