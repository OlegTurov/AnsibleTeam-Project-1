package com.example.response;

import java.util.List;

public record MenuResponse (List<PositionResponse> products) {
    public int getPositionIdByName(String name) {
        for (PositionResponse positionResponse: products) {
            if (name.equals(positionResponse.name())) {
                return positionResponse.id();
            }
        }
        throw new RuntimeException();
    }
}
