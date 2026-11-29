package com.example.messages;

import lombok.Getter;

@Getter
public enum ResponseMessage {
    NEW_MENU_MESSAGE("Use the new Menu. Choose the option:"),
    MENU_MESSAGE("Choose the option:"),
    CLEAR_ORDER_MESSAGE("Order cleared. Choose the option:"),
    CHOOSE_PIZZA_MESSAGE("Choose the pizza:"),
    ADDED_PIZZA_MESSAGE("Added %s %d. Choose pizza:"),
    QUANTITY_MESSAGE("Choose quantity or type number 1 to 20:"),
    BAD_QUANTITY_MESSAGE("Bad number. Choose quantity or type number 1 to 20, 0 to delete:"),
    ORDER_MESSAGE("Your order:");

    private final String message;

    ResponseMessage(String message) {
        this.message = message;
    };
}
