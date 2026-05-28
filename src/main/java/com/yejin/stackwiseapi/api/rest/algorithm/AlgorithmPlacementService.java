
package com.yejin.stackwiseapi.api.rest.algorithm;

import com.yejin.stackwiseapi.api.rest.algorithm.dto.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AlgorithmPlacementService {

    private static final String REQUEST_SCHEMA = "mca.algorithm.scenario.v1";
    private static final String RESPONSE_SCHEMA = "mca.algorithm.result.v1";
    private static final double MIN_SUPPORT_RATIO = 0.6;

    private static final double HEAVY_VOLUME_THRESHOLD = 0.08;
    private static final double MEDIUM_VOLUME_THRESHOLD = 0.03;

    public AlgorithmResultResponse place(AlgorithmScenarioRequest request) {
        validateRequest(request);

        Container3d container = toContainer(request.container());

        List<BoxModel> boxes = request.boxes().stream()
            .map(this::toBoxModel)
            .collect(Collectors.toList());

        List<BoxModel> sorted = new ArrayList<>(boxes);
        sorted.sort(
            Comparator
                .comparing((BoxModel b) -> gradeOf(b).ordinal())
                .thenComparing((BoxModel b) -> -volumeOf(b))
                .thenComparing(b -> destinationRank(b.destination()))
                .thenComparing(BoxModel::boxId)
        );

        List<PlacedBoxModel> placed = new ArrayList<>();

        try {
            int sequence = 1;
            for (BoxModel box : sorted) {
                Position3d pos = findAvailablePosition(box, container, placed);
                placed.add(new PlacedBoxModel(
                    box.boxId(),
                    sequence++,
                    pos,
                    new RotationDto(0.0, 0.0, 0.0),
                    box
                ));
            }
        } catch (NoSpaceException e) {
            return new AlgorithmResultResponse(
                RESPONSE_SCHEMA,
                request.scenarioId(),
                request.batchId(),
                false,
                AlgorithmErrorCode.NO_SPACE.name(),
                "No available placement for one or more boxes",
                false,
                Collections.emptyList()
            );
        }

        List<AlgorithmPlacementResponse> placements = placed.stream()
            .sorted(Comparator.comparingInt(PlacedBoxModel::sequence))
            .map(p -> new AlgorithmPlacementResponse(
                p.boxId(),
                p.sequence(),
                new PositionDto(p.position().x(), p.position().y(), p.position().z()),
                p.rotation()
            ))
            .toList();

        return new AlgorithmResultResponse(
            RESPONSE_SCHEMA,
            request.scenarioId(),
            request.batchId(),
            true,
            null,
            null,
            null,
            placements
        );
    }

    private void validateRequest(AlgorithmScenarioRequest request) {
        if (request == null) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_REQUEST,
                "Request body is required",
                null,
                null
            );
        }

        if (!REQUEST_SCHEMA.equals(request.schema())) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_SCHEMA,
                "schema must be " + REQUEST_SCHEMA,
                request.scenarioId(),
                request.batchId()
            );
        }

        if (isBlank(request.scenarioId()) || isBlank(request.batchId())) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_REQUEST,
                "scenarioId and batchId are required",
                request.scenarioId(),
                request.batchId()
            );
        }

        if (request.container() == null || request.container().sizeM() == null) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_CONTAINER,
                "container.sizeM is required",
                request.scenarioId(),
                request.batchId()
            );
        }

        if (!"left-bottom-inner".equalsIgnoreCase(request.container().origin())) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_CONTAINER,
                "container.origin must be left-bottom-inner",
                request.scenarioId(),
                request.batchId()
            );
        }

        validatePositive(request.container().sizeM().w(), "container.sizeM.w", request);
        validatePositive(request.container().sizeM().h(), "container.sizeM.h", request);
        validatePositive(request.container().sizeM().d(), "container.sizeM.d", request);

        if (request.boxes() == null || request.boxes().isEmpty()) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_BOX,
                "boxes must not be empty",
                request.scenarioId(),
                request.batchId()
            );
        }

        Set<String> boxIds = new HashSet<>();
        for (AlgorithmBoxDto box : request.boxes()) {
            if (box == null) {
                throw new AlgorithmBadRequestException(
                    AlgorithmErrorCode.INVALID_BOX,
                    "box item must not be null",
                    request.scenarioId(),
                    request.batchId()
                );
            }
            if (isBlank(box.boxId())) {
                throw new AlgorithmBadRequestException(
                    AlgorithmErrorCode.INVALID_BOX,
                    "boxId is required",
                    request.scenarioId(),
                    request.batchId()
                );
            }
            if (!boxIds.add(box.boxId())) {
                throw new AlgorithmBadRequestException(
                    AlgorithmErrorCode.INVALID_BOX,
                    "duplicated boxId: " + box.boxId(),
                    request.scenarioId(),
                    request.batchId()
                );
            }
            if (box.sizeM() == null) {
                throw new AlgorithmBadRequestException(
                    AlgorithmErrorCode.INVALID_BOX,
                    "sizeM is required for boxId=" + box.boxId(),
                    request.scenarioId(),
                    request.batchId()
                );
            }
            validatePositive(box.sizeM().w(), "boxes[].sizeM.w", request);
            validatePositive(box.sizeM().h(), "boxes[].sizeM.h", request);
            validatePositive(box.sizeM().d(), "boxes[].sizeM.d", request);
        }
    }

    private void validatePositive(Double value, String field, AlgorithmScenarioRequest request) {
        if (value == null || value <= 0) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_UNIT,
                field + " must be > 0",
                request.scenarioId(),
                request.batchId()
            );
        }
    }

    private Container3d toContainer(AlgorithmContainerDto dto) {
        return new Container3d(dto.sizeM().w(), dto.sizeM().h(), dto.sizeM().d());
    }

    private BoxModel toBoxModel(AlgorithmBoxDto dto) {
        return new BoxModel(
            dto.boxId(),
            dto.sourceOrderId(),
            dto.productId(),
            dto.productName(),
            dto.algorithmBoxType(),
            dto.sizeM().w(),
            dto.sizeM().h(),
            dto.sizeM().d(),
            dto.destination() == null ? null : dto.destination().label()
        );
    }

    private Position3d findAvailablePosition(BoxModel box, Container3d container, List<PlacedBoxModel> placed) {
        validateBoxFits(box, container);

        List<Position3d> candidates = candidatePositions(box, container, placed).stream()
            .filter(pos -> insideBounds(pos, box, container))
            .filter(pos -> !overlapsAny(pos, box, placed))
            .filter(pos -> isSupported(pos, box, placed))
            .toList();

        Grade grade = gradeOf(box);

        List<Position3d> filtered;
        if (grade == Grade.HEAVY || grade == Grade.MEDIUM) {
            List<Position3d> floorOnly = candidates.stream()
                .filter(pos -> pos.y() == 0.0)
                .toList();
            filtered = floorOnly.isEmpty() ? candidates : floorOnly;
        } else {
            filtered = candidates;
        }

        if (filtered.isEmpty()) {
            throw new NoSpaceException();
        }

        double zBias = destinationRank(box.destination()) <= 1 ? -0.3 : 0.3;

        return filtered.stream()
            .min(
                Comparator
                    .comparingDouble((Position3d pos) -> placementScore(pos, box, container, placed) + pos.z() * zBias)
                    .thenComparingDouble(Position3d::x)
                    .thenComparingDouble(Position3d::y)
                    .thenComparingDouble(Position3d::z)
            )
            .orElseThrow(NoSpaceException::new);
    }

    private void validateBoxFits(BoxModel box, Container3d container) {
        if (box.w() > container.w() || box.h() > container.h() || box.d() > container.d()) {
            throw new AlgorithmBadRequestException(
                AlgorithmErrorCode.INVALID_BOX,
                "box is bigger than container: " + box.boxId(),
                null,
                null
            );
        }
    }

    private List<Position3d> candidatePositions(BoxModel box, Container3d container, List<PlacedBoxModel> placed) {
        LinkedHashSet<Double> xs = new LinkedHashSet<>();
        LinkedHashSet<Double> ys = new LinkedHashSet<>();
        LinkedHashSet<Double> zs = new LinkedHashSet<>();

        xs.add(0.0);
        ys.add(0.0);
        zs.add(0.0);

        for (PlacedBoxModel p : placed) {
            xs.add(p.position().x());
            xs.add(p.position().x() + p.box().w());

            ys.add(p.position().y());
            ys.add(p.position().y() + p.box().h());

            zs.add(p.position().z());
            zs.add(p.position().z() + p.box().d());
        }

        List<Position3d> result = new ArrayList<>();
        for (Double y : ys) {
            for (Double z : zs) {
                for (Double x : xs) {
                    result.add(new Position3d(x, y, z));
                }
            }
        }
        return result;
    }

    private boolean insideBounds(Position3d pos, BoxModel box, Container3d c) {
        return pos.x() + box.w() <= c.w()
            && pos.y() + box.h() <= c.h()
            && pos.z() + box.d() <= c.d();
    }

    private boolean overlapsAny(Position3d pos, BoxModel box, List<PlacedBoxModel> placed) {
        return placed.stream().anyMatch(p -> overlaps(pos, box, p.position(), p.box()));
    }

    private boolean overlaps(Position3d aPos, BoxModel a, Position3d bPos, BoxModel b) {
        boolean separatedX = aPos.x() + a.w() <= bPos.x() || bPos.x() + b.w() <= aPos.x();
        boolean separatedY = aPos.y() + a.h() <= bPos.y() || bPos.y() + b.h() <= aPos.y();
        boolean separatedZ = aPos.z() + a.d() <= bPos.z() || bPos.z() + b.d() <= aPos.z();
        return !(separatedX || separatedY || separatedZ);
    }

    private boolean isSupported(Position3d pos, BoxModel box, List<PlacedBoxModel> placed) {
        if (pos.y() == 0.0) return true;

        double supportedArea = placed.stream()
            .filter(p -> nearlyEquals(p.position().y() + p.box().h(), pos.y()))
            .mapToDouble(p -> supportArea(p, pos, box))
            .sum();

        double bottomArea = box.w() * box.d();
        return bottomArea > 0 && (supportedArea / bottomArea) >= MIN_SUPPORT_RATIO;
    }

    private double supportArea(PlacedBoxModel base, Position3d pos, BoxModel box) {
        double overlapX = Math.max(0.0,
            Math.min(pos.x() + box.w(), base.position().x() + base.box().w())
                - Math.max(pos.x(), base.position().x()));

        double overlapZ = Math.max(0.0,
            Math.min(pos.z() + box.d(), base.position().z() + base.box().d())
                - Math.max(pos.z(), base.position().z()));

        return overlapX * overlapZ;
    }

    private double placementScore(Position3d pos, BoxModel box, Container3d container, List<PlacedBoxModel> placed) {
        double score = pos.z() * 0.57
            + pos.y() * 0.35
            + pos.x() * 0.48
            + accessBlockingPenalty(pos, box, container)
            - leftBottomFillScore(pos, box, placed) * 0.004;

        return score;
    }

    private double accessBlockingPenalty(Position3d pos, BoxModel box, Container3d container) {
        if (pos.y() > 0 || pos.z() == 0) return 0.0;
        double frontRatio = pos.z() / container.d();
        return box.h() * frontRatio * 1.6;
    }

    private int leftBottomFillScore(Position3d pos, BoxModel box, List<PlacedBoxModel> placed) {
        int score = 0;
        if (pos.x() == 0.0) score += (int)Math.round(box.d());
        if (pos.z() == 0.0) score += (int)Math.round(box.w());
        if (pos.y() == 0.0) score += (int)Math.round(box.w() * box.d());

        for (PlacedBoxModel p : placed) {
            if (nearlyEquals(pos.y(), p.position().y())) {
                double overlapX = Math.max(0.0,
                    Math.min(pos.x() + box.w(), p.position().x() + p.box().w())
                        - Math.max(pos.x(), p.position().x()));
                double overlapZ = Math.max(0.0,
                    Math.min(pos.z() + box.d(), p.position().z() + p.box().d())
                        - Math.max(pos.z(), p.position().z()));

                boolean touchesX = nearlyEquals(pos.x() + box.w(), p.position().x())
                    || nearlyEquals(p.position().x() + p.box().w(), pos.x());

                boolean touchesZ = nearlyEquals(pos.z() + box.d(), p.position().z())
                    || nearlyEquals(p.position().z() + p.box().d(), pos.z());

                if (touchesX) score += (int)Math.round(overlapZ);
                if (touchesZ) score += (int)Math.round(overlapX);
            }

            if (pos.y() > 0 && nearlyEquals(p.position().y() + p.box().h(), pos.y())) {
                score += (int)Math.round(supportArea(p, pos, box));
            }
        }
        return score;
    }

    private Grade gradeOf(BoxModel box) {
        if (box.algorithmBoxType() != null) {
            String t = box.algorithmBoxType().trim().toUpperCase(Locale.ROOT);
            if (t.contains("HEAVY")) return Grade.HEAVY;
            if (t.contains("MEDIUM")) return Grade.MEDIUM;
            if (t.contains("LIGHT")) return Grade.LIGHT;
        }

        double volume = volumeOf(box);
        if (volume >= HEAVY_VOLUME_THRESHOLD) return Grade.HEAVY;
        if (volume >= MEDIUM_VOLUME_THRESHOLD) return Grade.MEDIUM;
        return Grade.LIGHT;
    }

    private double volumeOf(BoxModel b) {
        return b.w() * b.h() * b.d();
    }

    private int destinationRank(String destinationLabel) {
        if (destinationLabel == null) return 2;
        String v = destinationLabel.trim();
        if ("고척1동".equals(v)) return 1;
        if ("구로1동".equals(v)) return 2;
        if ("개봉1동".equals(v)) return 3;
        return 2;
    }

    private boolean nearlyEquals(double a, double b) {
        return Math.abs(a - b) < 1e-9;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private enum Grade {
        HEAVY, MEDIUM, LIGHT
    }

    private static class NoSpaceException extends RuntimeException {
    }

    private record Container3d(double w, double h, double d) { }

    private record BoxModel(
        String boxId,
        String sourceOrderId,
        String productId,
        String productName,
        String algorithmBoxType,
        double w,
        double h,
        double d,
        String destination
    ) { }

    private record Position3d(double x, double y, double z) { }

    private record PlacedBoxModel(
        String boxId,
        int sequence,
        Position3d position,
        RotationDto rotation,
        BoxModel box
    ) { }
}
