# WebSocket Warehouse Scenario

## 시나리오

두 박스를 같은 컨테이너 A에 넣습니다.

```text
X box
- size: width 4, height 3, depth 3
- desired position: (0, 0, 0)
- conveyor: long

Y box
- size: width 3, height 2, depth 3
- desired position: (0, 0, 0)
- conveyor: short
```

처음 계획상 X가 `(0,0,0)`에 들어가기로 되어 있지만, Y가 짧은 컨베이어를 타서 먼저 도착합니다. 서버는 먼저 도착한 Y를 `(0,0,0)`에 배치하고, 나중에 도착한 X는 충돌을 피하도록 가장 가까운 다른 위치로 동적 재배치합니다.

## 왜 WebSocket인가?

이 시나리오는 여러 클라이언트가 같은 컨테이너 상태를 동시에 보고 있어야 합니다.

```text
1. 작업자 A 화면에서 시뮬레이션 시작
2. 작업자 B 화면에서도 같은 컨테이너를 보고 있음
3. Y 도착 이벤트 broadcast
4. X 재배치 이벤트 broadcast
5. 모든 화면이 같은 배치 상태로 갱신
```

REST만 사용하면 각 화면이 주기적으로 polling해야 합니다. SSE도 서버 -> 클라이언트 broadcast에는 적합하지만, 사용자가 시작/정지/수정 명령을 자주 보내는 양방향 시나리오는 WebSocket이 더 자연스럽습니다.

## STOMP destination

연결:

```text
ws://localhost:8080/ws
```

구독:

```text
/topic/warehouse
```

시작:

```text
/app/warehouse.start
```

초기화:

```text
/app/warehouse.reset
```

## 테스트 페이지

```text
http://localhost:8080/api/websocket/warehouse/tester
http://localhost:8080/websocket/warehouse-scenario.html
```

## 핵심 코드

- `WarehouseScenarioController`
- `WarehouseScenarioService`
- `warehouse-scenario.html`

서버가 배치 상태를 결정하고, 클라이언트는 서버 이벤트를 받아 화면을 갱신합니다. 충돌 회피 같은 판단은 클라이언트마다 따로 계산하지 않고 서버에서 한 번만 수행하는 것이 안전합니다.
