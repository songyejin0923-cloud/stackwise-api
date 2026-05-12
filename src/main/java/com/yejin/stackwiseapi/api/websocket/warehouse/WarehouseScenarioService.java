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
    private static final int CONTAINER_WIDTH = 12;
    private static final int CONTAINER_DEPTH = 8;

    private final SimpMessagingTemplate messagingTemplate;
    private final Object lock = new Object();
    private final List<PlacedBox> placedBoxes = new ArrayList<>();
    private long runId = 0;

    public void startScenario() {
        long currentRunId;
        synchronized (lock) {
            runId++;
            currentRunId = runId;
            placedBoxes.clear();
        }

        publish(WarehouseEvent.info(
            "SCENARIO_STARTED",
            "X는 긴 컨베이어, Y는 짧은 컨베이어에 올라갑니다. 둘 다 원래 희망 위치는 (0,0,0)입니다.",
            snapshot()
        ));

        BoxPlan xBox = new BoxPlan("X", new Size3d(4, 3, 3), new Position3d(0, 0, 0), "LONG", 4_500L);
        BoxPlan yBox = new BoxPlan("Y", new Size3d(3, 2, 3), new Position3d(0, 0, 0), "SHORT", 2_000L);

        dispatch(currentRunId, xBox);
        dispatch(currentRunId, yBox);
    }

    public void reset() {
        synchronized (lock) {
            runId++;
            placedBoxes.clear();
        }
        publish(WarehouseEvent.info("RESET", "컨테이너 배치를 초기화했습니다.", snapshot()));
    }

    private void dispatch(long currentRunId, BoxPlan box) {
        publish(WarehouseEvent.box(
            "BOX_DISPATCHED",
            box.id() + " 박스가 " + box.conveyor() + " 컨베이어에 올라갔습니다.",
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
                LocalDateTime.now()
            );
            placedBoxes.add(placedBox);
            placedBoxes.sort(Comparator.comparing(PlacedBox::arrivedAt));
        }

        String message = relocated
            ? box.id() + " 박스의 희망 위치가 이미 점유되어 충돌하지 않는 위치로 재배치했습니다."
            : box.id() + " 박스를 희망 위치에 배치했습니다.";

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
        List<Position3d> candidates = new ArrayList<>();
        for (int z = 0; z <= CONTAINER_DEPTH - box.size().depth(); z++) {
            for (int x = 0; x <= CONTAINER_WIDTH - box.size().width(); x++) {
                candidates.add(new Position3d(x, 0, z));
            }
        }
        candidates.sort(Comparator
            .comparingInt((Position3d position) -> distance(position, box.desiredPosition()))
            .thenComparingInt(Position3d::z)
            .thenComparingInt(Position3d::x));

        return candidates.stream()
            .filter(candidate -> placedBoxes.stream()
                .noneMatch(placedBox -> overlaps(candidate, box.size(), placedBox.finalPosition(), placedBox.size())))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("컨테이너에 박스를 배치할 공간이 없습니다."));
    }

    private int distance(Position3d left, Position3d right) {
        return Math.abs(left.x() - right.x()) + Math.abs(left.y() - right.y()) + Math.abs(left.z() - right.z());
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
            return new ContainerSnapshot(CONTAINER_WIDTH, CONTAINER_DEPTH, List.copyOf(placedBoxes));
        }
    }

    private void publish(WarehouseEvent event) {
        messagingTemplate.convertAndSend(TOPIC, event);
    }

    public record Size3d(int width, int height, int depth) {
    }

    public record Position3d(int x, int y, int z) {
    }

    public record BoxPlan(
        String id,
        Size3d size,
        Position3d desiredPosition,
        String conveyor,
        long travelMillis
    ) {
    }

    public record PlacedBox(
        String id,
        Size3d size,
        Position3d desiredPosition,
        Position3d finalPosition,
        String conveyor,
        LocalDateTime arrivedAt
    ) {
    }

    public record ContainerSnapshot(int width, int depth, List<PlacedBox> placedBoxes) {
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
}
