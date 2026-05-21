package com.yejin.stackwiseapi.api.websocket.warehouse;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WarehouseScenarioService {

    private static final String TOPIC = "/topic/warehouse";
    private static final int DEFAULT_CONTAINER_WIDTH = 700;
    private static final int DEFAULT_CONTAINER_HEIGHT = 800;
    private static final int DEFAULT_CONTAINER_DEPTH = 500;
    private static final long DISPATCH_INTERVAL_MILLIS = 1_200L;
    private static final long CONVEYOR_TRAVEL_MILLIS = 2_200L;
    private static final double MIN_SUPPORT_RATIO = 0.6;

    // ── 무게 등급 임계값 (박스 부피 기준, mm³) ──────────────────────────────
    // TYPE_4(4호): 205×155×140 = 4,450,850 mm³  → HEAVY
    // TYPE_3(3호): 170×125×105 = 2,231,250 mm³  → MEDIUM
    // TYPE_2 이하 / TOTE      → LIGHT
    private static final long HEAVY_VOLUME_THRESHOLD  = 3_000_000L; // 이상이면 HEAVY
    private static final long MEDIUM_VOLUME_THRESHOLD = 1_500_000L; // 이상이면 MEDIUM

    private final SimpMessagingTemplate messagingTemplate;
    private final Object lock = new Object();
    private final List<PlacedBox> placedBoxes = new ArrayList<>();
    private ContainerSpace container = new ContainerSpace(
        DEFAULT_CONTAINER_WIDTH,
        DEFAULT_CONTAINER_HEIGHT,
        DEFAULT_CONTAINER_DEPTH
    );
    private long runId = 0;

    // ── 박스 부피로 무게 등급 판별 ─────────────────────────────────────────
    private WeightGrade weightGradeOf(Size3d size) {
        long volume = (long) size.width() * size.height() * size.depth();
        if (volume >= HEAVY_VOLUME_THRESHOLD)  return WeightGrade.HEAVY;
        if (volume >= MEDIUM_VOLUME_THRESHOLD) return WeightGrade.MEDIUM;
        return WeightGrade.LIGHT;
    }

    private enum WeightGrade { HEAVY, MEDIUM, LIGHT }

    public void startScenario(WarehouseScenarioRequest request) {
        WarehouseScenarioRequest scenarioRequest = request == null
            ? WarehouseScenarioRequest.defaultScenario()
            : request.normalized();
        long currentRunId;
        synchronized (lock) {
            runId++;
            currentRunId = runId;
            container = scenarioRequest.container();
            placedBoxes.clear();
        }

        publish(WarehouseEvent.info(
            "SCENARIO_STARTED",
            "Scenario started. Heavy boxes will always be placed on floor 1.",
            snapshot()
        ));

        List<BoxPlan> boxes;
        try {
            synchronized (lock) {
                boxes = planDispatchOrder(scenarioRequest.boxes());
                placedBoxes.clear();
            }
        } catch (RuntimeException e) {
            synchronized (lock) {
                placedBoxes.clear();
            }
            boxes = fallbackDispatchOrder(scenarioRequest.boxes());
            publish(WarehouseEvent.info(
                "SCENARIO_PLAN_FALLBACK",
                "Dispatch planning failed, fallback order used: " + e.getMessage(),
                snapshot()
            ));
        }

        for (int i = 0; i < boxes.size(); i++) {
            dispatch(currentRunId, boxes.get(i), i * DISPATCH_INTERVAL_MILLIS);
        }
    }

    public void reset() {
        synchronized (lock) {
            runId++;
            placedBoxes.clear();
        }
        publish(WarehouseEvent.info("RESET", "Container placement was reset.", snapshot()));
    }

    private List<BoxPlan> planDispatchOrder(List<BoxPlan> boxes) {
        // ── 수정 1: HEAVY → MEDIUM → LIGHT 순서로 먼저 정렬한 뒤 계획 ──────
        // 기존 dispatchOrderScore 재정렬을 무게 등급 우선 정렬로 대체.
        // 같은 등급 내에서는 부피 내림차순(큰 것 먼저) → destination 거리 내림차순.
        List<BoxPlan> remainingBoxes = new ArrayList<>(boxes);
        remainingBoxes.sort(Comparator
            .comparingInt((BoxPlan b) -> weightGradeOf(b.size()).ordinal())   // HEAVY=0 먼저
            .thenComparingLong((BoxPlan b) ->                                  // 같은 등급 내 부피 큰 것 먼저
                -((long) b.size().width() * b.size().height() * b.size().depth()))
            .thenComparingInt((BoxPlan b) ->
                -Destination.from(b.destination()).distanceRank())             // 먼 목적지 먼저(안쪽 배치)
            .thenComparing(BoxPlan::id)
        );

        List<BoxPlan> plannedBoxes = new ArrayList<>();

        while (!remainingBoxes.isEmpty()) {
            BoxPlan nextBox = remainingBoxes.get(0); // 이미 정렬된 순서 그대로 사용
            Position3d finalPosition = findAvailablePosition(nextBox);
            placedBoxes.add(new PlacedBox(
                nextBox.id(),
                nextBox.size(),
                nextBox.desiredPosition(),
                finalPosition,
                nextBox.conveyor(),
                nextBox.destination(),
                layerOf(finalPosition, nextBox.size()),
                LocalDateTime.now()
            ));
            plannedBoxes.add(nextBox);
            remainingBoxes.remove(0);
        }

        return plannedBoxes;
    }

    private List<BoxPlan> fallbackDispatchOrder(List<BoxPlan> boxes) {
        return boxes.stream()
            .sorted(Comparator
                .comparingInt((BoxPlan box) -> weightGradeOf(box.size()).ordinal()) // HEAVY 먼저
                .thenComparingInt((BoxPlan box) -> Destination.from(box.destination()).distanceRank())
                .reversed()
                .thenComparing(BoxPlan::id))
            .toList();
    }

    private double dispatchOrderScore(BoxPlan box) {
        Position3d position = findAvailablePosition(box);
        int layer = layerOf(position, box.size());
        return position.z() * 2.0
            + position.x() * 0.2
            + box.size().height() * 0.5
            + accessBlockingPenalty(position, box.size()) * 1.4
            + (layer == 2 ? container.depth() * 0.04 : 0.0)
            + (layer > 2 ? container.height() * 20.0 : 0.0)
            + position.x() * 0.05
            - Destination.from(box.destination()).distanceRank() * 20.0;
    }

    private void dispatch(long currentRunId, BoxPlan box, long dispatchDelayMillis) {
        Thread.startVirtualThread(() -> {
            try {
                Thread.sleep(dispatchDelayMillis);
                if (!isCurrentRun(currentRunId)) return;
                publish(WarehouseEvent.box(
                    "BOX_DISPATCHED",
                    box.id() + " box for " + box.destination() + " entered the " + box.conveyor() + " conveyor.",
                    box, null, false, snapshot()
                ));
                Thread.sleep(box.travelMillis());
                if (!isCurrentRun(currentRunId)) return;
                arrive(box);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                publish(WarehouseEvent.info("SCENARIO_ERROR",
                    "Box dispatch failed: " + e.getMessage(), snapshot()));
            }
        });
    }

    private boolean isCurrentRun(long currentRunId) {
        synchronized (lock) {
            return runId == currentRunId;
        }
    }

    private void arrive(BoxPlan box) {
        PlacedBox placedBox;
        boolean relocated;
        synchronized (lock) {
            Position3d finalPosition = findAvailablePosition(box);
            relocated = !finalPosition.equals(box.desiredPosition());
            placedBox = new PlacedBox(
                box.id(),
                box.size(),
                box.desiredPosition(),
                finalPosition,
                box.conveyor(),
                box.destination(),
                layerOf(finalPosition, box.size()),
                LocalDateTime.now()
            );
            placedBoxes.add(placedBox);
            placedBoxes.sort(Comparator.comparing(PlacedBox::arrivedAt));
        }

        String message = relocated
            ? box.id() + " box was moved to an available position without collision."
            : box.id() + " box was placed at the requested position.";

        publish(WarehouseEvent.box(
            relocated ? "BOX_RELOCATED" : "BOX_PLACED",
            message, box, placedBox, relocated, snapshot()
        ));
    }

    private Position3d findAvailablePosition(BoxPlan box) {
        validateBoxFits(box);

        WeightGrade grade = weightGradeOf(box.size());

        List<Position3d> placeableCandidates = candidatePositions(box.size()).stream()
            .filter(candidate -> isSupported(candidate, box.size()))
            .filter(candidate -> placedBoxes.stream()
                .noneMatch(placedBox ->
                    overlaps(candidate, box.size(), placedBox.finalPosition(), placedBox.size())))
            .toList();

        // ── 수정 2: HEAVY/MEDIUM 박스는 반드시 1층(y=0) 후보만 허용 ──────────
        List<Position3d> candidates;
        if (grade == WeightGrade.HEAVY || grade == WeightGrade.MEDIUM) {
            List<Position3d> floor1Candidates = placeableCandidates.stream()
                .filter(candidate -> candidate.y() == 0)
                .toList();
            // 1층에 공간이 없으면 전체 후보로 폴백 (배치 불가 방지)
            candidates = floor1Candidates.isEmpty() ? placeableCandidates : floor1Candidates;
        } else {
            // LIGHT 박스는 기존 로직: 1~2층 선호, 없으면 전체
            List<Position3d> preferredCandidates = placeableCandidates.stream()
                .filter(candidate -> layerOf(candidate, box.size()) <= 2)
                .toList();
            candidates = preferredCandidates.isEmpty() ? placeableCandidates : preferredCandidates;
        }

        // ── 목적지 거리에 따라 z 방향 결정 ──────────────────────────────────
        // distanceRank 1(고척1동, 가까움) → 앞쪽(z 작은 값) 우선
        // distanceRank 2~3(구로·개봉, 먼 곳) → 안쪽(z 큰 값) 우선
        int distanceRank = Destination.from(box.destination()).distanceRank();
        Comparator<Position3d> zOrder = (distanceRank <= 1)
            ? Comparator.comparingInt(Position3d::z)           // 앞쪽 우선
            : Comparator.comparingInt(Position3d::z).reversed(); // 안쪽 우선

        return candidates.stream()
            .min(Comparator
                .comparingDouble((Position3d position) -> placementScore(position, box.size()))
                .thenComparing(zOrder)
                .thenComparingInt(Position3d::x)
                .thenComparingInt(Position3d::y))
            .orElseThrow(() ->
                new IllegalStateException("No available container space for " + box.id() + " box."));

    }

    private void validateBoxFits(BoxPlan box) {
        Size3d size = box.size();
        if (size.width() > container.width()
            || size.height() > container.height()
            || size.depth() > container.depth()) {
            throw new IllegalStateException(box.id() + " box is bigger than the container.");
        }
    }

    private List<Position3d> candidatePositions(Size3d size) {
        Set<Integer> xCandidates = new LinkedHashSet<>();
        Set<Integer> yCandidates = new LinkedHashSet<>();
        Set<Integer> zCandidates = new LinkedHashSet<>();

        xCandidates.add(0);
        yCandidates.add(0);
        zCandidates.add(0);

        for (PlacedBox placedBox : placedBoxes) {
            int x = placedBox.finalPosition().x();
            int y = placedBox.finalPosition().y();
            int z = placedBox.finalPosition().z();
            int right = x + placedBox.size().width();
            int top   = y + placedBox.size().height();
            int back  = z + placedBox.size().depth();

            if (x     <= container.width()  - size.width())  xCandidates.add(x);
            if (right <= container.width()  - size.width())  xCandidates.add(right);
            if (y     <= container.height() - size.height()) yCandidates.add(y);
            if (top   <= container.height() - size.height()) yCandidates.add(top);
            if (z     <= container.depth()  - size.depth())  zCandidates.add(z);
            if (back  <= container.depth()  - size.depth())  zCandidates.add(back);
        }

        List<Position3d> candidates = new ArrayList<>();
        for (int y : yCandidates) {
            for (int z : zCandidates) {
                for (int x : xCandidates) {
                    candidates.add(new Position3d(x, y, z));
                }
            }
        }
        return candidates;
    }

    private boolean isSupported(Position3d position, Size3d size) {
        if (position.y() == 0) return true;

        double supportedArea = placedBoxes.stream()
            .filter(placedBox ->
                placedBox.finalPosition().y() + placedBox.size().height() == position.y())
            .mapToDouble(placedBox -> supportArea(placedBox, position, size))
            .sum();

        double bottomArea = (double) size.width() * size.depth();
        return supportedArea / bottomArea >= MIN_SUPPORT_RATIO;
    }

    private double supportArea(PlacedBox placedBox, Position3d position, Size3d size) {
        Position3d basePosition = placedBox.finalPosition();
        Size3d baseSize = placedBox.size();
        int overlapX = Math.max(0,
            Math.min(position.x() + size.width(),  basePosition.x() + baseSize.width())
                - Math.max(position.x(),                 basePosition.x()));
        int overlapZ = Math.max(0,
            Math.min(position.z() + size.depth(),  basePosition.z() + baseSize.depth())
                - Math.max(position.z(),                 basePosition.z()));
        return (double) overlapX * overlapZ;
    }

    private double placementScore(Position3d position, Size3d size) {
        double score = position.z() * 2.0
            + position.y() * 0.4
            + position.x() * 0.7
            + accessBlockingPenalty(position, size)
            - leftBottomFillScore(position, size) * 0.003;

        int layer = layerOf(position, size);
        if (layer == 2) score += container.depth() * 0.08;
        if (layer > 2)  score += (layer - 2) * container.height() * 20.0;

        return score;
    }

    private double accessBlockingPenalty(Position3d position, Size3d size) {
        if (position.y() > 0 || position.z() == 0) return 0.0;
        double frontRatio = (double) position.z() / container.depth();
        return size.height() * frontRatio * 1.6;
    }

    private int leftBottomFillScore(Position3d position, Size3d size) {
        int score = 0;
        if (position.x() == 0) score += size.depth();
        if (position.z() == 0) score += size.width();
        if (position.y() == 0) score += size.width() * size.depth();

        for (PlacedBox placedBox : placedBoxes) {
            Position3d otherPosition = placedBox.finalPosition();
            Size3d otherSize = placedBox.size();

            if (position.y() == otherPosition.y()) {
                int overlapX = Math.max(0,
                    Math.min(position.x() + size.width(),  otherPosition.x() + otherSize.width())
                        - Math.max(position.x(),                 otherPosition.x()));
                int overlapZ = Math.max(0,
                    Math.min(position.z() + size.depth(),  otherPosition.z() + otherSize.depth())
                        - Math.max(position.z(),                 otherPosition.z()));

                boolean touchesOnX = position.x() + size.width() == otherPosition.x()
                    || otherPosition.x() + otherSize.width() == position.x();
                boolean touchesOnZ = position.z() + size.depth() == otherPosition.z()
                    || otherPosition.z() + otherSize.depth() == position.z();

                if (touchesOnX) score += overlapZ;
                if (touchesOnZ) score += overlapX;
            }

            if (position.y() > 0
                && otherPosition.y() + otherSize.height() == position.y()) {
                score += (int) Math.round(supportArea(placedBox, position, size));
            }
        }
        return score;
    }

    private int layerOf(Position3d position, Size3d size) {
        if (position.y() == 0) return 1;
        return placedBoxes.stream()
            .filter(placedBox ->
                placedBox.finalPosition().y() + placedBox.size().height() == position.y())
            .filter(placedBox -> supportArea(placedBox, position, size) > 0)
            .mapToInt(PlacedBox::layer)
            .max()
            .orElse(1) + 1;
    }

    private boolean overlaps(Position3d aPosition, Size3d aSize,
                             Position3d bPosition, Size3d bSize) {
        boolean separatedByX = aPosition.x() + aSize.width()  <= bPosition.x()
            || bPosition.x() + bSize.width()  <= aPosition.x();
        boolean separatedByY = aPosition.y() + aSize.height() <= bPosition.y()
            || bPosition.y() + bSize.height() <= aPosition.y();
        boolean separatedByZ = aPosition.z() + aSize.depth()  <= bPosition.z()
            || bPosition.z() + bSize.depth()  <= aPosition.z();
        return !(separatedByX || separatedByY || separatedByZ);
    }

    private ContainerSnapshot snapshot() {
        synchronized (lock) {
            return new ContainerSnapshot(
                container.width(), container.height(), container.depth(),
                List.copyOf(placedBoxes));
        }
    }

    private void publish(WarehouseEvent event) {
        messagingTemplate.convertAndSend(TOPIC, event);
    }

    // ── Records ──────────────────────────────────────────────────────────────

    public record WarehouseScenarioRequest(ContainerSpace container, List<BoxPlan> boxes) {

        WarehouseScenarioRequest normalized() {
            ContainerSpace normalizedContainer = defaultContainer();
            List<BoxPlan> normalizedBoxes = boxes == null || boxes.isEmpty()
                ? defaultBoxes()
                : boxes.stream().map(BoxPlan::normalized).toList();
            return new WarehouseScenarioRequest(normalizedContainer, normalizedBoxes);
        }

        static WarehouseScenarioRequest defaultScenario() {
            return new WarehouseScenarioRequest(defaultContainer(), defaultBoxes());
        }

        private static ContainerSpace defaultContainer() {
            return new ContainerSpace(
                DEFAULT_CONTAINER_WIDTH, DEFAULT_CONTAINER_HEIGHT, DEFAULT_CONTAINER_DEPTH);
        }

        private static List<BoxPlan> defaultBoxes() {
            return List.of(
                new BoxPlan("A", new Size3d(110, 45, 95),  new Position3d(0, 0, 0),   "LONG", "개봉1동", CONVEYOR_TRAVEL_MILLIS),
                new BoxPlan("B", new Size3d(100, 50, 66),  new Position3d(0, 45, 0),  "LONG", "고척1동", CONVEYOR_TRAVEL_MILLIS),
                new BoxPlan("C", new Size3d(135, 75, 90),  new Position3d(110, 0, 0), "LONG", "구로1동", CONVEYOR_TRAVEL_MILLIS)
            );
        }
    }

    public record ContainerSpace(int width, int height, int depth) {
        ContainerSpace normalized() {
            return new ContainerSpace(
                clamp(width, 100, 2_000),
                clamp(height, 100, 2_000),
                clamp(depth, 100, 2_000));
        }
    }

    public record Size3d(int width, int height, int depth) {
        Size3d normalized() {
            return new Size3d(
                clamp(width, 1, 2_000),
                clamp(height, 1, 2_000),
                clamp(depth, 1, 2_000));
        }
    }

    public record Position3d(int x, int y, int z) {
        Position3d normalized() {
            return new Position3d(Math.max(0, x), Math.max(0, y), Math.max(0, z));
        }
    }

    public record BoxPlan(
        String id, Size3d size, Position3d desiredPosition,
        String conveyor, String destination, long travelMillis
    ) {
        BoxPlan normalized() {
            String normalizedId = id == null || id.isBlank() ? "BOX" : id.trim().toUpperCase();
            Size3d normalizedSize = size == null ? new Size3d(2, 2, 2) : size.normalized();
            Position3d normalizedPosition = desiredPosition == null
                ? new Position3d(0, 0, 0) : desiredPosition.normalized();
            String normalizedDestination = Destination.from(destination).label();
            return new BoxPlan(normalizedId, normalizedSize, normalizedPosition,
                "LONG", normalizedDestination, CONVEYOR_TRAVEL_MILLIS);
        }
    }

    public record PlacedBox(
        String id, Size3d size, Position3d desiredPosition, Position3d finalPosition,
        String conveyor, String destination, int layer, LocalDateTime arrivedAt
    ) {}

    public record ContainerSnapshot(int width, int height, int depth, List<PlacedBox> placedBoxes) {}

    public record WarehouseEvent(
        String type, String message, BoxPlan box, PlacedBox placedBox,
        boolean relocated, ContainerSnapshot container, LocalDateTime serverTime
    ) {
        static WarehouseEvent info(String type, String message, ContainerSnapshot container) {
            return new WarehouseEvent(type, message, null, null, false, container, LocalDateTime.now());
        }
        static WarehouseEvent box(String type, String message, BoxPlan box,
                                  PlacedBox placedBox, boolean relocated, ContainerSnapshot container) {
            return new WarehouseEvent(type, message, box, placedBox, relocated, container, LocalDateTime.now());
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private enum Destination {
        GOCHEOK("고척1동", 1),
        GURO("구로1동", 2),
        GAEBONG("개봉1동", 3);

        private final String label;
        private final int distanceRank;

        Destination(String label, int distanceRank) {
            this.label = label;
            this.distanceRank = distanceRank;
        }

        String label() { return label; }
        int distanceRank() { return distanceRank; }

        static Destination from(String value) {
            if (value == null || value.isBlank()) return GURO;
            String normalized = value.trim();
            for (Destination d : values()) {
                if (d.label.equals(normalized) || d.name().equalsIgnoreCase(normalized)) return d;
            }
            return GURO;
        }
    }
}