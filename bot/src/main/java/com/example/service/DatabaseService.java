package com.example.service;

import com.example.exception.DeletingOrderException;
import com.example.request.OrderRequest;
import com.example.request.PositionRequest;
import com.example.response.MenuResponse;
import com.example.response.OrderResponse;
import com.example.response.PositionResponse;
import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final WebClient client;

    public MenuResponse getMenu() {
        return new MenuResponse(List.of(
                new PositionResponse(1, "Margarita", 500),
                new PositionResponse(2, "Piperoni", 100),
                new PositionResponse(3, "Four Cheeses", 100),
                new PositionResponse(4, "Diablo", 200)
                ));
    }

    public Mono<Void> cancelOrder(Long chatId) {
        return client.delete()
                .uri("/orders?chat_id={id}", chatId)
                .retrieve()
                .onStatus(
                        status -> status.value() == 400,
                        response -> response.createException()
                                .map(error -> new DeletingOrderException(
                                        "Order not found for chat id " + chatId
                                ))
                )
                .bodyToMono(Void.class);
    }

    public Mono<OrderResponse> sendOrder(OrderRequest orderRequest) {
        return client
                .post()
                .uri("/orders")
                .bodyValue(orderRequest)
                .retrieve()
                .bodyToMono(OrderResponse.class);
    }
}
