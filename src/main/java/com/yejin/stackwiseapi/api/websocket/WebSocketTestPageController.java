package com.yejin.stackwiseapi.api.websocket;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "WebSocket Test Page", description = "WebSocket/STOMP 텍스트 HTML 페이지")
@Controller
@RequestMapping("/api/websocket/examples")
public class WebSocketTestPageController {

    @Operation(summary = "WebSocket/STOMP 테스트 페이지")
    @GetMapping("/tester")
    public String tester () {
        return "redirect:/websocket/stomp-chat.html";
    }

}
