package com.example.service;

import com.example.config.BotConfig;
import com.example.exception.NotQuantityMessageException;
import com.example.messages.ResponseMessage;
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
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.HashMap;
import java.util.Map;

@Service
@Log4j2
@RequiredArgsConstructor
public class TelegramBotService implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private final BotConfig botConfig;
    private final KeyboardFormatter keyboardFormatter;
    private final TelegramClient telegramClient;
    private final Logger logger = LoggerFactory.getLogger(TelegramBotService.class);
    private final Map<Long, SessionTracker> sessions = new HashMap<>();
    private final BotAnswerService botAnswerService;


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

                Message message = botAnswerService.createAndGetNewMenu(chatId);

                int messageId;
                if (isCallback) {
                    messageId = update.getCallbackQuery().getMessage().getMessageId();
                } else {
                    messageId = update.getMessage().getMessageId();
                }

                sessionTracker.setMenuId(message.getMessageId());

                botAnswerService.deletePreviousMessage(chatId, messageId);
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
        EditMessageText editMessage = null;
        switch (callbackData) {
            case "MENU", "MAIN-EXIT" -> {
                botAnswerService.createMenu(chatId, messageId);
            }

            case "ORDER" -> {
                botAnswerService.createOrder(chatId, messageId);
            }

            case "CHECK" -> {
                botAnswerService.createOrderList(chatId, messageId, sessions.get(chatId).getOrder());
            }

            case "CLEAR" -> {
                // Очистка заказа
                editMessage = EditMessageText.builder()
                        .chatId(chatId)
                        .messageId(messageId)
                        .text(ResponseMessage.CLEAR_ORDER_MESSAGE.getMessage())
                        .replyMarkup(keyboardFormatter.createOrderKeyboard())
                        .build();
            }

            default -> {
                SessionTracker session = sessions.get(chatId);

                if (ChatState.QUANTITY.equals(session.getState())) {
                    int quantity = Integer.parseInt(callbackData);

                    session.getOrder().put(session.getLastProduct(), quantity);
                    session.setState(ChatState.MENU);

                    editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.ADDED_PIZZA_MESSAGE.getMessage()
                                    .formatted(session.getLastProduct(), quantity))
                            .replyMarkup(keyboardFormatter.createMenuKeyboard(dbService.getMenu()))
                            .build();

                } else if (callbackData.startsWith("PRODUCT_")) {
                    String productName = callbackData.substring("PRODUCT_".length());

                    session.getOrder().put(productName, 0);
                    session.setLastProduct(productName);
                    session.setState(ChatState.QUANTITY);

                    editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.QUANTITY_MESSAGE.getMessage())
                            .replyMarkup(keyboardFormatter.createQuantityKeyboard())
                            .build();
                }
            }
        }

    }

    private void processMessage(Update update, Long chatId) throws TelegramApiException, NotQuantityMessageException {
        String text = update.getMessage().getText();
        logger.info("User {} writes {}", chatId, text);

        SessionTracker sessionTracker = sessions.get(chatId);
        if (ChatState.QUANTITY.equals(sessionTracker.getState())) {
            int messageId = sessionTracker.getMenuId();
            try {
                int quantity = Integer.parseInt(text);
                if (0 < quantity && quantity < 21) {
                    sessionTracker.getOrder().put(sessionTracker.getLastProduct(), quantity);
                    EditMessageText editMessage = EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(ResponseMessage.ADDED_PIZZA_MESSAGE.getMessage().formatted(sessionTracker.getLastProduct(), quantity))
                            .replyMarkup(keyboardFormatter.createMenuKeyboard(dbService.getMenu()))
                            .build();

                    DeleteMessage deleteMessage = DeleteMessage.builder()
                            .messageId(update.getMessage().getMessageId())
                            .chatId(chatId)
                            .build();
                    logger.info("Menu ID: {}", update.getMessage().getMessageId() - 1);
                    logger.info("User message ID: {}", update.getMessage().getMessageId());
                    telegramClient.execute(editMessage);
                    telegramClient.execute(deleteMessage);
                    sessionTracker.setState(ChatState.MENU);
                } else {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                EditMessageText editMessage = EditMessageText.builder()
                        .chatId(chatId)
                        .messageId(messageId)
                        .text(ResponseMessage.BAD_QUANTITY_MESSAGE.getMessage())
                        .replyMarkup(keyboardFormatter.createQuantityKeyboard())
                        .build();

                DeleteMessage deleteMessage = DeleteMessage.builder()
                        .messageId(update.getMessage().getMessageId())
                        .chatId(chatId)
                        .build();

                telegramClient.execute(deleteMessage);

                telegramClient.execute(editMessage);
            }
        } else {
            DeleteMessage deleteMessage = DeleteMessage.builder()
                    .messageId(update.getMessage().getMessageId())
                    .chatId(chatId)
                    .build();
            telegramClient.execute(deleteMessage);
            throw new NotQuantityMessageException();
        }
    }
    
}
