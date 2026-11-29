package controller

import (
	"net/http"
	"strconv"
	"time"

	"fastorder/dto"

	"github.com/gin-gonic/gin"
)

type OrderController struct{}

func NewOrderController() *OrderController {
	return &OrderController{}
}

func (oc *OrderController) Create(c *gin.Context) {
	var req dto.CreateOrderRequest
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{"error": err.Error()})
		return
	}

	c.JSON(http.StatusCreated, dto.CreateOrderResponse{
		OrderID:    1,
		Status:     dto.OrderStatusAwaitingPayment,
		Total:      1747,
		Vat:        315,
		PaymentURL: "http://payment-stub/pay/1",
	})
}

func (oc *OrderController) List(c *gin.Context) {
	c.JSON(http.StatusOK, dto.OrdersResponse{
		Orders: []dto.Order{
			{
				OrderID:   1,
				Status:    dto.OrderStatusPaid,
				CreatedAt: time.Date(2026, 12, 10, 12, 34, 56, 0, time.UTC),
				Address:   "Kremlevskaya, 18",
				Positions: []dto.OrderItem{
					{Name: "Margherita", Quantity: 2, Price: 549},
					{Name: "Pepperoni", Quantity: 1, Price: 649},
				},
				Total: 1747,
				Vat:   315,
			},
		},
	})
}

func (oc *OrderController) Cancel(c *gin.Context) {
	id, err := strconv.ParseInt(c.Param("id"), 10, 64)
	if err != nil || id <= 0 {
		c.JSON(http.StatusBadRequest, gin.H{"error": "order id must be a positive integer"})
		return
	}

	c.Status(http.StatusNoContent)
}
