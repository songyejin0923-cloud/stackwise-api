package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

/**
 * JdbcClient Cursor Pagination 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema_pagination.sql 실행 (100만건 데이터)
 *
 * ╔═══════════════════════════════════════════════════════════════════════╗
 * ║  Cursor Pagination = 무한 스크롤의 핵심 기술                            ║
 * ╠═══════════════════════════════════════════════════════════════════════╣
 * ║  Instagram, Twitter, TikTok, YouTube 등 모든 무한스크롤이 이 방식!     ║
 * ╚═══════════════════════════════════════════════════════════════════════╝
 *
 * Cursor Pagination의 특징:
 * - 마지막으로 조회한 레코드의 고유 값(커서)을 기준으로 다음 데이터 조회
 * - WHERE id > cursor 형태로 인덱스를 활용하여 효율적인 조회
 * - 100만건이든 1억건이든 일정한 성능 유지 (O(limit))
 *
 * 단점:
 * - 특정 페이지로 직접 이동 불가 (이전/다음만 가능)
 * - 커서 값을 클라이언트가 관리해야 함
 * - → 이 단점을 보완하기 위해 Hybrid 방식 사용!
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema_pagination.sql 실행 (100만건 데이터 생성)
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class JdbcCursorPaginationExample {

    private final JdbcClient jdbcClient;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcCursorPaginationExample(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcCursorPaginationExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcCursorPaginationExample.class).run();
        }
    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회"),
        BASIC_CURSOR(2, "기본 Cursor Pagination"),
        INFINITE_SCROLL(3, "무한 스크롤 시뮬레이션"),
        COMPARE_WITH_OFFSET(4, "Offset vs Cursor 비교"),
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
            System.out.println("=== 메뉴 (Cursor Pagination) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println();

        while (true){
            MenuAction.printMenu();
            int choice = util.readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if(action == null){
                System.out.println();
                System.out.println("잘못된 선택입니다.");
                continue;
            }

            switch (action) {
                case SHOW_ALL_DATA -> showAllData();
                case BASIC_CURSOR -> basicCursorPagination();
                case INFINITE_SCROLL -> infiniteScrollSimulation();
                case COMPARE_WITH_OFFSET -> compareWithOffset();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void infiniteScrollSimulation() {
        System.out.println();
        System.out.println("[무한 스크롤 시뮬레이션]");
        System.out.println("[Cursor Pagination은 무한스크롤 UI에 적합합니다.]");

        int pageSize = 200_000;
        Long cursor = null;

        System.out.println();
        System.out.println("=== 무한 스크롤 피드 ===");

        while (true){
            CursorResult result = getPageByCursor(cursor, pageSize);

            for (Employee e : result.employees()) {
                System.out.printf("[피드] ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
            }

            if (!result.hasNext) {
                System.out.println();
                System.out.println("--- 더 이상 로드할 데이터가 없습니다 ---");
                break;
            }

            System.out.println();
            System.out.println("--- 스크롤하여 더 보기 (Enter) / 종료 (0) ---");
            String input = util.readString("");
            if ("0".equalsIgnoreCase(input.trim())) {
                break;
            }

            cursor = result.nextCursor();
        }
    }

    private void compareWithOffset() {
        System.out.println();
        System.out.println("[Offset vs Cursor 비교]");

        System.out.println();
        System.out.println("=== Offset Pagination ===");
        System.out.println("SQL: SELECT * FROM employees ORDER BY id LIMIT 2 OFFSET 1000000");
        System.out.println("→ DB가 1,000,000개의 행을 스캔한 후 2개만 반환");
        System.out.println("→ OFFSET이 커질수록 성능 저하 (O(offset + limit))");

        System.out.println();
        System.out.println("=== Cursor Pagination ===");
        System.out.println("SQL: SELECT * FROM employees WHERE id > 1000000 ORDER BY id LIMIT 2");
        System.out.println("→ 인덱스를 사용하여 바로 해당 위치부터 2개 조회");
        System.out.println("→ 항상 일정한 성능 (O(limit))");

        System.out.println();
        System.out.println("=== 사용 케이스 ===");
        System.out.println();
        System.out.println("[Offset Pagination 적합]");
        System.out.println("  - 관리자 페이지 (특정 페이지 직접 접근 필요)");
        System.out.println("  - 검색 결과 (페이지 번호 표시 필요)");
        System.out.println("  - 데이터 수가 많지 않은 경우");
        System.out.println();
        System.out.println("[Cursor Pagination 적합]");
        System.out.println("  - 무한 스크롤 (SNS 피드, 채팅)");
        System.out.println("  - 실시간 데이터 (새 데이터 추가 빈번)");
        System.out.println("  - 대용량 데이터 처리");
    }

    private void basicCursorPagination() {
        System.out.println();
        System.out.println("[기본 Cursor Pagination]");
        System.out.println("커서(마지막Id)를 기준으로 다음 데이터 조회");

        int pageSize = 2;
        Long cursor = null;
        int pageNum = 1;

        while (true) {
            System.out.println();
            System.out.printf("--- %d 페이지 (cursor: %s) --- %n", pageNum, cursor != null ? cursor : "없음(처음)");

            CursorResult result = getPageByCursor(cursor, pageSize);

            if (cursor == null) {
                System.out.println("SQL: SELECT ... WHERE 1=1 ORDER BY id LIMIT" + (pageSize + 1));
            } else{
                System.out.printf("SQL: SELECT ... WHERE id > %d ORDER BY id LIMIT %d%n", cursor, pageSize + 1);
            }

            System.out.println();
            for (Employee e : result.employees()) {
                System.out.printf("ID: %d, 이름:%s, 급여: %d%n", e.id(), e.name(), e.salary());
            }

            System.out.printf("다음 페이지 존재: %s%n", result.hasNext());

            if(!result.hasNext()){
                System.out.println();
                System.out.println("마지막 페이지 입니다.");
                break;
            }

            cursor = result.nextCursor();
            pageNum++;

            System.out.println();
            System.out.println("1. 다음페이지 0. 종료");
            int choice = util.readInt("선택: ");
            if(choice == 0) break;
        }
    }

    private void showAllData() {
        System.out.println();
        System.out.println("[전체 데이터 조회]");

        List<JdbcOffsetPaginationExample.Employee> employees = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees ORDER BY id
                """)
            .query(JdbcOffsetPaginationExample.Employee.class)
            .list();

        System.out.println("총 " + employees.size() + "건");
        for (JdbcOffsetPaginationExample.Employee e : employees) {
            System.out.printf("ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
            }
    }

    private CursorResult getPageByCursor(Long cursor, int pageSize) {
        String sql;
        List<Employee> employees;

        if (cursor == null) {
            sql = """
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                ORDER BY id
                LIMIT :limit
                """;

            employees = jdbcClient.sql(sql)
                .param("limit", pageSize + 1)
                .query(Employee.class)
                .list();
        } else {
            sql = """
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                WHERE id> :cursor
                ORDER BY id
                LIMIT :limit
                """;
            employees = jdbcClient.sql(sql)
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

    record Employee(Long id, String name, Long departmentId, Long managerId, Integer salary) {
    }

    record CursorResult(List<Employee> employees, boolean hasNext, Long nextCursor) {
    }
}
