package com.yejin.stackwiseapi.api.websocket.warehouse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequiredArgsConstructor
public class WarehouseScenarioController {

    private final WarehouseScenarioService scenarioService;

    @MessageMapping("/warehouse.start")
    public void start(@Payload(required = false) WarehouseScenarioService.WarehouseScenarioRequest request) {
        scenarioService.startScenario(request);
    }

    @MessageMapping("/warehouse.reset")
    public void reset() {
        scenarioService.reset();
    }

    @Tag(name = "WebSocket Warehouse Scenario", description = "컨베이어/컨테이너 충돌 회피 WebSocket 시나리오")
    @Controller
    @RequestMapping("/api/websocket/warehouse")
    static class PageController {

        @Operation(summary = "Warehouse WebSocket 시나리오 테스트 페이지")
        @GetMapping("/tester")
        public String tester() {
            return "redirect:/websocket/warehouse-scenario.html";
        }
    }
}
