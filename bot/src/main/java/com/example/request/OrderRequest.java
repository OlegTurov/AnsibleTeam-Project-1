package com.example.request;

import java.util.List;

public record OrderRequest(int restaurantId, List<PositionRequest> products) {

}
