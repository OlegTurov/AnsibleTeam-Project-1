package com.example.service;

import com.example.exception.DeletingOrderException;
import com.example.request.OrderRequest;
import com.example.response.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final WebClient client;
    private final Logger logger = LoggerFactory.getLogger(DatabaseService.class);

    public MenuResponse getMenu() {
        return new MenuResponse(List.of(
                new PositionResponse(1, "Margarita", 500),
                new PositionResponse(2, "Piperoni", 100),
                new PositionResponse(3, "Four Cheeses", 100),
                new PositionResponse(4, "Diablo", 200)
                ));
    }

    public RestaurantsResponse getRestaurants() {
        return new RestaurantsResponse(List.of(
                new RestaurantResponse(1, "Kazan"),
                new RestaurantResponse(2, "Moscow"),
                new RestaurantResponse(3, "SPB")
        ));
    }

    public Mono<Void> cancelOrder(Long chatId) {
        return client.delete()
                .uri("/orders?telegram_id={id}", chatId)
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

    public Mono<PaymentResponse> sendOrder(OrderRequest orderRequest, Long chatId) {
        logger.info("chat_id={} order={}", chatId, orderRequest);
        return client
                .post()
                .uri("/orders?telegram_id={id}", chatId)
                .bodyValue(orderRequest)
                .retrieve()
                .bodyToMono(PaymentResponse.class);
    }
}
