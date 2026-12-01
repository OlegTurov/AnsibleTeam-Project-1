package controller

import (
	"net/http"

	"fastorder/internal/dto"

	"github.com/gin-gonic/gin"
)

type ReportController struct{}

func NewReportController() *ReportController {
	return &ReportController{}
}

func (rc *ReportController) Get(c *gin.Context) {
	c.JSON(http.StatusOK, dto.ReportResponse{
		Date: "2026-12-10",
		AddressesStats: []dto.AddressStats{
			{AddressID: 1, Address: "Kremlevskaya, 18", OrdersCount: 34, Revenue: 24500},
			{AddressID: 2, Address: "Baumana, 7", OrdersCount: 21, Revenue: 15300},
		},
		TotalOrders:  55,
		TotalRevenue: 39800,
	})
}
