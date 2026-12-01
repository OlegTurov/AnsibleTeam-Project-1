package controller

import (
	"net/http"

	"fastorder/internal/dto"

	"github.com/gin-gonic/gin"
)

type MenuController struct{}

func NewMenuController() *MenuController {
	return &MenuController{}
}

func (mc *MenuController) List(c *gin.Context) {
	c.JSON(http.StatusOK, dto.MenuResponse{
		Positions: []dto.MenuPosition{
			{ID: 1, Name: "Margherita", Price: 549},
			{ID: 2, Name: "Pepperoni", Price: 649},
		},
	})
}
