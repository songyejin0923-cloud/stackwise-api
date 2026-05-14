package com.yejin.stackwiseapi.api.websocket.warehouse;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WarehouseScenarioService {

    private static final String TOPIC = "/topic/warehouse";
    private static final int DEFAULT_CONTAINER_WIDTH = 12;
    private static final int DEFAULT_CONTAINER_HEIGHT = 6;
    private static final int DEFAULT_CONTAINER_DEPTH = 8;

    private final SimpMessagingTemplate messagingTemplate;
    private final Object lock = new Object();
    private final List<PlacedBox> placedBoxes = new ArrayList<>();
    private ContainerSpace container = new ContainerSpace(
        DEFAULT_CONTAINER_WIDTH,
        DEFAULT_CONTAINER_HEIGHT,
        DEFAULT_CONTAINER_DEPTH
    );
    private long runId = 0;

    public void startScenario(WarehouseScenarioRequest request) {
        WarehouseScenarioRequest scenarioRequest = request == null ? WarehouseScenarioRequest.defaultScenario() : request.normalized();
        long currentRunId;
        synchronized (lock) {
            runId++;
            currentRunId = runId;
            container = scenarioRequest.container();
            placedBoxes.clear();
        }

        publish(WarehouseEvent.info(
            "SCENARIO_STARTED",
            "Scenario started. The server will place boxes by checking width, height, depth, and stacked layers.",
            snapshot()
        ));

        for (BoxPlan box : scenarioRequest.boxes()) {
            dispatch(currentRunId, box);
        }
    }

    public void reset() {
        synchronized (lock) {
            runId++;
            placedBoxes.clear();
        }
        publish(WarehouseEvent.info("RESET", "Container placement was reset.", snapshot()));
    }

    private void dispatch(long currentRunId, BoxPlan box) {
        publish(WarehouseEvent.box(
            "BOX_DISPATCHED",
            box.id() + " box entered the " + box.conveyor() + " conveyor.",
            box,
            null,
            false,
            snapshot()
        ));

        Thread.startVirtualThread(() -> {
            try {
                Thread.sleep(box.travelMillis());
                if (!isCurrentRun(currentRunId)) {
                    return;
                }
                arrive(box);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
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
                layerOf(finalPosition),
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
            message,
            box,
            placedBox,
            relocated,
            snapshot()
        ));
    }

    private Position3d findAvailablePosition(BoxPlan box) {
        validateBoxFits(box);

        List<Position3d> candidates = candidatePositions(box.size());
        candidates.sort(Comparator
            .comparingInt((Position3d position) -> distance(position, box.desiredPosition()))
            .thenComparingInt(Position3d::y)
            .thenComparingInt(Position3d::z)
            .thenComparingInt(Position3d::x));

        return candidates.stream()
            .filter(candidate -> isSupported(candidate, box.size()))
            .filter(candidate -> placedBoxes.stream()
                .noneMatch(placedBox -> overlaps(candidate, box.size(), placedBox.finalPosition(), placedBox.size())))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No available container space for " + box.id() + " box."));
    }

    private void validateBoxFits(BoxPlan box) {
        Size3d size = box.size();
        if (size.width() > container.width() || size.height() > container.height() || size.depth() > container.depth()) {
            throw new IllegalStateException(box.id() + " box is bigger than the container.");
        }
    }

    private List<Position3d> candidatePositions(Size3d size) {
        List<Integer> yCandidates = new ArrayList<>();
        yCandidates.add(0);
        for (PlacedBox placedBox : placedBoxes) {
            int top = placedBox.finalPosition().y() + placedBox.size().height();
            if (top <= container.height() - size.height() && !yCandidates.contains(top)) {
                yCandidates.add(top);
            }
        }

        List<Position3d> candidates = new ArrayList<>();
        for (int y : yCandidates) {
            for (int z = 0; z <= container.depth() - size.depth(); z++) {
                for (int x = 0; x <= container.width() - size.width(); x++) {
                    candidates.add(new Position3d(x, y, z));
                }
            }
        }
        return candidates;
    }

    private boolean isSupported(Position3d position, Size3d size) {
        if (position.y() == 0) {
            return true;
        }

        return placedBoxes.stream()
            .filter(placedBox -> placedBox.finalPosition().y() + placedBox.size().height() == position.y())
            .anyMatch(placedBox -> containsFootprint(placedBox.finalPosition(), placedBox.size(), position, size));
    }

    private boolean containsFootprint(Position3d basePosition, Size3d baseSize, Position3d targetPosition, Size3d targetSize) {
        boolean containsX = basePosition.x() <= targetPosition.x()
            && targetPosition.x() + targetSize.width() <= basePosition.x() + baseSize.width();
        boolean containsZ = basePosition.z() <= targetPosition.z()
            && targetPosition.z() + targetSize.depth() <= basePosition.z() + baseSize.depth();
        return containsX && containsZ;
    }

    private int distance(Position3d left, Position3d right) {
        return Math.abs(left.x() - right.x()) + Math.abs(left.y() - right.y()) + Math.abs(left.z() - right.z());
    }

    private int layerOf(Position3d position) {
        return placedBoxes.stream()
            .mapToInt(placedBox -> placedBox.finalPosition().y())
            .filter(y -> y < position.y())
            .distinct()
            .toArray()
            .length + 1;
    }

    private boolean overlaps(Position3d aPosition, Size3d aSize, Position3d bPosition, Size3d bSize) {
        boolean separatedByX = aPosition.x() + aSize.width() <= bPosition.x()
            || bPosition.x() + bSize.width() <= aPosition.x();
        boolean separatedByY = aPosition.y() + aSize.height() <= bPosition.y()
            || bPosition.y() + bSize.height() <= aPosition.y();
        boolean separatedByZ = aPosition.z() + aSize.depth() <= bPosition.z()
            || bPosition.z() + bSize.depth() <= aPosition.z();
        return !(separatedByX || separatedByY || separatedByZ);
    }

    private ContainerSnapshot snapshot() {
        synchronized (lock) {
            return new ContainerSnapshot(container.width(), container.height(), container.depth(), List.copyOf(placedBoxes));
        }
    }

    private void publish(WarehouseEvent event) {
        messagingTemplate.convertAndSend(TOPIC, event);
    }

    public record WarehouseScenarioRequest(ContainerSpace container, List<BoxPlan> boxes) {

        WarehouseScenarioRequest normalized() {
            ContainerSpace normalizedContainer = container == null
                ? new ContainerSpace(DEFAULT_CONTAINER_WIDTH, DEFAULT_CONTAINER_HEIGHT, DEFAULT_CONTAINER_DEPTH)
                : container.normalized();
            List<BoxPlan> normalizedBoxes = boxes == null || boxes.isEmpty()
                ? defaultBoxes()
                : boxes.stream().map(BoxPlan::normalized).toList();
            return new WarehouseScenarioRequest(normalizedContainer, normalizedBoxes);
        }

        static WarehouseScenarioRequest defaultScenario() {
            return new WarehouseScenarioRequest(
                new ContainerSpace(DEFAULT_CONTAINER_WIDTH, DEFAULT_CONTAINER_HEIGHT, DEFAULT_CONTAINER_DEPTH),
                defaultBoxes()
            );
        }

        private static List<BoxPlan> defaultBoxes() {
            return List.of(
                new BoxPlan("A", new Size3d(4, 2, 3), new Position3d(0, 0, 0), "LONG", 1_800L),
                new BoxPlan("B", new Size3d(4, 2, 3), new Position3d(0, 2, 0), "LONG", 2_800L),
                new BoxPlan("C", new Size3d(3, 2, 2), new Position3d(4, 0, 0), "LONG", 3_800L)
            );
        }
    }

    public record ContainerSpace(int width, int height, int depth) {

        ContainerSpace normalized() {
            return new ContainerSpace(
                clamp(width, 4, 30),
                clamp(height, 2, 20),
                clamp(depth, 4, 30)
            );
        }
    }

    public record Size3d(int width, int height, int depth) {

        Size3d normalized() {
            return new Size3d(
                clamp(width, 1, 30),
                clamp(height, 1, 20),
                clamp(depth, 1, 30)
            );
        }
    }

    public record Position3d(int x, int y, int z) {

        Position3d normalized() {
            return new Position3d(Math.max(0, x), Math.max(0, y), Math.max(0, z));
        }
    }

    public record BoxPlan(
        String id,
        Size3d size,
        Position3d desiredPosition,
        String conveyor,
        long travelMillis
    ) {

        BoxPlan normalized() {
            String normalizedId = id == null || id.isBlank() ? "BOX" : id.trim().toUpperCase();
            Size3d normalizedSize = size == null ? new Size3d(2, 2, 2) : size.normalized();
            Position3d normalizedPosition = desiredPosition == null ? new Position3d(0, 0, 0) : desiredPosition.normalized();
            long normalizedTravelMillis = Math.max(300L, Math.min(travelMillis, 30_000L));
            return new BoxPlan(normalizedId, normalizedSize, normalizedPosition, "LONG", normalizedTravelMillis);
        }
    }

    public record PlacedBox(
        String id,
        Size3d size,
        Position3d desiredPosition,
        Position3d finalPosition,
        String conveyor,
        int layer,
        LocalDateTime arrivedAt
    ) {
    }

    public record ContainerSnapshot(int width, int height, int depth, List<PlacedBox> placedBoxes) {
    }

    public record WarehouseEvent(
        String type,
        String message,
        BoxPlan box,
        PlacedBox placedBox,
        boolean relocated,
        ContainerSnapshot container,
        LocalDateTime serverTime
    ) {

        static WarehouseEvent info(String type, String message, ContainerSnapshot container) {
            return new WarehouseEvent(type, message, null, null, false, container, LocalDateTime.now());
        }

        static WarehouseEvent box(
            String type,
            String message,
            BoxPlan box,
            PlacedBox placedBox,
            boolean relocated,
            ContainerSnapshot container
        ) {
            return new WarehouseEvent(type, message, box, placedBox, relocated, container, LocalDateTime.now());
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }
}
