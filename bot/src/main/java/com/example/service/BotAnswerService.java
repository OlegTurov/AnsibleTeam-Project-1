package com.example.service;

import com.example.formatter.KeyboardFormatter;
import com.example.messages.ResponseMessage;
import com.example.response.RestaurantsResponse;
import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class BotAnswerService {

    private final KeyboardFormatter formatter;
    private final TelegramClient telegramClient;
    private final DatabaseService databaseService;
    private final Logger logger = LoggerFactory.getLogger(BotAnswerService.class);

    public Message createAndGetNewMain(Long chatId) throws TelegramApiException {
        SendMessage sendMessage = SendMessage.builder()
                .chatId(chatId)
                .text(ResponseMessage.NEW_MAIN_MESSAGE.getMessage())
                .replyMarkup(formatter.createMainKeyboard())
                .build();
        return telegramClient.execute(sendMessage);
    }

    public void createMain(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.MAIN_MESSAGE.getMessage())
                .replyMarkup(formatter.createMainKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createMenu(Long chatId, int messageId, Map<String, Integer> positions) throws TelegramApiException {
        databaseService.getCompletableFeatureMenu().thenAccept(menu -> {
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.CHOOSE_PIZZA_MESSAGE.getMessage().formatted(formatter.printCurrentOrder(positions)))
                            .replyMarkup(formatter.createMenuKeyboard(menu))
                            .build();
                    try {
                        telegramClient.execute(editMessage);
                    } catch (TelegramApiException e) {
                        logger.error("Cannot send menu");
                    }
                })
                .exceptionally(ex -> {
                    logger.error("Cannot send menu");
                    return null;
                });
    }

    public void deleteMessage(Long chatId, int messageId) throws TelegramApiException {
        DeleteMessage deleteMessage = DeleteMessage.builder()
                .messageId(messageId)
                .chatId(chatId)
                .build();

        telegramClient.execute(deleteMessage);
    }

    public void createOrder(Long chatId, int messageId, Map<String, Integer> positions) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.ORDER_MESSAGE.getMessage().formatted(formatter.printCurrentOrder(positions)))
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }


    public void createRestaurantNotChose(Long chatId, int messageId) {
        CompletableFuture<RestaurantsResponse> restaurantsResponse = databaseService.getCompletableFeatureRestaurants();
        restaurantsResponse.thenAccept(addresses -> {
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.RESTAURANT_NOT_CHOSE_MESSAGE.getMessage())
                            .replyMarkup(formatter.createRestaurantsKeyboard(addresses))
                            .build();
                    try {
                        telegramClient.execute(editMessage);
                    } catch (TelegramApiException e) {
                        logger.error("Cannot send addresses");
                    }
                })
                .exceptionally(ex -> {
                    logger.error("Cannot send addresses");
                    return null;
                });
    }

    public void createRestaurantsList(Long chatId, int messageId, String address) throws TelegramApiException {
        CompletableFuture<RestaurantsResponse> restaurantsResponse = databaseService.getCompletableFeatureRestaurants();
        String message;
        if (address == null) {
            message = ResponseMessage.RESTAURANT_NOT_CHOSE_MESSAGE.getMessage();
        } else {
            message = "You chose %s.".formatted(address.split("_")[0]);
        }
        restaurantsResponse.thenAccept(addresses -> {
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(message)
                            .replyMarkup(formatter.createRestaurantsKeyboard(addresses))
                            .build();
                try {
                    telegramClient.execute(editMessage);
                } catch (TelegramApiException e) {
                    logger.error("Cannot send addresses");
                }
            })
            .exceptionally(ex -> {
                logger.error("Cannot send addresses");
                return null;
            });
    }

    public void createClearedOrder(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.CLEAR_ORDER_MESSAGE.getMessage())
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createOrderIsEmpty(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.ORDER_EMPTY_MESSAGE.getMessage())
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createCancelOrder(Long chatId, int messageId, boolean fail) {
        String message;
        if (fail) {
            message = ResponseMessage.ORDER_CANCEL_FAILED_MESSAGE.getMessage();
        } else {
            message = ResponseMessage.ORDER_CANCEL_MESSAGE.getMessage();
        }
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(message)
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        try {
            telegramClient.execute(editMessage);
        } catch (TelegramApiException e) {
            logger.error("Cannot update message after fail");
        }
    }

    public void createAddedPizzaMenu(Long chatId, int messageId, int quantity, SessionTracker session) {

        databaseService.getCompletableFeatureMenu().thenAccept(menu -> {
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.ADDED_PIZZA_MESSAGE.getMessage()
                                    .formatted(session.getLastProduct().split("_")[0], quantity,
                                            formatter.printCurrentOrder(session.getOrder())))
                            .replyMarkup(formatter.createMenuKeyboard(menu))
                            .build();
                    try {
                        telegramClient.execute(editMessage);
                    } catch (TelegramApiException e) {
                        logger.error("Cannot send menu");
                    }
                })
                .exceptionally(ex -> {
                    logger.error("Cannot send menu");
                    return null;
                });

    }

    public void createDeletedPizzaMenu(Long chatId, int messageId, SessionTracker session) throws TelegramApiException {

        databaseService.getCompletableFeatureMenu().thenAccept(menu -> {
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.DELETED_PIZZA_MESSAGE.getMessage()
                                    .formatted(session.getLastProduct().split("_")[0],
                                            formatter.printCurrentOrder(session.getOrder())
                                    )
                            )
                            .replyMarkup(formatter.createMenuKeyboard(menu))
                            .build();
                    try {
                        telegramClient.execute(editMessage);
                    } catch (TelegramApiException e) {
                        logger.error("Cannot send menu");
                    }
                })
                .exceptionally(ex -> {
                    logger.error("Cannot send menu");
                    return null;
                });
    }

    public void createQuantityMenu(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.QUANTITY_MESSAGE.getMessage())
                .replyMarkup(formatter.createQuantityKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createBadQuantityMenu(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.BAD_QUANTITY_MESSAGE.getMessage())
                .replyMarkup(formatter.createQuantityKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createPaymentMenu(Long chatId, int messageId, String link, boolean fail) {
        String message;
        if (fail) {
            message = ResponseMessage.PAYMENT_FAILED_MESSAGE.getMessage();
        } else {
            message = ResponseMessage.PAYMENT_SUCCESS_MESSAGE.getMessage().formatted(link);
        }
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(message)
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        try {
            telegramClient.execute(editMessage);
        } catch (TelegramApiException e) {
            logger.error("Cannot update message after fail");
        }
    }

    public void createOrders(Long chatId, int messageId) {
        databaseService.getCompletableFeatureOrders(chatId).thenAccept(orders -> {
            EditMessageText editMessage = EditMessageText.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .text(formatter.printOrders(orders))
                    .replyMarkup(formatter.createMainKeyboard())
                    .build();
            try {
                telegramClient.execute(editMessage);
            } catch (TelegramApiException e) {
                logger.error("Cannot send orders");
            }
        }).exceptionally(ex -> {
            logger.error("Cannot send orders");
            return null;
        });
    }
}
