package com.example.service;

import com.example.messages.ResponseMessage;
import com.example.response.MenuResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class BotAnswerService {

    private final KeyboardFormatter formatter;
    private final TelegramClient telegramClient;
    private final DatabaseService databaseService;

    public Message createAndGetNewMenu(Long chatId) throws TelegramApiException {
        SendMessage sendMessage = SendMessage.builder()
                .chatId(chatId)
                .text(ResponseMessage.NEW_MENU_MESSAGE.getMessage())
                .replyMarkup(formatter.createMainKeyboard())
                .build();
        return telegramClient.execute(sendMessage);
    }

    public void createMenu(Long chatId, int messageId) throws TelegramApiException {
        MenuResponse menu = databaseService.getMenu();

        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.CHOOSE_PIZZA_MESSAGE.getMessage())
                .replyMarkup(formatter.createMenuKeyboard(menu))
                .build();
        telegramClient.execute(editMessage);
    }

    public void deletePreviousMessage(Long chatId, int messageId) throws TelegramApiException {
        DeleteMessage deleteMessage = DeleteMessage.builder()
                .messageId(messageId)
                .chatId(chatId)
                .build();

        telegramClient.execute(deleteMessage);
    }

    public void createOrder(Long chatId, int messageId) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(ResponseMessage.ORDER_MESSAGE.getMessage())
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        telegramClient.execute(editMessage);
    }

    public void createOrderList(Long chatId, int messageId, Map<String, Integer> order) throws TelegramApiException {
        EditMessageText editMessage = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(formatter.printCurrentOrder(order))
                .replyMarkup(formatter.createOrderKeyboard())
                .build();
        telegramClient.execute(editMessage);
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
}
