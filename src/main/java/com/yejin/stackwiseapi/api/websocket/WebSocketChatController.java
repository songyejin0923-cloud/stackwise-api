package com.yejin.stackwiseapi.api.websocket;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;

@Controller
public class WebSocketChatController {

    @MessageMapping("/chat.send")
    @SendTo("/topic/chat")
    public ChatMessageResponse send(@Payload ChatMessageRequest request) {
        return new ChatMessageResponse(
            request.sender(),
            "server 응답: " + request.message(),
            LocalDateTime.now()
        );
    }



    public record ChatMessageRequest(String sender, String message){
    }
    public record ChatMessageResponse(String sender, String message, LocalDateTime serverTime) {
    }
}
