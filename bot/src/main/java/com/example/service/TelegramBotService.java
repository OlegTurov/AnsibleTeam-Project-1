package com.example.service;

import com.example.mapper.OrderMapper;
import com.example.config.BotConfig;
import com.example.exception.NotQuantityMessageException;
import com.example.request.OrderRequest;
import com.example.statehandler.ChatState;
import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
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
@Log4j2
@RequiredArgsConstructor
public class TelegramBotService implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private final BotConfig botConfig;
    private final DatabaseService databaseService;
    private final Logger logger = LoggerFactory.getLogger(TelegramBotService.class);
    private final Map<Long, SessionTracker> sessions = new ConcurrentHashMap<>();
    private final BotAnswerService botAnswerService;
    private final OrderMapper orderMapper;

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
        boolean isCallback;
        try {
            Long chatId;
            if (update.getMessage() == null) {
                chatId = update.getCallbackQuery().getMessage().getChatId();
                isCallback = true;
            } else {
                chatId = update.getMessage().getChatId();
                isCallback = false;
            }
            if (sessions.containsKey(chatId)) {
                    if (update.hasMessage() && update.getMessage().hasText()) {
                        processMessage(update, chatId);
                    } else if (update.hasCallbackQuery()) {
                        processCallback(update, chatId);
                    }
            } else {
                SessionTracker sessionTracker = new SessionTracker();
                sessions.put(chatId, sessionTracker);

                Message message = botAnswerService.createAndGetNewMain(chatId);

                int messageId;
                if (isCallback) {
                    messageId = update.getCallbackQuery().getMessage().getMessageId();
                } else {
                    messageId = update.getMessage().getMessageId();
                }

                sessionTracker.setMenuId(message.getMessageId());

                botAnswerService.deleteMessage(chatId, messageId);
            }
        } catch (TelegramApiException e) {
            logger.warn(e.getMessage());
        } catch (NotQuantityMessageException e) {
            logger.info("User wrote bad message");
        } catch (Exception e) {
            logger.error(e.getMessage());
        }

    }

    private void processCallback(Update update, Long chatId) throws TelegramApiException {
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

            case "ORDERS" -> {
                botAnswerService.createOrders(chatId, messageId);
            }

            case "MENU-EXIT" -> {
                session.setState(ChatState.MENU);
                session.getOrder().remove(session.getLastProduct());
                session.setLastProduct(null);
                botAnswerService.createMenu(chatId, messageId, session.getOrder());
            }

            case "MAIN-EXIT" -> {
                botAnswerService.createMain(chatId, messageId);
            }

            case "ORDER", "ORDER-EXIT" -> {
                botAnswerService.createOrder(chatId, messageId, session.getOrder());
                session.setState(ChatState.MENU);
            }

            case "RESTAURANTS" -> {
                botAnswerService.createRestaurantsList(chatId, messageId, session.getAddress());
                session.setState(ChatState.ADDRESS);
            }

            case "CLEAR" -> {
                if (ChatState.PAYMENTLINK.equals(session.getState())) {
                    databaseService.cancelOrder(chatId)
                            .doOnSuccess(unused -> {
                                session.getOrder().clear();
                                botAnswerService.createCancelOrder(chatId, messageId, false);
                                session.setState(ChatState.MENU);
                            })
                            .doOnError(error -> {
                                logger.error("Deleting order {} failed", chatId);
                                botAnswerService.createCancelOrder(chatId, messageId, true);
                            })
                            .subscribe();

                } else {
                    if (session.getOrder().isEmpty()) {
                        botAnswerService.createOrderIsEmpty(chatId, messageId);
                    } else {
                        session.getOrder().clear();
                        botAnswerService.createClearedOrder(chatId, messageId);
                    }
                }
            }

            case "PAYMENT" -> {
                if (session.getAddress() == null) {
                    botAnswerService.createRestaurantNotChose(chatId, messageId);
                } else if (session.getOrder().isEmpty()){
                    botAnswerService.createOrderIsEmpty(chatId, messageId);
                } else {
                    OrderRequest orderRequest = orderMapper.toRequest(session);
                    databaseService.sendOrder(orderRequest, chatId)
                            .subscribe(
                                    url -> {
                                        logger.info("Order success");
                                        botAnswerService.createPaymentMenu(chatId, messageId, url.link(), false);
                                    },
                                    error -> {
                                        botAnswerService.createPaymentMenu(chatId, messageId, "", true);
                                        logger.error("Failed to send order {}", error.getMessage());
                                    }
                            );
                }

            }

            default -> {
                if (ChatState.QUANTITY.equals(session.getState())) {
                    int quantity = Integer.parseInt(callbackData);
                    String lastProduct = session.getLastProduct();
                    if (quantity == 0 && session.getOrder().containsKey(lastProduct)) {
                        session.getOrder().remove(session.getLastProduct());
                        botAnswerService.createDeletedPizzaMenu(chatId, messageId, session);
                    } else {
                        session.getOrder().put(lastProduct, quantity);
                        botAnswerService.createAddedPizzaMenu(chatId, messageId, quantity, session);
                    }
                    logger.info("User {} choose {} with quantity {}", chatId, lastProduct, quantity);
                    logger.info("User {} current order {}", chatId, session.getOrder());
                    session.setState(ChatState.MENU);
                    //TODO: нужно продумать логику обработки id
                } else if (callbackData.startsWith("ADDRESS_")) {
                    String address = callbackData.substring("ADDRESS_".length());
                    session.setAddress(address);
                    botAnswerService.createRestaurantsList(chatId, messageId, session.getAddress());
                } else if (callbackData.startsWith("PRODUCT_")) {
                    String productName = callbackData.substring("PRODUCT_".length());
                    logger.info("User {} choose {}", chatId, productName);
                    session.getOrder().put(productName, 0);
                    session.setLastProduct(productName);
                    session.setState(ChatState.QUANTITY);
                    botAnswerService.createQuantityMenu(chatId, messageId);
                }
            }
        }

    }

    private void processMessage(Update update, Long chatId) throws TelegramApiException, NotQuantityMessageException {
        String text = update.getMessage().getText();
        logger.info("User {} writes {}", chatId, text);

        SessionTracker session = sessions.get(chatId);
        if (ChatState.QUANTITY.equals(session.getState())) {
            int messageId = session.getMenuId();
            try {
                int quantity = Integer.parseInt(text);
                if (-1 < quantity && quantity < 21) {

                    botAnswerService.deleteMessage(chatId, update.getMessage().getMessageId());
                    if (quantity != 0) {
                        session.getOrder().put(session.getLastProduct(), quantity);
                        botAnswerService.createAddedPizzaMenu(chatId, messageId, quantity, session);
                    } else {
                        session.getOrder().remove(session.getLastProduct());
                        botAnswerService.createDeletedPizzaMenu(chatId, messageId, session);
                    }
                    session.setState(ChatState.MENU);
                } else {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                botAnswerService.createBadQuantityMenu(chatId, messageId);
                botAnswerService.deleteMessage(chatId, update.getMessage().getMessageId());
            }
        } else {
            botAnswerService.deleteMessage(chatId, update.getMessage().getMessageId());
            throw new NotQuantityMessageException();
        }
    }
    
}
