package com.yejin.stackwiseapi.api.rest.algorithm;

import com.yejin.stackwiseapi.api.rest.algorithm.dto.AlgorithmResultResponse;
import com.yejin.stackwiseapi.api.rest.algorithm.dto.AlgorithmScenarioRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Algorithm REST API", description = "Gateway ↔ Algorithm REST 연동 API")
@RestController
@RequestMapping("/api/v1/algorithm/scenario")
@RequiredArgsConstructor
@Slf4j
public class AlgorithmController {

    private final AlgorithmPlacementService algorithmPlacementService;

    @Operation(summary = "시나리오 적재 계산")
    @PostMapping(consumes = "application/json", produces = "application/json")
    public ResponseEntity<AlgorithmResultResponse> run(@Valid @RequestBody AlgorithmScenarioRequest request) {
        long start = System.nanoTime();

        AlgorithmResultResponse response = algorithmPlacementService.place(request);

        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        log.info(
            "algorithm.rest scenarioId={} batchId={} boxCount={} success={} errorCode={} elapsedMs={}",
            request.scenarioId(),
            request.batchId(),
            request.boxes() == null ? 0 : request.boxes().size(),
            response.success(),
            response.errorCode(),
            elapsedMs
        );

        return ResponseEntity.ok(response);
    }
}
