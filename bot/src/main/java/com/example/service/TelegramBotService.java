
package com.example.service;

import com.example.mapper.OrderMapper;
import com.example.config.BotConfig;
import com.example.exception.NotQuantityMessageException;
import com.example.request.OrderRequest;
import com.example.statehandler.ChatState;
import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class TelegramBotService implements SpringLongPollingBot,
        LongPollingSingleThreadUpdateConsumer {

    private final BotConfig botConfig;
    private final DatabaseService databaseService;
    private final BotAnswerService botAnswerService;
    private final OrderMapper orderMapper;

    private final Logger logger = LoggerFactory.getLogger(TelegramBotService.class);

    private final Map<Long, SessionTracker> sessions = new ConcurrentHashMap<>();

    @Override
    public String getBotToken() {
        return botConfig.token();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                Long chatId = update.getCallbackQuery().getMessage().getChatId();
                processUpdate(update, chatId);
            } else if (update.hasMessage()) {
                Long chatId = update.getMessage().getChatId();
                processUpdate(update, chatId);
            }
        } catch (TelegramApiException e) {
            logger.error("Telegram API error", e);
        } catch (NotQuantityMessageException e) {
            logger.info("User wrote bad message");
        } catch (Exception e) {
            logger.error("Error processing update", e);
        }
    }

    private void processUpdate(Update update, Long chatId)
            throws TelegramApiException {

        SessionTracker session = sessions.get(chatId);

        if (session == null) {
            initializeSession(chatId, update);
            return;
        }

        if (update.hasCallbackQuery()) {
            processCallback(update, chatId);
        } else if (update.getMessage().hasText()) {
            processMessage(update, chatId);
        }
    }

    private void initializeSession(Long chatId, Update update)
            throws TelegramApiException {

        SessionTracker session = new SessionTracker();
        Message message = botAnswerService.createAndGetNewMain(chatId);

        session.setMenuId(message.getMessageId());
        sessions.put(chatId, session);

        int messageId = update.hasCallbackQuery()
                ? update.getCallbackQuery().getMessage().getMessageId()
                : update.getMessage().getMessageId();

        botAnswerService.deleteMessage(chatId, messageId);
    }

    private void processCallback(Update update, Long chatId)
            throws TelegramApiException {

        CallbackQuery callbackQuery = update.getCallbackQuery();
        String callbackData = callbackQuery.getData();

        logger.info("User {} pressed {}", chatId, callbackData);

        int messageId = callbackQuery.getMessage().getMessageId();
        SessionTracker session = sessions.get(chatId);

        switch (callbackData) {
            case "MENU" -> {
                botAnswerService.createMenu(chatId, messageId, session.getOrder());
                session.setState(ChatState.MENU);
            }

            case "ORDERS" ->
                    botAnswerService.createOrders(chatId, messageId);

            case "MENU-EXIT" -> {
                session.getOrder().remove(session.getLastProduct());
                session.setLastProduct(null);
                session.setState(ChatState.MENU);

                botAnswerService.createMenu(chatId, messageId, session.getOrder());
            }

            case "MAIN-EXIT" ->
                    botAnswerService.createMain(chatId, messageId);

            case "ORDER", "ORDER-EXIT" -> {
                botAnswerService.createOrder(chatId, messageId, session.getOrder());
                session.setState(ChatState.MENU);
            }

            case "RESTAURANTS" -> {
                botAnswerService.createRestaurantsList(
                        chatId,
                        messageId,
                        session.getAddress()
                );
                session.setState(ChatState.ADDRESS);
            }

            case "CLEAR" ->
                    clearOrder(chatId, messageId, session);

            case "PAYMENT" ->
                    processPayment(chatId, messageId, session);

            default ->
                    processAdditionalCallback(callbackData, chatId, messageId, session);
        }
    }

    private void clearOrder(
            Long chatId,
            int messageId,
            SessionTracker session
    ) {
        if (ChatState.ACTIVEORDER.equals(session.getState())) {
            databaseService.cancelOrder(chatId)
                    .doOnSuccess(unused -> {
                        session.getOrder().clear();
                        session.setState(ChatState.MENU);
                        botAnswerService.createCancelOrder(chatId, messageId, false);
                    })
                    .doOnError(error -> {
                        logger.error("Deleting order {} failed", chatId, error);
                        botAnswerService.createCancelOrder(chatId, messageId, true);
                    })
                    .subscribe();
            return;
        }

        if (session.getOrder().isEmpty()) {
            botAnswerService.createOrderIsEmpty(chatId, messageId);
        } else {
            session.getOrder().clear();
            botAnswerService.createClearedOrder(chatId, messageId);
        }
    }

    private void processPayment(
            Long chatId,
            int messageId,
            SessionTracker session
    ) {
        if (session.getAddress() == null) {
            botAnswerService.createRestaurantNotChose(chatId, messageId);
            return;
        }

        if (session.getOrder().isEmpty()) {
            botAnswerService.createOrderIsEmpty(chatId, messageId);
            return;
        }

        OrderRequest orderRequest = orderMapper.toRequest(session);

        databaseService.sendOrder(orderRequest, chatId)
                .subscribe(
                        response -> {
                            logger.info("Order success");
                            botAnswerService.createPaymentMenu(
                                    chatId,
                                    messageId,
                                    response.link(),
                                    false
                            );
                        },
                        error -> {
                            logger.error("Failed to send order", error);
                            botAnswerService.createPaymentMenu(
                                    chatId,
                                    messageId,
                                    "",
                                    true
                            );
                        }
                );
    }

    private void processAdditionalCallback(
            String callbackData,
            Long chatId,
            int messageId,
            SessionTracker session
    ) throws TelegramApiException {

        if (ChatState.QUANTITY.equals(session.getState())) {
            int quantity = Integer.parseInt(callbackData);
            updateQuantity(chatId, messageId, quantity, session);

        } else if (callbackData.startsWith("ADDRESS_")) {
            String address = callbackData.substring("ADDRESS_".length());

            session.setAddress(address);
            botAnswerService.createRestaurantsList(
                    chatId,
                    messageId,
                    session.getAddress()
            );

        } else if (callbackData.startsWith("PRODUCT_")) {
            String productName = callbackData.substring("PRODUCT_".length());

            logger.info("User {} choose {}", chatId, productName);

            session.getOrder().put(productName, 0);
            session.setLastProduct(productName);
            session.setState(ChatState.QUANTITY);

            botAnswerService.createQuantityMenu(chatId, messageId);
        }
    }

    private void updateQuantity(
            Long chatId,
            int messageId,
            int quantity,
            SessionTracker session
    ) {
        String product = session.getLastProduct();

        if (quantity == 0) {
            session.getOrder().remove(product);
            botAnswerService.createDeletedPizzaMenu(
                    chatId,
                    messageId,
                    session
            );
        } else {
            session.getOrder().put(product, quantity);
            botAnswerService.createAddedPizzaMenu(
                    chatId,
                    messageId,
                    quantity,
                    session
            );
        }

        logger.info(
                "User {} choose {} with quantity {}",
                chatId,
                product,
                quantity
        );

        logger.info("User {} current order {}", chatId, session.getOrder());

        session.setState(ChatState.MENU);
    }

    private void processMessage(Update update, Long chatId)
            throws TelegramApiException, NotQuantityMessageException {

        String text = update.getMessage().getText();

        logger.info("User {} writes {}", chatId, text);

        SessionTracker session = sessions.get(chatId);

        if (!ChatState.QUANTITY.equals(session.getState())) {
            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );
            throw new NotQuantityMessageException();
        }

        int messageId = session.getMenuId();

        try {
            int quantity = Integer.parseInt(text);

            if (quantity < 0 || quantity > 20) {
                throw new NumberFormatException();
            }

            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );

            updateQuantity(chatId, messageId, quantity, session);

        } catch (NumberFormatException exception) {
            botAnswerService.createBadQuantityMenu(chatId, messageId);
            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );
        }
    }
}
