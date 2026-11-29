package com.example.service;

import com.example.config.WebClientConfig;
import com.example.exception.DeletingOrderException;
import com.example.response.MenuResponse;
import com.example.response.PositionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final WebClient client;

    public MenuResponse getMenu() {
        return new MenuResponse(List.of(
                new PositionResponse("Margarita", 500),
                new PositionResponse("Piperoni", 100),
                new PositionResponse("Four Cheeses", 100),
                new PositionResponse("Diablo", 200)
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
}
