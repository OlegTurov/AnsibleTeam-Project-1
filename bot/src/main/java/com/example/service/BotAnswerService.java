
package com.example.service;

import com.example.formatter.KeyboardFormatter;
import com.example.messages.ResponseMessage;
import com.example.statehandler.ChatState;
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

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class BotAnswerService {

    private final KeyboardFormatter formatter;
    private final TelegramClient telegramClient;
    private final DatabaseService databaseService;
    private final RedisSessionService redisSessionService;

    private final Logger logger = LoggerFactory.getLogger(BotAnswerService.class);

    public Message createAndGetNewMain(Long chatId) throws TelegramApiException {
        SendMessage sendMessage = SendMessage.builder()
                .chatId(chatId)
                .text(ResponseMessage.NEW_MAIN_MESSAGE.getMessage())
                .replyMarkup(formatter.createMainKeyboard())
                .build();

        return telegramClient.execute(sendMessage);
    }

    public void createMain(Long chatId, int menuId) {
        editMessage(
                chatId,
                menuId,
                ResponseMessage.MAIN_MESSAGE.getMessage(),
                formatter.createMainKeyboard()
        );
    }

    public void createMenu(Long chatId, int menuId, Map<String, Integer> positions) {
        handleAsync(
                databaseService.getCompletableFeatureMenu(),
                menu -> editMessage(
                        chatId,
                        menuId,
                        ResponseMessage.CHOOSE_PIZZA_MESSAGE.getMessage()
                                .formatted(formatter.printCurrentOrder(positions)),
                        formatter.createMenuKeyboard(menu)
                ),
                "Cannot send menu"
        );
    }

    public void deleteMessage(Long chatId, int menuId) throws TelegramApiException {
        DeleteMessage deleteMessage = DeleteMessage.builder()
                .chatId(chatId)
                .messageId(menuId)
                .build();

        telegramClient.execute(deleteMessage);
    }

    public void createRestaurantNotChose(Long chatId, int menuId) {
        createRestaurantsList(chatId, menuId, null);
    }

    public void createRestaurantsList(Long chatId, int menuId, String address) {
        String message = address == null
                ? ResponseMessage.RESTAURANT_NOT_CHOSE_MESSAGE.getMessage()
                : "You chose %s.".formatted(address.split("_")[0]);

        handleAsync(
                databaseService.getCompletableFeatureRestaurants(),
                restaurants -> editMessage(
                        chatId,
                        menuId,
                        message,
                        formatter.createRestaurantsKeyboard(restaurants)
                ),
                "Cannot send addresses"
        );
    }

    public void createOrder(Long chatId, int menuId, Map<String, Integer> positions) {
        editMessage(
                chatId,
                menuId,
                ResponseMessage.ORDER_MESSAGE.getMessage()
                        .formatted(formatter.printCurrentOrder(positions)),
                formatter.createOrderKeyboard()
        );
    }

    public void createOrder(Long chatId, int menuId, String message) {
        editMessage(
                chatId,
                menuId,
                message,
                formatter.createOrderKeyboard()
        );
    }


    public void createCancelOrder(Long chatId, int menuId, boolean fail) {
        String message = fail
                ? ResponseMessage.ORDER_CANCEL_FAILED_MESSAGE.getMessage()
                : ResponseMessage.ORDER_CANCEL_MESSAGE.getMessage();

        editMessage(
                chatId,
                menuId,
                message,
                formatter.createOrderKeyboard()
        );
    }

    public void createAddedPizzaMenu(
            Long chatId,
            int menuId,
            int quantity,
            SessionTracker session
    ) {
        String message = ResponseMessage.ADDED_PIZZA_MESSAGE.getMessage()
                .formatted(
                        session.getLastProduct().split("_")[0],
                        quantity,
                        formatter.printCurrentOrder(session.getOrder())
                );

        updatePizzaMenu(chatId, menuId, message);
    }

    public void createDeletedPizzaMenu(
            Long chatId,
            int menuId,
            SessionTracker session
    ) {
        String message = ResponseMessage.DELETED_PIZZA_MESSAGE.getMessage()
                .formatted(
                        session.getLastProduct().split("_")[0],
                        formatter.printCurrentOrder(session.getOrder())
                );

        updatePizzaMenu(chatId, menuId, message);
    }

    private void updatePizzaMenu(Long chatId, int menuId, String message) {
        handleAsync(
                databaseService.getCompletableFeatureMenu(),
                menu -> editMessage(
                        chatId,
                        menuId,
                        message,
                        formatter.createMenuKeyboard(menu)
                ),
                "Cannot send menu"
        );
    }

    public void createQuantityMenu(Long chatId, int menuId) {
        editMessage(
                chatId,
                menuId,
                ResponseMessage.QUANTITY_MESSAGE.getMessage(),
                formatter.createQuantityKeyboard()
        );
    }

    public void createBadQuantityMenu(Long chatId, int menuId) {
        editMessage(
                chatId,
                menuId,
                ResponseMessage.BAD_QUANTITY_MESSAGE.getMessage(),
                formatter.createQuantityKeyboard()
        );
    }

    public void createPaymentMenu(Long chatId, int menuId, String link, boolean fail) {
        String message = fail
                ? ResponseMessage.PAYMENT_FAILED_MESSAGE.getMessage()
                : ResponseMessage.PAYMENT_SUCCESS_MESSAGE.getMessage().formatted(link);

        editMessage(
                chatId,
                menuId,
                message,
                formatter.createOrderKeyboard()
        );
    }

    public void createOrders(Long chatId, int menuId) {
        handleAsync(
                databaseService.getCompletableFeatureOrders(chatId),
                orders -> editMessage(
                        chatId,
                        menuId,
                        formatter.printOrders(orders),
                        formatter.createMainKeyboard()
                ),
                "Cannot send orders"
        );
    }

    public void confirmOrder(Long chatId, String bill) {
        SessionTracker session = redisSessionService.getSession(chatId);
        CompletableFuture.runAsync(() -> {
            editMessage(chatId, session.getMenuId(), bill, new InlineKeyboardMarkup(List.of()));
            redisSessionService.deleteSession(chatId);
        });
    }

    private void editMessage(
            Long chatId,
            int menuId,
            String text,
            InlineKeyboardMarkup keyboard
    ) {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(menuId)
                .text(text)
                .replyMarkup(keyboard)
                .build();

        executeSafely(editMessage);
    }

    private void executeSafely(EditMessageText editMessage) {
        try {
            telegramClient.execute(editMessage);
        } catch (TelegramApiException e) {
            if (e.getMessage() != null &&
                    e.getMessage().contains("message is not modified")) {
                logger.debug("Telegram message already contains requested content");
                return;
            }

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
