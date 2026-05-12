package com.yejin.stackwiseapi.scheduler;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class SchedulerExampleService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MAX_HISTORY = 20;

    @Getter
    private final List<ScheduleLog> executionHistory = new ArrayList<>();

    private final AtomicInteger fixedRateCount = new AtomicInteger(0);
    private final AtomicInteger fixedDelayCount = new AtomicInteger(0);
    private final AtomicInteger cronCount = new AtomicInteger(0);

    /**
     * fixedRate: 10초마다 실행 (이전 시작 기준)
     * initialDelay: 앱 시작 후 5초 대기
     */
    @Scheduled(fixedRate = 10000, initialDelay = 5000)
    public void fixedRateTask(){
        int count = fixedRateCount.incrementAndGet();
        String message = String.format("[fixedRate] %d번째 실행 - 10초마다", count);
        logExecution("FIXED_RATE", message);
    }

    /**
     * fixedDelay: 이전 작업 완료 후 15초 뒤 실행
     */
    @Scheduled(fixedDelay = 15000, initialDelay = 3000)
    public void fixedDelayTask() {
        int count = fixedDelayCount.incrementAndGet();
        String message = String.format("[fixedDelay] %d번째 실행 - 완료 후 15초 대기", count);
        logExecution("FIXED_DELAY", message);

        // 작업 시뮬레이션 (2초 소요)
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * cron: 매분 0초에 실행
     * 예제라 매분 실행, 실무에서는 "0 0 9 * * *" (매일 9시) 등 사용
     */
    @Scheduled(cron = "0 * * * * *")
    public void cronTask() {
        int count = cronCount.incrementAndGet();
        String message = String.format("[cron] %d번째 실행 - 매분 0초", count);
        logExecution("CRON", message);
    }

    /**
     * cron with zone: 특정 타임존 기준
     */
    @Scheduled(cron = "30 * * * * *", zone = "Asia/Seoul")
    public void cronWithZoneTask() {
        String message = "[cron+zone] 매분 30초 실행 (Asia/Seoul)";
        logExecution("CRON_ZONE", message);
    }

    private void logExecution(String type, String message) {
        LocalDateTime now = LocalDateTime.now();
        log.info("{} at {}", message, now.format(FORMATTER));

        synchronized (executionHistory) {
            executionHistory.addFirst(new ScheduleLog(type, message, now));
            if (executionHistory.size() > MAX_HISTORY) {
                executionHistory.removeLast();
            }
        }
    }

    public SchedulerStatus getStatus() {
        return new SchedulerStatus(
            fixedRateCount.get(),
            fixedDelayCount.get(),
            cronCount.get(),
            LocalDateTime.now()
        );
    }

    public record ScheduleLog(
        String type,
        String message,
        LocalDateTime executeAt
    ) {}

    public record SchedulerStatus(
        int fixedRateCount,
        int fixedDelayCount,
        int cronCount,
        LocalDateTime checkedAt
    ) {}
}
