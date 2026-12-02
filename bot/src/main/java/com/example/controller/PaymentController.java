package com.example.controller;

import com.example.response.ConfirmResponse;
import com.example.service.BotAnswerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class PaymentController {

    private final BotAnswerService botAnswerService;

    @PostMapping("/confirm")
    @ResponseStatus
    public ResponseEntity<Void> confirmOrder(@RequestParam Long telegramId, @RequestBody ConfirmResponse response) {
        try {
            botAnswerService.confirmOrder(telegramId, response.bill());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
