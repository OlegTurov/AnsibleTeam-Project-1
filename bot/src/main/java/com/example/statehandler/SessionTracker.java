package com.example.statehandler;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@NoArgsConstructor
@Data
public class SessionTracker {
    Map<String, Integer> order = new HashMap<>();
    ChatState state = ChatState.MENU;
    String lastProduct;
    int menuId;
    String address;
}
