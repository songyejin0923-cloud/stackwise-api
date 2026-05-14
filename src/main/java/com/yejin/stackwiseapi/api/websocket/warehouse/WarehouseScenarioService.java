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
    private static final double SUPPORT_THRESHOLD = 0.6;
    private static final double HEIGHT_WEIGHT = 250.0;
    private static final double DEPTH_WEIGHT = 100.0;
    private static final double WIDTH_WEIGHT = 1.0;
    private static final double ROUTE_WEIGHT = 0.1;
    private static final double CONTACT_WEIGHT = -12.0;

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

        List<BoxPlan> boxes = scenarioRequest.boxes().stream()
            .sorted(Comparator
                .comparingInt((BoxPlan box) -> Destination.from(box.destination()).distanceRank())
                .reversed()
                .thenComparing(BoxPlan::id))
            .toList();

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

    private void dispatch(long currentRunId, BoxPlan box, long dispatchDelayMillis) {
        Thread.startVirtualThread(() -> {
            try {
                Thread.sleep(dispatchDelayMillis);
                if (!isCurrentRun(currentRunId)) {
                    return;
                }
                publish(WarehouseEvent.box(
                    "BOX_DISPATCHED",
                    box.id() + " box for " + box.destination() + " entered the " + box.conveyor() + " conveyor.",
                    box,
                    null,
                    false,
                    snapshot()
                ));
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
                box.destination(),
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
        return candidates.stream()
            .map(candidate -> evaluate(candidate, box))
            .filter(PositionEvaluation::placeable)
            .min(Comparator
                .comparingDouble(PositionEvaluation::score)
                .thenComparingInt(evaluation -> evaluation.position().y())
                .thenComparingInt(evaluation -> evaluation.position().z())
                .thenComparingInt(evaluation -> evaluation.position().x()))
            .map(PositionEvaluation::position)
            .orElseThrow(() -> new IllegalStateException("No available container space for " + box.id() + " box."));
    }

    private void validateBoxFits(BoxPlan box) {
        Size3d size = box.size();
        if (size.width() > container.width() || size.height() > container.height() || size.depth() > container.depth()) {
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
            int right = placedBox.finalPosition().x() + placedBox.size().width();
            int top = placedBox.finalPosition().y() + placedBox.size().height();
            int back = placedBox.finalPosition().z() + placedBox.size().depth();

            if (x <= container.width() - size.width()) {
                xCandidates.add(x);
            }
            if (right <= container.width() - size.width()) {
                xCandidates.add(right);
            }
            if (y <= container.height() - size.height()) {
                yCandidates.add(y);
            }
            if (top <= container.height() - size.height()) {
                yCandidates.add(top);
            }
            if (z <= container.depth() - size.depth()) {
                zCandidates.add(z);
            }
            if (back <= container.depth() - size.depth()) {
                zCandidates.add(back);
            }
        }

        Set<Position3d> candidates = new LinkedHashSet<>();
        for (int y : yCandidates) {
            for (int z : zCandidates) {
                for (int x : xCandidates) {
                    candidates.add(new Position3d(x, y, z));
                }
            }
        }

        return new ArrayList<>(candidates);
    }

    private PositionEvaluation evaluate(Position3d position, BoxPlan box) {
        Size3d size = box.size();
        if (!inside(position, size)) {
            return PositionEvaluation.rejected(position);
        }

        boolean collision = placedBoxes.stream()
            .anyMatch(placedBox -> overlaps(position, size, placedBox.finalPosition(), placedBox.size()));
        if (collision) {
            return PositionEvaluation.rejected(position);
        }

        double supportRatio = supportRatio(position, size);
        if (supportRatio < SUPPORT_THRESHOLD) {
            return PositionEvaluation.rejected(position, supportRatio);
        }

        return PositionEvaluation.accepted(position, supportRatio, score(position, box));
    }

    private boolean inside(Position3d position, Size3d size) {
        return position.x() >= 0
            && position.y() >= 0
            && position.z() >= 0
            && position.x() + size.width() <= container.width()
            && position.y() + size.height() <= container.height()
            && position.z() + size.depth() <= container.depth();
    }

    private double supportRatio(Position3d position, Size3d size) {
        if (position.y() == 0) {
            return 1.0;
        }

        double supportedArea = placedBoxes.stream()
            .filter(placedBox -> placedBox.finalPosition().y() + placedBox.size().height() == position.y())
            .mapToDouble(placedBox -> supportArea(placedBox, position, size))
            .sum();

        double bottomArea = (double) size.width() * size.depth();
        return Math.min(1.0, supportedArea / bottomArea);
    }

    private double supportArea(PlacedBox placedBox, Position3d position, Size3d size) {
        Position3d basePosition = placedBox.finalPosition();
        Size3d baseSize = placedBox.size();
        int overlapX = Math.max(0,
            Math.min(position.x() + size.width(), basePosition.x() + baseSize.width())
                - Math.max(position.x(), basePosition.x()));
        int overlapZ = Math.max(0,
            Math.min(position.z() + size.depth(), basePosition.z() + baseSize.depth())
                - Math.max(position.z(), basePosition.z()));
        return (double) overlapX * overlapZ;
    }

    private double score(Position3d position, BoxPlan box) {
        return HEIGHT_WEIGHT * position.y()
            + DEPTH_WEIGHT * position.z()
            + WIDTH_WEIGHT * position.x()
            + ROUTE_WEIGHT * routePenalty(position, box)
            + CONTACT_WEIGHT * contactScore(position, box.size());
    }

    private double routePenalty(Position3d position, BoxPlan box) {
        Destination destination = Destination.from(box.destination());
        int availableDepth = Math.max(0, container.depth() - box.size().depth());
        double preferredZ = switch (destination) {
            case GOCHEOK -> availableDepth;
            case GURO -> availableDepth / 2.0;
            case GAEBONG -> 0.0;
        };
        return Math.abs(preferredZ - position.z());
    }

    private double contactScore(Position3d position, Size3d size) {
        double score = 0.0;

        if (position.x() == 0 || position.x() + size.width() == container.width()) {
            score += size.depth();
        }
        if (position.z() == 0 || position.z() + size.depth() == container.depth()) {
            score += size.width();
        }

        for (PlacedBox placedBox : placedBoxes) {
            Position3d otherPosition = placedBox.finalPosition();
            Size3d otherSize = placedBox.size();
            boolean sameLayer = position.y() == otherPosition.y()
                && size.height() == otherSize.height();

            if (!sameLayer) {
                continue;
            }

            int overlapX = Math.max(0,
                Math.min(position.x() + size.width(), otherPosition.x() + otherSize.width())
                    - Math.max(position.x(), otherPosition.x()));
            int overlapZ = Math.max(0,
                Math.min(position.z() + size.depth(), otherPosition.z() + otherSize.depth())
                    - Math.max(position.z(), otherPosition.z()));

            boolean touchesOnX = position.x() + size.width() == otherPosition.x()
                || otherPosition.x() + otherSize.width() == position.x();
            boolean touchesOnZ = position.z() + size.depth() == otherPosition.z()
                || otherPosition.z() + otherSize.depth() == position.z();

            if (touchesOnX) {
                score += overlapZ;
            }
            if (touchesOnZ) {
                score += overlapX;
            }
        }

        return score;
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
            ContainerSpace normalizedContainer = defaultContainer();
            List<BoxPlan> normalizedBoxes = boxes == null || boxes.isEmpty()
                ? defaultBoxes()
                : boxes.stream().map(BoxPlan::normalized).toList();
            return new WarehouseScenarioRequest(normalizedContainer, normalizedBoxes);
        }

        static WarehouseScenarioRequest defaultScenario() {
            return new WarehouseScenarioRequest(
                defaultContainer(),
                defaultBoxes()
            );
        }

        private static ContainerSpace defaultContainer() {
            return new ContainerSpace(DEFAULT_CONTAINER_WIDTH, DEFAULT_CONTAINER_HEIGHT, DEFAULT_CONTAINER_DEPTH);
        }

        private static List<BoxPlan> defaultBoxes() {
            return List.of(
                new BoxPlan("A", new Size3d(110, 45, 95), new Position3d(0, 0, 0), "LONG", "개봉1동", CONVEYOR_TRAVEL_MILLIS),
                new BoxPlan("B", new Size3d(100, 50, 66), new Position3d(0, 45, 0), "LONG", "고척1동", CONVEYOR_TRAVEL_MILLIS),
                new BoxPlan("C", new Size3d(135, 75, 90), new Position3d(110, 0, 0), "LONG", "구로1동", CONVEYOR_TRAVEL_MILLIS)
            );
        }
    }

    public record ContainerSpace(int width, int height, int depth) {

        ContainerSpace normalized() {
            return new ContainerSpace(
                clamp(width, 100, 2_000),
                clamp(height, 100, 2_000),
                clamp(depth, 100, 2_000)
            );
        }
    }

    public record Size3d(int width, int height, int depth) {

        Size3d normalized() {
            return new Size3d(
                clamp(width, 1, 2_000),
                clamp(height, 1, 2_000),
                clamp(depth, 1, 2_000)
            );
        }
    }

    public record Position3d(int x, int y, int z) {

        Position3d normalized() {
            return new Position3d(Math.max(0, x), Math.max(0, y), Math.max(0, z));
        }
    }

    private record PositionEvaluation(
        Position3d position,
        double supportRatio,
        double score,
        boolean placeable
    ) {

        static PositionEvaluation accepted(Position3d position, double supportRatio, double score) {
            return new PositionEvaluation(position, supportRatio, score, true);
        }

        static PositionEvaluation rejected(Position3d position) {
            return new PositionEvaluation(position, 0.0, Double.MAX_VALUE, false);
        }

        static PositionEvaluation rejected(Position3d position, double supportRatio) {
            return new PositionEvaluation(position, supportRatio, Double.MAX_VALUE, false);
        }
    }

    public record BoxPlan(
        String id,
        Size3d size,
        Position3d desiredPosition,
        String conveyor,
        String destination,
        long travelMillis
    ) {

        BoxPlan normalized() {
            String normalizedId = id == null || id.isBlank() ? "BOX" : id.trim().toUpperCase();
            Size3d normalizedSize = size == null ? new Size3d(2, 2, 2) : size.normalized();
            Position3d normalizedPosition = desiredPosition == null ? new Position3d(0, 0, 0) : desiredPosition.normalized();
            String normalizedDestination = Destination.from(destination).label();
            return new BoxPlan(normalizedId, normalizedSize, normalizedPosition, "LONG", normalizedDestination, CONVEYOR_TRAVEL_MILLIS);
        }
    }

    public record PlacedBox(
        String id,
        Size3d size,
        Position3d desiredPosition,
        Position3d finalPosition,
        String conveyor,
        String destination,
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

        String label() {
            return label;
        }

        int distanceRank() {
            return distanceRank;
        }

        static Destination from(String value) {
            if (value == null || value.isBlank()) {
                return GURO;
            }
            String normalized = value.trim();
            for (Destination destination : values()) {
                if (destination.label.equals(normalized) || destination.name().equalsIgnoreCase(normalized)) {
                    return destination;
                }
            }
            return GURO;
        }
    }
}
