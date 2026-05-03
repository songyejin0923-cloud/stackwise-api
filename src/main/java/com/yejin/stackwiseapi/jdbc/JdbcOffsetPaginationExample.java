package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

/**
 * JdbcClient Offset Pagination 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema_pagination.sql 실행 (100만건 데이터)
 *
 * ╔═══════════════════════════════════════════════════════════════════════╗
 * ║  Offset Pagination = 가장 간단하지만, 대용량에서는 느려지는 방식        ║
 * ╠═══════════════════════════════════════════════════════════════════════╣
 * ║  ⚠️ 100만건 테이블에서 OFFSET 900000이면?                              ║
 * ║     → DB가 90만개 행을 스캔한 후 버림 → 매우 느림!                      ║
 * ╚═══════════════════════════════════════════════════════════════════════╝
 *
 * Offset Pagination의 특징:
 * - LIMIT과 OFFSET을 사용하여 페이지 단위로 데이터 조회
 * - 구현이 간단하고 직관적
 * - 페이지 번호로 직접 이동 가능 (장점!)
 *
 * 단점:
 * - 데이터가 많아질수록 OFFSET이 커져서 성능 저하 (O(offset + limit))
 * - 데이터 추가/삭제 시 페이지 내용이 밀리는 문제 발생 가능
 * - → 이 단점 때문에 대용량 서비스에서는 Cursor/Hybrid 방식 사용!
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema_pagination.sql 실행 (100만건 데이터 생성)
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class JdbcOffsetPaginationExample {

    private final JdbcClient jdbcClient;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcOffsetPaginationExample(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcOffsetPaginationExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcOffsetPaginationExample.class).run();
        }
    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회"),
        BASIC_PAGINATION(2, "기본 Offset Pagination"),
        PAGE_NAVIGATION(3, "페이지 이동 (이전/다음)"),
        DIRECT_PAGE_ACCESS(4, "특정 페이지 직접 접근"),
        SHOW_PAGE_INFO(5, "페이지 정보 조회 (총 페이지, 현재 위치 등)"),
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
            System.out.println("=== 메뉴 (Offset Pagination) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("JdbcClient Offset Pagination 예제");

        while (true) {
            MenuAction.printMenu();
            int choice = util.readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println();
                System.out.println("잘못된 선택입니다.");
                continue;
            }

            switch (action) {
                case SHOW_ALL_DATA -> showAllData();
                case BASIC_PAGINATION -> basicPagination();
                case PAGE_NAVIGATION -> pageNavigation();
                case DIRECT_PAGE_ACCESS -> directPageAccess();
                case SHOW_PAGE_INFO -> showPageInfo();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void showAllData() {
        System.out.println();
        System.out.println("[전체 데이터 조회]");

        List<Employee> employees = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees ORDER BY id
                """)
            .query(Employee.class)
            .list();

        System.out.println("총 " + employees.size() + "건");
        for (Employee e : employees) {
            System.out.printf("ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
        }
    }

    private void basicPagination() {
        System.out.println();
        System.out.println("[기본 Offset Pagination]");
        System.out.println("LIMIT과 OFFSET을 사용한 페이지 조회");

        int pageSize = 100_000;
        long totalCount = getTotalCount();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);

        System.out.println();
        System.out.printf("전체 데이터: %d건, 페이지 크기: %d, 전체 페이지: %d%n",
            totalCount, pageSize, totalPages);

        for (int page = 1; page <= totalPages; page++) {
            System.out.println();
            System.out.printf("--- %d 페이지 ---%n", page);

            int offset = (page - 1) * pageSize;

            String sql = """
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                ORDER BY id
                LIMIT :limit OFFSET :offset
                """;

            System.out.printf("SQL: LIMIT %d OFFSET %d%n", pageSize, offset);

            List<Employee> employees = jdbcClient.sql(sql)
                .param("limit", pageSize)
                .param("offset", offset)
                .query(Employee.class)
                .list();

            for (Employee e : employees) {
                System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
            }
        }
    }

    private void pageNavigation() {
        System.out.println();
        System.out.println("[페이지 이동]");

        int pageSize = 10;
        int currentPage = 1;
        long totalCount = getTotalCount();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);

        while (true) {
            System.out.println();
            System.out.printf("현재 페이지: %d / %d%n", currentPage, totalPages);

            List<Employee> employees = getPage(currentPage, pageSize);
            for (Employee e : employees) {
                System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
            }

            System.out.println();
            System.out.println("1. 이전 페이지  2. 다음 페이지  0. 종료");
            int choice = util.readInt("선택: ");

            if (choice == 0) break;
            if (choice == 1 && currentPage > 1) currentPage--;
            if (choice == 2 && currentPage < totalPages) currentPage++;
        }
    }

    private void directPageAccess() {
        System.out.println();
        System.out.println("[특정 페이지 직접 접근]");
        System.out.println("Offset Pagination의 장점: 원하는 페이지로 바로 이동 가능");

        int pageSize = 2;
        long totalCount = getTotalCount();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);

        System.out.printf("전체 %d 페이지 중 이동할 페이지 번호를 입력하세요.%n", totalPages);
        int targetPage = util.readInt("페이지 번호: ");

        if (targetPage < 1 || targetPage > totalPages) {
            System.out.println("유효하지 않은 페이지 번호입니다.");
            return;
        }

        int offset = (targetPage - 1) * pageSize;

        System.out.println();
        System.out.printf("--- %d 페이지 (OFFSET: %d) ---%n", targetPage, offset);

        List<Employee> employees = getPage(targetPage, pageSize);
        for (Employee e : employees) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
        }
    }

    private void showPageInfo() {
        System.out.println();
        System.out.println("[페이지 정보 조회]");

        int pageSize = util.readInt("페이지 크기 입력: ");
        int currentPage = util.readInt("현재 페이지 입력: ");

        long totalCount = getTotalCount();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        int offset = (currentPage - 1) * pageSize;
        boolean hasPrevious = currentPage > 1;
        boolean hasNext = currentPage < totalPages;

        System.out.println();
        System.out.println("=== 페이지 정보 ===");
        System.out.printf("전체 데이터 수: %d%n", totalCount);
        System.out.printf("페이지 크기: %d%n", pageSize);
        System.out.printf("전체 페이지 수: %d%n", totalPages);
        System.out.printf("현재 페이지: %d%n", currentPage);
        System.out.printf("현재 OFFSET: %d%n", offset);
        System.out.printf("이전 페이지 존재: %s%n", hasPrevious);
        System.out.printf("다음 페이지 존재: %s%n", hasNext);

        System.out.println();
        System.out.println("--- 현재 페이지 데이터 ---");
        List<Employee> employees = getPage(currentPage, pageSize);
        for (Employee e : employees) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.id(), e.name(), e.salary());
        }
    }

    private long getTotalCount() {
        return jdbcClient.sql("SELECT COUNT(*) FROM employees")
            .query(Long.class)
            .single();
    }

    private List<Employee> getPage(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        return jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary
                FROM employees
                ORDER BY id
                LIMIT :limit OFFSET :offset
                """)
            .param("limit", pageSize)
            .param("offset", offset)
            .query(Employee.class)
            .list();
    }

    record Employee(Long id, String name, Long departmentId, Long managerId, Integer salary) {}
}
