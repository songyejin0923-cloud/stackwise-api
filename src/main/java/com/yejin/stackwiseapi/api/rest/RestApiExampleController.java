package com.yejin.stackwiseapi.api.rest;

import com.yejin.stackwiseapi.api.rest.algorithm.dto.RestEchoRequest;
import com.yejin.stackwiseapi.api.rest.algorithm.dto.RestEchoResponse;
import com.yejin.stackwiseapi.api.rest.algorithm.dto.RestHelloResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Tag(name = "REST API EXAMPLE", description = "요청 1번에 응답을 1번 변환하는 REST 예제")
@RestController
@RequestMapping("/api/rest/examples")
public class RestApiExampleController {

    @Operation(summary = "REST hello")
    @GetMapping("/hello")
    public RestHelloResponse hello() {
        return new RestHelloResponse(
            "REST는 HTTP 요청 1번에 HTTP 응답을 1번 변환하는 방식",
            LocalDateTime.now()
        );
    }

    @Operation(summary = "REST echo")
    @PostMapping("/echo")
    public RestEchoResponse echo(@RequestBody RestEchoRequest request) {
        return new RestEchoResponse(
            request.message(),
            "server received: " + request.message(),
            LocalDateTime.now()
        );
    }
}
