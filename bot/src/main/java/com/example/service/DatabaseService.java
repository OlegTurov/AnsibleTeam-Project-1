package com.example.service;

import com.example.exception.DeletingOrderException;
import com.example.messages.ResponseMessage;
import com.example.request.OrderRequest;
import com.example.response.*;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final WebClient client;
    private final Cache<String, CompletableFuture<MenuResponse>> cacheMenu;
    private final Cache<String, CompletableFuture<RestaurantsResponse>> cacheRestaurant;
    private static final String CACHE_MENU = "MENU";
    private static final String CACHE_ADDRESS = "ADDRESS";
    private final Logger logger = LoggerFactory.getLogger(DatabaseService.class);

    public CompletableFuture<MenuResponse> getCompletableFeatureMenu() {
        return cacheMenu.get(CACHE_MENU, key -> {
            CompletableFuture<MenuResponse> future = client.get()
                    .uri("/menu")
                    .retrieve()
                    .bodyToMono(MenuResponse.class)
                    .toFuture();
            future.whenComplete((menuResponse, throwable) -> {
                if (throwable != null) {
                    cacheMenu.asMap().remove(key, future);
                }
            });
            return future;
        });
    }

    public CompletableFuture<RestaurantsResponse> getRestaurants() {
        return cacheRestaurant.get(CACHE_ADDRESS, key -> {
            CompletableFuture<RestaurantsResponse> future = client.get()
                    .uri("/addresses")
                    .retrieve()
                    .bodyToMono(RestaurantsResponse.class)
                    .toFuture();
            future.whenComplete((menuResponse, throwable) -> {
                if (throwable != null) {
                    cacheRestaurant.asMap().remove(key, future);
                }
            });
            return future;
        });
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
