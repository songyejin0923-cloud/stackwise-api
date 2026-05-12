package com.yejin.stackwiseapi.api.sse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;

@Tag(name = "SSE API Example", description = "서버가 이벤트를 계속 밀어주는 SSE 예제")
@RestController
@RequestMapping("/api/sse/examples")
public class SseApiExampleController {

    @Operation(summary = "SSE tick stream")
    @GetMapping(value = "ticks", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter ticks(@RequestParam(defaultValue = "5") int count) {
        SseEmitter emitter = new SseEmitter(30_000L);
        int eventCount = Math.max(1, Math.min(count, 100));

        Thread.startVirtualThread(() -> {
            try {
                for (int i = 1; i <= eventCount; i++) {
                    emitter.send(SseEmitter.event()
                        .name("tick")
                        .id(String.valueOf(i))
                        .data(new SseTickEvent(i, "server event" + i, LocalDateTime.now()))
                    );
                    Thread.sleep(1_000L);
                }
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    public record SseTickEvent(
        int sequence,
        String message,
        LocalDateTime serverTime
    ) {

    }
}
