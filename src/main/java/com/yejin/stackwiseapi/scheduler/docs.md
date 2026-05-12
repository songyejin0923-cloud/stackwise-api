# Spring @Scheduled 스케줄러

## 개요

Spring의 `@Scheduled` 어노테이션을 사용한 정기 작업 실행 예제입니다.

```
실무 활용:
- 정기 배치 작업 (일일 정산, 통계 집계)
- 캐시 갱신
- 외부 API 동기화
- 알림/리마인더 발송
- 로그/데이터 정리 (cleanup)
```

---

## 설정

### 1. @EnableScheduling 추가

```java
@Configuration
@EnableScheduling
public class SchedulerConfig {
}
```

또는 메인 클래스에 추가:

```java
@SpringBootApplication
@EnableScheduling
public class Application {
}
```

---

## 파일 구조

```
scheduler/
├── SchedulerConfig.java           // @EnableScheduling 설정
├── SchedulerExampleService.java   // 스케줄 작업 예제
├── SchedulerExampleController.java // 상태 조회 API
└── docs.md
```

---

## @Scheduled 옵션

### 1. fixedRate (고정 주기)

**이전 시작 시점** 기준으로 주기 실행

```java
@Scheduled(fixedRate = 10000)  // 10초마다
public void task() {
    // 작업 시간이 3초여도 10초 간격으로 시작
}
```

```
시작 ─────────────── 시작 ─────────────── 시작
│     작업(3초)      │     작업(3초)      │
└──── 10초 ──────────└──── 10초 ──────────
```

### 2. fixedDelay (완료 후 대기)

**이전 종료 시점** 기준으로 대기 후 실행

```java
@Scheduled(fixedDelay = 10000)  // 완료 후 10초 대기
public void task() {
    // 작업 시간이 3초면 총 13초 간격
}
```

```
시작 ─── 종료          시작 ─── 종료
│  작업(3초)  │         │  작업(3초)  │
              └─ 10초 ──┘
```

### 3. cron (특정 시간)

Cron 표현식으로 특정 시간에 실행

```java
@Scheduled(cron = "0 0 9 * * *")  // 매일 오전 9시
public void task() {
}
```

### 4. initialDelay (첫 실행 대기)

애플리케이션 시작 후 첫 실행까지 대기

```java
@Scheduled(fixedRate = 10000, initialDelay = 5000)
// 앱 시작 5초 후 첫 실행, 이후 10초마다
```

---

## Cron 표현식

### 형식

```
초 분 시 일 월 요일 [년도]
```

### 필드별 값

| 필드 | 허용 값 | 특수 문자 |
|------|---------|----------|
| 초 | 0-59 | , - * / |
| 분 | 0-59 | , - * / |
| 시 | 0-23 | , - * / |
| 일 | 1-31 | , - * / ? L W |
| 월 | 1-12 또는 JAN-DEC | , - * / |
| 요일 | 0-7 또는 SUN-SAT | , - * / ? L # |
| 년도 | (선택) 1970-2099 | , - * / |

### 특수 문자

| 문자 | 의미 | 예시 |
|------|------|------|
| `*` | 모든 값 | `* * * * * *` = 매초 |
| `,` | 여러 값 | `0,30 * * * * *` = 0초, 30초 |
| `-` | 범위 | `0-5 * * * * *` = 0~5초 |
| `/` | 증분 | `*/5 * * * * *` = 5초마다 |
| `?` | 미지정 (일, 요일) | `0 0 0 ? * MON` |
| `L` | 마지막 | `0 0 0 L * *` = 매월 마지막 날 |

### 실무 예시

```java
// 매일 오전 9시
@Scheduled(cron = "0 0 9 * * *")

// 평일 오전 9시
@Scheduled(cron = "0 0 9 * * MON-FRI")

// 매주 월요일 9시 30분
@Scheduled(cron = "0 30 9 * * MON")

// 매월 1일 자정
@Scheduled(cron = "0 0 0 1 * *")

// 5분마다
@Scheduled(cron = "0 */5 * * * *")

// 평일 9시~18시 매시 정각
@Scheduled(cron = "0 0 9-18 * * MON-FRI")

// 매월 마지막 날 자정
@Scheduled(cron = "0 0 0 L * *")
```

### 타임존 지정

```java
@Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul")
```

---

## API 엔드포인트

| URL | 설명 |
|-----|------|
| `GET /api/scheduler/status` | 각 작업별 실행 횟수 |
| `GET /api/scheduler/history` | 최근 실행 이력 (20개) |
| `GET /api/scheduler/cron-guide` | Cron 표현식 가이드 |

---

## 주의사항

### 1. 기본 단일 스레드

```java
// 기본 설정: 모든 스케줄 작업이 순차 실행
// 작업 A가 오래 걸리면 작업 B는 대기
```

### 2. 병렬 실행 설정

```java
@Configuration
@EnableScheduling
public class SchedulerConfig implements SchedulingConfigurer {

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.setScheduler(Executors.newScheduledThreadPool(5));
    }
}
```

### 3. 분산 환경 주의

```
서버 A ──── @Scheduled ────> 작업 실행
서버 B ──── @Scheduled ────> 작업 실행 (중복!)
```

**해결 방법:**
- ShedLock 라이브러리 사용
- DB 락 또는 Redis 분산 락
- 특정 서버에서만 실행 (배포 구성)

### 4. 예외 처리

```java
@Scheduled(fixedRate = 10000)
public void task() {
    try {
        // 작업
    } catch (Exception e) {
        log.error("스케줄 작업 실패", e);
        // 예외가 던져지면 다음 실행에 영향 없음
    }
}
```

---

## fixedRate vs fixedDelay 선택

| 상황 | 권장 |
|------|------|
| 일정 간격으로 반드시 실행 | `fixedRate` |
| 작업 시간이 불규칙 | `fixedDelay` |
| 이전 작업 완료 보장 필요 | `fixedDelay` |
| 외부 API 호출 (rate limit) | `fixedDelay` |
