# 적재 알고리즘 코드와 수식 표현

## 목표

컨테이너 안에 박스를 하나씩 배치한다. 각 박스는 컨테이너 경계를 벗어나면 안 되고, 이미 적재된 박스와 충돌하면 안 되며, 바닥이 아닌 위치에 놓일 경우 바닥면 지지율이 60% 이상이어야 한다.

이 문서는 직접 구현하는 Bottom-Left-Fill 기반 적재 로직을 기준으로 한다.

```text
축 정의
- X: 컨테이너 너비 방향
- Y: 바닥으로부터의 높이
- Z: 컨테이너 깊이 방향
```

## 입력 데이터 예시

컨테이너 크기:

```text
70cm x 50cm x 80cm
```

박스 종류:

```text
1호: 11 x 9.5 x 4.5cm
2호: 13.5 x 9 x 7.5cm
3호: 17 x 12.5 x 10.5cm
4호: 20.5 x 15.5 x 14cm
토트박스: 10 x 6.6 x 5cm
```

실제 계산에서는 부동소수점 오차를 줄이기 위해 mm 단위 정수를 추천한다.

```text
70 x 50 x 80cm -> 700 x 500 x 800mm
11 x 9.5 x 4.5cm -> 110 x 95 x 45mm
```

## 수학적 표현

컨테이너를 다음과 같이 둔다.

```text
C = (Wc, Hc, Dc)
```

새로 놓을 박스를 다음과 같이 둔다.

```text
B = (w, h, d)
P = (x, y, z)
```

이미 적재된 i번째 박스는 다음과 같이 둔다.

```text
Bi = (wi, hi, di)
Pi = (xi, yi, zi)
```

## 경계 조건

박스는 컨테이너 안에 완전히 들어와야 한다.

```text
0 <= x
x + w <= Wc

0 <= y
y + h <= Hc

0 <= z
z + d <= Dc
```

수식으로 쓰면 다음과 같다.

```text
inside(P, B, C) =
    0 <= x <= Wc - w
and 0 <= y <= Hc - h
and 0 <= z <= Dc - d
```

## 충돌 조건

두 직육면체가 겹치지 않으려면 X, Y, Z 중 하나 이상의 축에서 완전히 분리되어 있어야 한다.

새 박스와 기존 박스 i가 충돌하지 않는 조건:

```text
x + w <= xi
or x >= xi + wi
or y + h <= yi
or y >= yi + hi
or z + d <= zi
or z >= zi + di
```

반대로 충돌 조건은 다음과 같다.

```text
intersects(B, Bi) =
    not (
        x + w <= xi
        or x >= xi + wi
        or y + h <= yi
        or y >= yi + hi
        or z + d <= zi
        or z >= zi + di
    )
```

새 위치가 유효하려면 모든 기존 박스와 충돌하지 않아야 한다.

```text
for all i, intersects(B, Bi) = false
```

## 바닥면 지지율

`y = 0`이면 컨테이너 바닥이 박스를 전부 지지한다고 본다.

```text
supportRatio = 1.0, if y = 0
```

`y > 0`이면 새 박스의 바닥과 같은 높이에 있는 기존 박스들의 윗면을 찾는다.

```text
top_i = yi + hi
top_i = y
```

각 기존 박스와 새 박스의 XZ 평면 겹침 길이는 다음과 같다.

```text
overlapX_i = max(0, min(x + w, xi + wi) - max(x, xi))
overlapZ_i = max(0, min(z + d, zi + di) - max(z, zi))
```

기존 박스 i가 새 박스를 지지하는 면적:

```text
supportArea_i = overlapX_i * overlapZ_i
```

전체 지지 면적:

```text
supportedArea = sum(supportArea_i)
```

새 박스의 바닥 면적:

```text
bottomArea = w * d
```

바닥면 지지율:

```text
supportRatio = min(1.0, supportedArea / bottomArea)
```

안정 조건:

```text
stable = supportRatio >= 0.6
```

중요한 점은 아래 박스 하나가 아니라, 같은 높이에서 닿는 모든 박스의 지지 면적을 합산해야 한다는 것이다.

## 위치 선택 기준

Bottom-Left-Fill 방식은 낮은 높이, 안쪽, 왼쪽을 우선한다.

```text
minimize (y, z, x)
```

즉 후보 위치를 다음 순서로 탐색한다.

```text
1. y가 낮은 위치
2. z가 작은 위치
3. x가 작은 위치
```

후보 위치 P가 다음 조건을 모두 만족하면 배치 가능하다.

```text
placeable(P, B) =
    inside(P, B, C)
and noCollision(P, B)
and supportRatio(P, B) >= 0.6
```

## 배송 순서 반영

배송 순서가 다음과 같다고 가정한다.

```text
집 -> 학교 -> 코엑스
```

먼저 배송할 물건은 나중에 꺼내기 쉬워야 하므로 적재는 보통 배송 순서의 역순으로 수행한다.

```text
적재 순서: 코엑스 -> 학교 -> 집
```

컨테이너 문 방향을 `z = 0`으로 정의하면 다음처럼 배치 우선순위를 줄 수 있다.

```text
집: 작은 z 선호
학교: 중간 z 선호
코엑스: 큰 z 선호
```

단순 Bottom-Left-Fill에서는 `z`가 작은 쪽부터 채우지만, 배송 순서를 고려하려면 목적함수에 목적지 가중치를 추가할 수 있다.

```text
score(P, B) = ay * y + az * z + ax * x + ar * routePenalty(P, B)
```

가장 작은 score를 갖는 위치를 선택한다.

```text
bestPosition = argmin score(P, B)
```

## Java 코드 예시

아래 코드는 서비스 내부 적재 계산 부분만 분리한 예시다. JPA 엔티티 구조는 기존 `Box`, `Container`, `LoadedBox`를 그대로 사용할 수 있다.

```java
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BottomLeftFillPackingCalculator {

    private static final double SUPPORT_THRESHOLD = 0.6;
    private static final double EPSILON = 0.01;

    public PositionResult findOptimalPosition(Container container, Box box) {
        List<LoadedBox> existingBoxes = container.getLoadedBoxes();
        List<CandidatePosition> candidates = createCandidatePositions(existingBoxes);

        return candidates.stream()
                .sorted(Comparator
                        .comparingDouble(CandidatePosition::y)
                        .thenComparingDouble(CandidatePosition::z)
                        .thenComparingDouble(CandidatePosition::x))
                .map(candidate -> evaluate(container, box, candidate, existingBoxes))
                .filter(PositionResult::placeable)
                .findFirst()
                .orElse(null);
    }

    private PositionResult evaluate(Container container,
                                    Box box,
                                    CandidatePosition candidate,
                                    List<LoadedBox> existingBoxes) {
        double x = candidate.x();
        double y = candidate.y();
        double z = candidate.z();

        if (!isWithinBounds(container, box, x, y, z)) {
            return PositionResult.rejected(x, y, z);
        }

        for (LoadedBox existing : existingBoxes) {
            if (intersects(box, x, y, z, existing)) {
                return PositionResult.rejected(x, y, z);
            }
        }

        double supportRatio = calculateSupportRatio(box, x, y, z, existingBoxes);
        if (supportRatio < SUPPORT_THRESHOLD) {
            return PositionResult.rejected(x, y, z, supportRatio);
        }

        int layer = calculateLayer(y, existingBoxes);
        return PositionResult.accepted(x, y, z, supportRatio, layer);
    }

    private List<CandidatePosition> createCandidatePositions(List<LoadedBox> existingBoxes) {
        List<CandidatePosition> candidates = new ArrayList<>();
        candidates.add(new CandidatePosition(0, 0, 0));

        for (LoadedBox loadedBox : existingBoxes) {
            Box box = loadedBox.getBox();
            double x = loadedBox.getPositionX();
            double y = loadedBox.getPositionY();
            double z = loadedBox.getPositionZ();

            candidates.add(new CandidatePosition(x + box.getWidth(), y, z));
            candidates.add(new CandidatePosition(x, y + box.getHeight(), z));
            candidates.add(new CandidatePosition(x, y, z + box.getDepth()));
        }

        return candidates;
    }

    private boolean isWithinBounds(Container container, Box box,
                                   double x, double y, double z) {
        return x >= 0
                && y >= 0
                && z >= 0
                && x + box.getWidth() <= container.getWidth()
                && y + box.getHeight() <= container.getHeight()
                && z + box.getDepth() <= container.getDepth();
    }

    private boolean intersects(Box newBox, double x, double y, double z,
                               LoadedBox existing) {
        Box existingBox = existing.getBox();

        double newMinX = x;
        double newMaxX = x + newBox.getWidth();
        double newMinY = y;
        double newMaxY = y + newBox.getHeight();
        double newMinZ = z;
        double newMaxZ = z + newBox.getDepth();

        double exMinX = existing.getPositionX();
        double exMaxX = exMinX + existingBox.getWidth();
        double exMinY = existing.getPositionY();
        double exMaxY = exMinY + existingBox.getHeight();
        double exMinZ = existing.getPositionZ();
        double exMaxZ = exMinZ + existingBox.getDepth();

        boolean separatedX = newMaxX <= exMinX || newMinX >= exMaxX;
        boolean separatedY = newMaxY <= exMinY || newMinY >= exMaxY;
        boolean separatedZ = newMaxZ <= exMinZ || newMinZ >= exMaxZ;

        return !(separatedX || separatedY || separatedZ);
    }

    private double calculateSupportRatio(Box box, double x, double y, double z,
                                         List<LoadedBox> existingBoxes) {
        if (Math.abs(y) < EPSILON) {
            return 1.0;
        }

        double supportedArea = 0.0;
        double bottomArea = box.getWidth() * box.getDepth();

        for (LoadedBox existing : existingBoxes) {
            Box existingBox = existing.getBox();
            double existingTop = existing.getPositionY() + existingBox.getHeight();

            if (Math.abs(existingTop - y) >= EPSILON) {
                continue;
            }

            double overlapX = Math.min(x + box.getWidth(), existing.getPositionX() + existingBox.getWidth())
                    - Math.max(x, existing.getPositionX());
            double overlapZ = Math.min(z + box.getDepth(), existing.getPositionZ() + existingBox.getDepth())
                    - Math.max(z, existing.getPositionZ());

            if (overlapX > 0 && overlapZ > 0) {
                supportedArea += overlapX * overlapZ;
            }
        }

        return Math.min(1.0, supportedArea / bottomArea);
    }

    private int calculateLayer(double y, List<LoadedBox> existingBoxes) {
        if (Math.abs(y) < EPSILON) {
            return 1;
        }

        long lowerLevels = existingBoxes.stream()
                .map(loadedBox -> loadedBox.getPositionY() + loadedBox.getBox().getHeight())
                .filter(top -> top < y + EPSILON)
                .distinct()
                .count();

        return (int) lowerLevels + 1;
    }

    public record CandidatePosition(double x, double y, double z) {
    }

    public record PositionResult(
            double x,
            double y,
            double z,
            double supportRatio,
            int layer,
            boolean placeable
    ) {
        public static PositionResult accepted(double x, double y, double z,
                                              double supportRatio, int layer) {
            return new PositionResult(x, y, z, supportRatio, layer, true);
        }

        public static PositionResult rejected(double x, double y, double z) {
            return new PositionResult(x, y, z, 0.0, 0, false);
        }

        public static PositionResult rejected(double x, double y, double z,
                                              double supportRatio) {
            return new PositionResult(x, y, z, supportRatio, 0, false);
        }
    }
}
```

## 서비스 적용 예시

`LoadCalculationService`에서는 계산기를 호출해서 `LoadedBox`에 결과를 저장한다.

```java
@Transactional
public LoadCalculateResponse calculateAndLoad(Long containerId, Long boxId) {
    Container container = containerRepository.findById(containerId)
            .orElseThrow(() -> new IllegalArgumentException("Container not found: " + containerId));

    Box box = boxRepository.findById(boxId)
            .orElseThrow(() -> new IllegalArgumentException("Box not found: " + boxId));

    BottomLeftFillPackingCalculator calculator = new BottomLeftFillPackingCalculator();
    BottomLeftFillPackingCalculator.PositionResult position =
            calculator.findOptimalPosition(container, box);

    if (position == null) {
        return LoadCalculateResponse.fail(boxId, box.getName(), "적재 가능한 위치가 없습니다");
    }

    LoadedBox loadedBox = LoadedBox.builder()
            .box(box)
            .positionX(position.x())
            .positionY(position.y())
            .positionZ(position.z())
            .loadOrder(container.getLoadedBoxes().size() + 1)
            .supportRatio(position.supportRatio())
            .stable(position.supportRatio() >= 0.6)
            .layer(position.layer())
            .build();

    container.addLoadedBox(loadedBox);
    containerRepository.save(container);

    return LoadCalculateResponse.success(
            boxId,
            box.getName(),
            PositionDto.builder()
                    .x(position.x())
                    .y(position.y())
                    .z(position.z())
                    .supportRatio(position.supportRatio())
                    .stable(position.supportRatio() >= 0.6)
                    .layer(position.layer())
                    .build()
    );
}
```

## 시간 복잡도

후보 위치 개수를 `K`, 이미 적재된 박스 수를 `N`이라고 하면, 각 후보마다 기존 박스 전체와 충돌 및 지지율을 검사한다.

```text
O(K * N)
```

후보를 기존 박스의 오른쪽, 위쪽, 뒤쪽 끝점으로 만들면 보통 다음 정도가 된다.

```text
K <= 1 + 3N
```

따라서 한 박스를 추가할 때의 계산량은 대략 다음과 같다.

```text
O(N^2)
```

전체 박스 수가 많아지면 공간 인덱싱, 층별 후보 관리, 목적지별 그룹 적재 같은 최적화가 필요하다.
