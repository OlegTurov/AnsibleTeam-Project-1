package dto

type ReportResponse struct {
	Date           string         `json:"date"`
	AddressesStats []AddressStats `json:"addresses_stats"`
	TotalOrders    int64          `json:"total_orders"`
	TotalRevenue   int64          `json:"total_revenue"`
}

type AddressStats struct {
	AddressID   int64  `json:"address_id"`
	Address     string `json:"address"`
	OrdersCount int64  `json:"orders_count"`
	Revenue     int64  `json:"revenue"`
}
