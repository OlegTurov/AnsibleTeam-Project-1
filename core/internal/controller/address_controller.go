package controller

import (
	"net/http"

	"fastorder/internal/dto"

	"github.com/gin-gonic/gin"
)

type AddressController struct{}

func NewAddressController() *AddressController {
	return &AddressController{}
}

func (ac *AddressController) List(c *gin.Context) {
	c.JSON(http.StatusOK, dto.AddressesResponse{
		Addresses: []dto.Address{
			{ID: 1, Address: "Kremlevskaya, 18"},
			{ID: 2, Address: "Baumana, 7"},
		},
	})
}
