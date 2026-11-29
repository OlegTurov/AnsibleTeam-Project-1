package main

import (
	"net/http"

	"fastorder/controller"

	"github.com/gin-gonic/gin"
)

func registerRoutes(
	r *gin.Engine,
	menu *controller.MenuController,
	address *controller.AddressController,
	order *controller.OrderController,
	report *controller.ReportController,
	payment *controller.PaymentController,
) {
	r.GET("/health", func(c *gin.Context) {
		c.JSON(http.StatusOK, gin.H{"status": "ok"})
	})

	v1 := r.Group("/v1")
	v1.GET("/menu", menu.List)
	v1.GET("/addresses", address.List)
	v1.POST("/orders", order.Create)
	v1.GET("/orders", order.List)
	v1.DELETE("/orders/:id", order.Cancel)
	v1.GET("/report", report.Get)
	v1.POST("/payments/webhook", payment.Webhook)
}
