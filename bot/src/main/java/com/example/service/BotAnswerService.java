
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
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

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

    public void createMain(Long chatId, int messageId) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.MAIN_MESSAGE.getMessage(),
                formatter.createMainKeyboard()
        );
    }

    public void createMenu(Long chatId, int messageId, Map<String, Integer> positions) {
        handleAsync(
                databaseService.getCompletableFeatureMenu(),
                menu -> editMessage(
                        chatId,
                        messageId,
                        ResponseMessage.CHOOSE_PIZZA_MESSAGE.getMessage()
                                .formatted(formatter.printCurrentOrder(positions)),
                        formatter.createMenuKeyboard(menu)
                ),
                "Cannot send menu"
        );
    }

    public void deleteMessage(Long chatId, int messageId) throws TelegramApiException {
        DeleteMessage deleteMessage = DeleteMessage.builder()
                .chatId(chatId)
                .messageId(messageId)
                .build();

        telegramClient.execute(deleteMessage);
    }

    public void createOrder(Long chatId, int messageId, Map<String, Integer> positions) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.ORDER_MESSAGE.getMessage()
                        .formatted(formatter.printCurrentOrder(positions)),
                formatter.createOrderKeyboard()
        );
    }

    public void createRestaurantNotChose(Long chatId, int messageId) {
        createRestaurantsList(chatId, messageId, null);
    }

    public void createRestaurantsList(Long chatId, int messageId, String address) {
        String message = address == null
                ? ResponseMessage.RESTAURANT_NOT_CHOSE_MESSAGE.getMessage()
                : "You chose %s.".formatted(address.split("_")[0]);

        handleAsync(
                databaseService.getCompletableFeatureRestaurants(),
                restaurants -> editMessage(
                        chatId,
                        messageId,
                        message,
                        formatter.createRestaurantsKeyboard(restaurants)
                ),
                "Cannot send addresses"
        );
    }

    public void createClearedOrder(Long chatId, int messageId) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.CLEAR_ORDER_MESSAGE.getMessage(),
                formatter.createOrderKeyboard()
        );
    }

    public void createOrderIsEmpty(Long chatId, int messageId) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.ORDER_EMPTY_MESSAGE.getMessage(),
                formatter.createOrderKeyboard()
        );
    }

    public void createCancelOrder(Long chatId, int messageId, boolean fail) {
        String message = fail
                ? ResponseMessage.ORDER_CANCEL_FAILED_MESSAGE.getMessage()
                : ResponseMessage.ORDER_CANCEL_MESSAGE.getMessage();

        editMessage(
                chatId,
                messageId,
                message,
                formatter.createOrderKeyboard()
        );
    }

    public void createAddedPizzaMenu(
            Long chatId,
            int messageId,
            int quantity,
            SessionTracker session
    ) {
        String message = ResponseMessage.ADDED_PIZZA_MESSAGE.getMessage()
                .formatted(
                        session.getLastProduct().split("_")[0],
                        quantity,
                        formatter.printCurrentOrder(session.getOrder())
                );

        updatePizzaMenu(chatId, messageId, message);
    }

    public void createDeletedPizzaMenu(
            Long chatId,
            int messageId,
            SessionTracker session
    ) {
        String message = ResponseMessage.DELETED_PIZZA_MESSAGE.getMessage()
                .formatted(
                        session.getLastProduct().split("_")[0],
                        formatter.printCurrentOrder(session.getOrder())
                );

        updatePizzaMenu(chatId, messageId, message);
    }

    private void updatePizzaMenu(Long chatId, int messageId, String message) {
        handleAsync(
                databaseService.getCompletableFeatureMenu(),
                menu -> editMessage(
                        chatId,
                        messageId,
                        message,
                        formatter.createMenuKeyboard(menu)
                ),
                "Cannot send menu"
        );
    }

    public void createQuantityMenu(Long chatId, int messageId) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.QUANTITY_MESSAGE.getMessage(),
                formatter.createQuantityKeyboard()
        );
    }

    public void createBadQuantityMenu(Long chatId, int messageId) {
        editMessage(
                chatId,
                messageId,
                ResponseMessage.BAD_QUANTITY_MESSAGE.getMessage(),
                formatter.createQuantityKeyboard()
        );
    }

    public void createPaymentMenu(Long chatId, int messageId, String link, boolean fail) {
        String message = fail
                ? ResponseMessage.PAYMENT_FAILED_MESSAGE.getMessage()
                : ResponseMessage.PAYMENT_SUCCESS_MESSAGE.getMessage().formatted(link);

        editMessage(
                chatId,
                messageId,
                message,
                formatter.createOrderKeyboard()
        );
    }

    public void createOrders(Long chatId, int messageId) {
        handleAsync(
                databaseService.getCompletableFeatureOrders(chatId),
                orders -> editMessage(
                        chatId,
                        messageId,
                        formatter.printOrders(orders),
                        formatter.createMainKeyboard()
                ),
                "Cannot send orders"
        );
    }

    private void editMessage(
            Long chatId,
            int messageId,
            String text,
            InlineKeyboardMarkup keyboard
    ) {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(text)
                .replyMarkup(keyboard)
                .build();

        executeSafely(editMessage);
    }

    private void executeSafely(EditMessageText editMessage) {
        try {
            telegramClient.execute(editMessage);
        } catch (TelegramApiException e) {
            logger.error("Cannot edit Telegram message", e);
        }
    }

    private <T> void handleAsync(
            CompletableFuture<T> future,
            Consumer<T> action,
            String errorMessage
    ) {
        future.thenAccept(action)
                .exceptionally(error -> {
                    logger.error(errorMessage, error);
                    return null;
                });
    }
}
