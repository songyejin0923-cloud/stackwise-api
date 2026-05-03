package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

/**
 * JdbcClient Hybrid(Offset + Cursor) Pagination 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema_pagination.sql 실행 (100만건 데이터)
 *
 * ╔═══════════════════════════════════════════════════════════════════════════╗
 * ║  왜 빅테크 회사들은 Hybrid Pagination을 사용할까?                           ║
 * ╠═══════════════════════════════════════════════════════════════════════════╣
 * ║  Offset만 사용:  페이지 직접 이동 가능, but 대용량에서 느림 (O(offset))      ║
 * ║  Cursor만 사용:  대용량에서 빠름, but 페이지 직접 이동 불가                  ║
 * ║  → 둘을 조합:    Cursor로 성능 확보 + 제한된 Offset으로 유연성 확보          ║
 * ╚═══════════════════════════════════════════════════════════════════════════╝
 *
 * 무한 스크롤 동작 원리 (Instagram, Twitter, TikTok):
 * ┌─────────────────────────────────────────┐
 * │  📱 모바일/웹 화면                        │
 * │  ┌─────────────────────────────────┐    │
 * │  │ 게시물 1                         │    │
 * │  │ 게시물 2                         │    │
 * │  │ 게시물 3                         │    │
 * │  │ ...                             │    │
 * │  │ 게시물 10                        │    │  ← 현재 보이는 영역
 * │  └─────────────────────────────────┘    │
 * │                                          │
 * │  👆 스크롤 내림 (최하단 도달)              │
 * │       ↓                                  │
 * │  🔄 cursor=10으로 다음 10개 요청          │
 * │       ↓                                  │
 * │  📥 게시물 11~20 로드 (append)            │
 * └─────────────────────────────────────────┘
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema_pagination.sql 실행 (100만건 데이터 생성, 약 1~3분 소요)
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class JdbcHybridPaginationExample {

    private final JdbcClient jdbcClient;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcHybridPaginationExample(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcHybridPaginationExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcHybridPaginationExample.class).run();
        }
    }

    enum MenuAction {
        CHECK_DATA_COUNT(1, "데이터 건수 확인"),
        PERFORMANCE_COMPARE(2, "⭐ 성능 비교: Offset vs Cursor (100만건)"),
        INFINITE_SCROLL_DEMO(3, "무한 스크롤 시뮬레이션"),
        BIGTECH_HYBRID(4, "⭐ 빅테크 방식: Hybrid Pagination"),
        SEEK_METHOD(5, "Seek Method (복합 정렬)"),
        SLACK_DISCORD_STYLE(6, "Slack/Discord 스타일 네비게이션"),
        EXIT(0, "종료");

        private final int value;
        private final String label;

        MenuAction(int value, String label) {
            this.value = value;
            this.label = label;
        }

        public static MenuAction fromValue(int value) {
            for (MenuAction action : values()) {
                if (action.value == value) {
                    return action;
                }
            }
            return null;
        }

        public static void printMenu() {
            System.out.println();
            System.out.println("=== 메뉴 (Hybrid Pagination - 빅테크 방식) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║     Hybrid Pagination 예제 - 빅테크 회사들의 선택              ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("💡 100만건 데이터로 Offset과 Cursor의 성능 차이를 직접 체감해보세요!");

        while (true) {
            MenuAction.printMenu();
            int choice = util.readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println("잘못된 선택입니다.");
                continue;
            }

            switch (action) {
                case CHECK_DATA_COUNT -> checkDataCount();
                case PERFORMANCE_COMPARE -> performanceCompare();
                case INFINITE_SCROLL_DEMO -> infiniteScrollDemo();
                case BIGTECH_HYBRID -> bigtechHybridDemo();
                case SEEK_METHOD -> seekMethodExample();
                case SLACK_DISCORD_STYLE -> slackDiscordStyle();
                case EXIT -> {
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void checkDataCount() {
        System.out.println();
        System.out.println("=== 데이터 건수 확인 ===");

        long count = jdbcClient.sql("SELECT COUNT(*) FROM employees")
            .query(Long.class)
            .single();

        System.out.printf("현재 employees 테이블: %,d건%n", count);

        if (count < 100000) {
            System.out.println();
            System.out.println("⚠️  데이터가 부족합니다!");
            System.out.println("    성능 비교를 위해 schema_pagination.sql을 실행하여");
            System.out.println("    100만건 데이터를 생성해주세요.");
        } else {
            System.out.println("✅ 성능 테스트 준비 완료!");
        }
    }

    private void performanceCompare() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║           ⏱️  Offset vs Cursor 성능 비교 (100만건)              ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");

        long count = jdbcClient.sql("SELECT COUNT(*) FROM employees")
            .query(Long.class)
            .single();

        if (count < 100000) {
            System.out.println("⚠️  데이터가 부족합니다. schema_pagination.sql을 먼저 실행해주세요.");
            return;
        }

        int[] offsets = {1000, 10000, 100000, 500000, 900000};
        int pageSize = 10;

        System.out.println();
        System.out.println("테스트: 각 위치에서 " + pageSize + "개 데이터 조회 시간 비교");
        System.out.println();
        System.out.printf("%-12s │ %-15s │ %-15s │ 비고%n", "위치", "Offset 방식", "Cursor 방식");
        System.out.println("─────────────┼─────────────────┼─────────────────┼──────────────────");

        for (int offset : offsets) {
            // Offset 방식 측정
            long offsetStart = System.currentTimeMillis();
            jdbcClient.sql("SELECT * FROM employees ORDER BY id LIMIT :limit OFFSET :offset")
                .param("limit", pageSize)
                .param("offset", offset)
                .query(Employee.class)
                .list();
            long offsetTime = System.currentTimeMillis() - offsetStart;

            // Cursor 방식 측정 (동일 위치)
            long cursorStart = System.currentTimeMillis();
            jdbcClient.sql("SELECT * FROM employees WHERE id > :cursor ORDER BY id LIMIT :limit")
                .param("cursor", (long) offset)
                .param("limit", pageSize)
                .query(Employee.class)
                .list();
            long cursorTime = System.currentTimeMillis() - cursorStart;

            String status;
            if (offsetTime > cursorTime * 10) {
                status = "🔴 Offset 매우 느림";
            } else if (offsetTime > cursorTime * 3) {
                status = "🟡 Offset 느림";
            } else {
                status = "🟢 비슷";
            }

            System.out.printf("%,10d번 │ %10d ms   │ %10d ms   │ %s%n",
                offset, offsetTime, cursorTime, status);
        }

        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("📊 결론:");
        System.out.println("  • Offset: OFFSET이 커질수록 느려짐 (DB가 앞의 모든 행을 스캔)");
        System.out.println("  • Cursor: 위치와 관계없이 일정한 속도 (인덱스로 바로 접근)");
        System.out.println();
        System.out.println("💡 그래서 빅테크는 Cursor를 기본으로 사용하면서,");
        System.out.println("   필요할 때만 제한된 범위의 Offset을 조합합니다!");
        System.out.println("═══════════════════════════════════════════════════════════════");
    }

    private void infiniteScrollDemo() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║              📱 무한 스크롤 시뮬레이션                          ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("┌─────────────────────────────────────────────────────────────┐");
        System.out.println("│  무한 스크롤 동작 원리 (Instagram, Twitter, TikTok)          │");
        System.out.println("│                                                              │");
        System.out.println("│  1. 첫 로드: SELECT ... ORDER BY id DESC LIMIT 10            │");
        System.out.println("│  2. 스크롤 최하단 도달 감지 (Intersection Observer)          │");
        System.out.println("│  3. 추가 로드: SELECT ... WHERE id < cursor LIMIT 10         │");
        System.out.println("│  4. 기존 목록에 append                                       │");
        System.out.println("│  5. 2~4 반복                                                 │");
        System.out.println("└─────────────────────────────────────────────────────────────┘");

        int pageSize = 5;
        Long cursor = null;
        int loadCount = 0;

        System.out.println();
        System.out.println("=== 📱 피드 화면 ===");

        while (loadCount < 3) {  // 데모용으로 3번만
            System.out.println();
            System.out.printf("--- 🔄 데이터 로드 #%d (cursor: %s) ---%n",
                loadCount + 1, cursor != null ? cursor : "없음(최신)");

            CursorResult result = getPageByCursor(cursor, pageSize);

            for (Employee e : result.employees()) {
                System.out.printf("  📝 ID: %,d | %s | 급여: %,d원%n",
                    e.id(), e.name(), e.salary());
            }

            if (!result.hasNext()) {
                System.out.println();
                System.out.println("  ══════════════════════════════════════");
                System.out.println("  📭 더 이상 표시할 게시물이 없습니다.");
                System.out.println("  ══════════════════════════════════════");
                break;
            }

            cursor = result.nextCursor();
            loadCount++;

            System.out.println();
            System.out.println("  ▼▼▼ 스크롤 최하단 도달 ▼▼▼");
            System.out.println("  (Enter: 더 보기 / 0: 종료)");
            String input = util.readString("");
            if ("0".equals(input.trim())) break;
        }

        System.out.println();
        System.out.println("💡 Cursor 방식의 장점:");
        System.out.println("  • 100만번째 데이터도 즉시 조회 (O(1))");
        System.out.println("  • 새 게시물 추가되어도 중복/누락 없음");
        System.out.println("  • 삭제된 게시물이 있어도 문제없음");
    }

    private void bigtechHybridDemo() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║      ⭐ 빅테크 방식: Hybrid Pagination                         ║");
        System.out.println("║         (Google, Meta, Netflix, Spotify 등)                   ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("┌─────────────────────────────────────────────────────────────┐");
        System.out.println("│  Hybrid 전략: Cursor를 기준점으로 + 제한된 Offset 조합       │");
        System.out.println("│                                                              │");
        System.out.println("│  예: YouTube 검색 결과                                       │");
        System.out.println("│  • 무한 스크롤로 계속 로드 (Cursor)                          │");
        System.out.println("│  • 현재 페이지 내에서 '이전 10개' 버튼 (제한된 Offset)       │");
        System.out.println("│                                                              │");
        System.out.println("│  예: Slack 메시지                                            │");
        System.out.println("│  • 특정 메시지로 점프 (Cursor)                               │");
        System.out.println("│  • 그 메시지 기준 위/아래 탐색 (Offset)                      │");
        System.out.println("└─────────────────────────────────────────────────────────────┘");

        System.out.println();
        System.out.println("시나리오: 특정 위치(ID=500000)로 점프 후 앞뒤 탐색");

        long jumpToId = 500_000;
        int windowSize = 5;

        // 1단계: 특정 위치로 Cursor 점프
        System.out.println();
        System.out.printf("--- 1단계: ID=%,d 위치로 Cursor 점프 ---%n", jumpToId);
        System.out.printf("SQL: SELECT ... WHERE id >= %,d ORDER BY id LIMIT %d%n", jumpToId, windowSize);

        long start = System.currentTimeMillis();
        List<Employee> jumpResult = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                WHERE id >= :jumpId
                ORDER BY id
                LIMIT :limit
                """)
            .param("jumpId", jumpToId)
            .param("limit", windowSize)
            .query(Employee.class)
            .list();
        long jumpTime = System.currentTimeMillis() - start;

        System.out.printf("조회 시간: %d ms (Cursor로 바로 점프!)%n", jumpTime);
        System.out.println();
        for (Employee e : jumpResult) {
            System.out.printf("  ID: %,d | %s%n", e.id(), e.name());
        }

        // 2단계: Cursor 고정 + Offset으로 앞으로 이동
        System.out.println();
        System.out.println("--- 2단계: 같은 기준점에서 Offset으로 '다음 5개' ---%n");
        System.out.printf("SQL: SELECT ... WHERE id >= %,d ORDER BY id LIMIT %d OFFSET %d%n",
            jumpToId, windowSize, windowSize);

        List<Employee> nextWindow = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                WHERE id >= :jumpId
                ORDER BY id
                LIMIT :limit OFFSET :offset
                """)
            .param("jumpId", jumpToId)
            .param("limit", windowSize)
            .param("offset", windowSize)
            .query(Employee.class)
            .list();

        for (Employee e : nextWindow) {
            System.out.printf("  ID: %,d | %s%n", e.id(), e.name());
        }

        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("💡 Hybrid 방식의 핵심:");
        System.out.println();
        System.out.println("  1. 대량 이동은 Cursor로 (O(1) - 인덱스 활용)");
        System.out.println("     → '맨 아래로', '특정 메시지로 이동' 등");
        System.out.println();
        System.out.println("  2. 소량 이동은 Offset으로 (제한된 범위에서는 빠름)");
        System.out.println("     → '이전 10개', '다음 10개' 등");
        System.out.println();
        System.out.println("  3. Offset 범위는 항상 제한 (예: 최대 100)");
        System.out.println("     → 더 많이 이동하면 새 Cursor로 갱신");
        System.out.println("═══════════════════════════════════════════════════════════════");
    }

    private void seekMethodExample() {
        System.out.println();
        System.out.println("=== Seek Method (복합 정렬 조건) ===");
        System.out.println("급여 내림차순, 같은 급여면 ID 오름차순으로 정렬");
        System.out.println();
        System.out.println("일반 Cursor: 단일 컬럼만 가능");
        System.out.println("Seek Method: 복합 조건도 처리 가능!");

        int pageSize = 5;
        Integer lastSalary = null;
        Long lastId = null;
        int pageNum = 1;

        while (pageNum <= 3) {
            System.out.println();
            System.out.printf("--- %d 페이지 (lastSalary: %s, lastId: %s) ---%n",
                pageNum,
                lastSalary != null ? String.format("%,d", lastSalary) : "없음",
                lastId != null ? String.format("%,d", lastId) : "없음");

            SeekResult result = getSeekPage(lastSalary, lastId, pageSize);

            for (Employee e : result.employees()) {
                System.out.printf("  ID: %,d | %s | 급여: %,d원%n", e.id(), e.name(), e.salary());
            }

            System.out.printf("다음 페이지: %s%n", result.hasNext() ? "있음" : "없음");

            if (!result.hasNext()) break;

            lastSalary = result.lastSalary();
            lastId = result.lastId();
            pageNum++;
        }

        System.out.println();
        System.out.println("[Seek Method 핵심 쿼리]");
        System.out.println("WHERE (salary < :lastSalary)");
        System.out.println("   OR (salary = :lastSalary AND id > :lastId)");
    }

    private void slackDiscordStyle() {
        System.out.println();
        System.out.println("=== Slack/Discord 스타일 네비게이션 ===");
        System.out.println("'이 메시지로 이동' 후 위아래 로딩");

        long totalCount = jdbcClient.sql("SELECT COUNT(*) FROM employees")
            .query(Long.class)
            .single();

        long anchorId = totalCount / 2;  // 중간 지점

        System.out.println();
        System.out.printf("📌 기준 메시지: ID=%,d%n", anchorId);

        System.out.println();
        System.out.println("--- ⬆️ 이전 메시지들 (위로 스크롤) ---");
        List<Employee> before = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                WHERE id < :anchorId
                ORDER BY id DESC
                LIMIT 3
                """)
            .param("anchorId", anchorId)
            .query(Employee.class)
            .list();

        for (int i = before.size() - 1; i >= 0; i--) {
            System.out.printf("  ID: %,d | %s%n", before.get(i).id(), before.get(i).name());
        }

        System.out.printf("  ► ID: %,d | (기준 메시지) ◄%n", anchorId);

        System.out.println();
        System.out.println("--- ⬇️ 이후 메시지들 (아래로 스크롤) ---");
        List<Employee> after = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                WHERE id > :anchorId
                ORDER BY id ASC
                LIMIT 3
                """)
            .param("anchorId", anchorId)
            .query(Employee.class)
            .list();

        for (Employee e : after) {
            System.out.printf("  ID: %,d | %s%n", e.id(), e.name());
        }
    }

    private CursorResult getPageByCursor(Long cursor, int pageSize) {
        List<Employee> employees;

        if (cursor == null) {
            employees = jdbcClient.sql("""
                    SELECT id, name, department_id, manager_id, salary
                    FROM employees
                    ORDER BY id
                    LIMIT :limit
                    """)
                .param("limit", pageSize + 1)
                .query(Employee.class)
                .list();
        } else {
            employees = jdbcClient.sql("""
                    SELECT id, name, department_id, manager_id, salary
                    FROM employees
                    WHERE id > :cursor
                    ORDER BY id
                    LIMIT :limit
                    """)
                .param("cursor", cursor)
                .param("limit", pageSize + 1)
                .query(Employee.class)
                .list();
        }

        boolean hasNext = employees.size() > pageSize;
        if (hasNext) {
            employees = employees.subList(0, pageSize);
        }

        Long nextCursor = employees.isEmpty() ? null : employees.get(employees.size() - 1).id();
        return new CursorResult(employees, hasNext, nextCursor);
    }

    private SeekResult getSeekPage(Integer lastSalary, Long lastId, int pageSize) {
        List<Employee> employees;

        if (lastSalary == null || lastId == null) {
            employees = jdbcClient.sql("""
                    SELECT id, name, department_id, manager_id, salary
                    FROM employees
                    ORDER BY salary DESC, id ASC
                    LIMIT :limit
                    """)
                .param("limit", pageSize + 1)
                .query(Employee.class)
                .list();
        } else {
            employees = jdbcClient.sql("""
                    SELECT id, name, department_id, manager_id, salary
                    FROM employees
                    WHERE (salary < :lastSalary)
                       OR (salary = :lastSalary AND id > :lastId)
                    ORDER BY salary DESC, id ASC
                    LIMIT :limit
                    """)
                .param("lastSalary", lastSalary)
                .param("lastId", lastId)
                .param("limit", pageSize + 1)
                .query(Employee.class)
                .list();
        }

        boolean hasNext = employees.size() > pageSize;
        if (hasNext) {
            employees = employees.subList(0, pageSize);
        }

        Employee last = employees.isEmpty() ? null : employees.get(employees.size() - 1);
        Integer nextSalary = last != null ? last.salary() : null;
        Long nextId = last != null ? last.id() : null;

        return new SeekResult(employees, hasNext, nextSalary, nextId);
    }

    record Employee(Long id, String name, Long departmentId, Long managerId, Integer salary) {}
    record CursorResult(List<Employee> employees, boolean hasNext, Long nextCursor) {}
    record SeekResult(List<Employee> employees, boolean hasNext, Integer lastSalary, Long lastId) {}
}
