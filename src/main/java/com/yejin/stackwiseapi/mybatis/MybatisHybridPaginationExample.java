package com.yejin.stackwiseapi.mybatis;

import com.yejin.stackwiseapi.mybatis.mapper.EmployeePaginationMapper;
import com.yejin.stackwiseapi.mybatis.model.Employee;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;
import java.util.Scanner;

/**
 * MyBatis Hybrid(Offset + Cursor) Pagination 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema_join.sql 실행
 *
 * Hybrid Pagination의 특징:
 * - Cursor를 사용하여 기본 조회 성능 확보
 * - Offset을 제한적으로 사용하여 페이지 내 위치 조정
 * - 두 방식의 장점을 결합
 *
 * Seek Method (Keyset Pagination):
 * - 복합 정렬 조건을 사용하는 고급 Cursor 방식
 * - (salary, id) 같은 복합 키로 정렬 시 유용
 *
 * 사용 사례:
 * - 키셋 페이징 + 동일 키 값 내에서 추가 정렬 필요
 * - Slack, Discord 등의 메시지 로딩
 * - 페이지 점프가 제한적으로 필요한 무한 스크롤
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema_join.sql 내용 복사하여 실행
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class MybatisHybridPaginationExample {

    private final EmployeePaginationMapper mapper;
    private final Scanner scanner = new Scanner(System.in);

    public MybatisHybridPaginationExample(EmployeePaginationMapper mapper) {
        this.mapper = mapper;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MybatisHybridPaginationExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(MybatisHybridPaginationExample.class).run();
        }
    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회 (급여 순)"),
        HYBRID_PAGINATION(2, "Hybrid Pagination (Cursor + Offset)"),
        SEEK_METHOD(3, "Seek Method (복합 정렬 조건)"),
        WINDOWED_NAVIGATION(4, "윈도우 기반 네비게이션"),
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
            System.out.println("=== 메뉴 (MyBatis Hybrid Pagination) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("MyBatis Hybrid Pagination 예제");

        while (true) {
            MenuAction.printMenu();
            int choice = readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println();
                System.out.println("잘못된 선택입니다.");
                continue;
            }

            switch (action) {
                case SHOW_ALL_DATA -> showAllData();
                case HYBRID_PAGINATION -> hybridPagination();
                case SEEK_METHOD -> seekMethodExample();
                case WINDOWED_NAVIGATION -> windowedNavigation();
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
        System.out.println("[전체 데이터 조회 - 급여 내림차순, ID 오름차순]");

        List<Employee> employees = mapper.findAllWithSeekFirst(100);
        System.out.println("총 " + employees.size() + "건");
        for (Employee e : employees) {
            System.out.printf("ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }
    }

    private void hybridPagination() {
        System.out.println();
        System.out.println("[Hybrid Pagination]");
        System.out.println("Cursor로 기준점을 잡고, Offset으로 미세 조정");

        int pageSize = 2;

        System.out.println();
        System.out.println("시나리오: 첫 페이지 조회 후 cursor 고정, offset으로 이동");

        // 첫 페이지
        System.out.println();
        System.out.println("--- 1단계: 첫 페이지 (cursor: null, offset: 0) ---");
        List<Employee> first = mapper.findAllWithHybridFirst(0, pageSize);
        for (Employee e : first) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }

        // cursor 고정 후 offset으로 이동
        Long baseCursor = first.isEmpty() ? null : first.get(0).getId();

        System.out.println();
        System.out.printf("--- 2단계: cursor=%d 고정, offset=2 ---%n", baseCursor);
        System.out.println("같은 기준점에서 offset으로 윈도우 이동");
        List<Employee> second = mapper.findAllWithHybrid(baseCursor, 2, pageSize);
        for (Employee e : second) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }

        System.out.println();
        System.out.println("활용: 채팅방에서 특정 메시지 기준으로 위아래 탐색");
    }

    private void seekMethodExample() {
        System.out.println();
        System.out.println("[Seek Method - 복합 정렬 조건]");
        System.out.println("급여 내림차순, 같은 급여면 ID 오름차순으로 정렬");
        System.out.println();
        System.out.println("일반 Cursor는 단일 컬럼만 가능하지만,");
        System.out.println("Seek Method는 복합 조건도 처리 가능!");

        int pageSize = 2;
        Integer lastSalary = null;
        Long lastId = null;
        int pageNum = 1;

        while (pageNum <= 3) {
            System.out.println();
            System.out.printf("--- %d 페이지 (lastSalary: %s, lastId: %s) ---%n",
                pageNum,
                lastSalary != null ? lastSalary : "없음",
                lastId != null ? lastId : "없음");

            SeekResult result = getSeekPage(lastSalary, lastId, pageSize);

            if (lastSalary == null) {
                System.out.println("SQL: SELECT ... ORDER BY salary DESC, id ASC LIMIT " + (pageSize + 1));
            } else {
                System.out.printf("SQL: SELECT ... WHERE (salary < %d) OR (salary = %d AND id > %d)%n",
                    lastSalary, lastSalary, lastId);
                System.out.println("     ORDER BY salary DESC, id ASC LIMIT " + (pageSize + 1));
            }

            System.out.println();
            for (Employee e : result.employees) {
                System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
            }

            System.out.printf("다음 페이지 존재: %s%n", result.hasNext);

            if (!result.hasNext) {
                System.out.println("마지막 페이지입니다.");
                break;
            }

            lastSalary = result.lastSalary;
            lastId = result.lastId;
            pageNum++;
        }

        System.out.println();
        System.out.println("[Seek Method 핵심 쿼리]");
        System.out.println("WHERE (salary < :lastSalary)");
        System.out.println("   OR (salary = :lastSalary AND id > :lastId)");
        System.out.println("→ 급여가 더 작거나, 급여가 같으면 ID가 더 큰 레코드");
    }

    private void windowedNavigation() {
        System.out.println();
        System.out.println("[윈도우 기반 네비게이션]");
        System.out.println("Discord/Slack 스타일: 특정 메시지 기준 위아래 탐색");

        List<Employee> all = mapper.findAll();

        if (all.size() < 3) {
            System.out.println("데이터가 충분하지 않습니다.");
            return;
        }

        // 중간 지점의 직원을 기준점으로
        Employee anchor = all.get(all.size() / 2);
        System.out.println();
        System.out.printf("기준점 (anchor): ID=%d, 이름=%s%n", anchor.getId(), anchor.getName());

        System.out.println();
        System.out.println("--- 기준점 이전 데이터 (위로 스크롤) ---");
        // Cursor 방식으로 이전 데이터 조회 (역순)
        List<Employee> before = mapper.findAllWithOffset(2, 0).stream()
            .filter(e -> e.getId() < anchor.getId())
            .toList();

        for (int i = before.size() - 1; i >= 0; i--) {
            Employee e = before.get(i);
            System.out.printf("  ID: %d, 이름: %s%n", e.getId(), e.getName());
        }

        System.out.printf("  [기준점] ID: %d, 이름: %s ◀%n", anchor.getId(), anchor.getName());

        System.out.println();
        System.out.println("--- 기준점 이후 데이터 (아래로 스크롤) ---");
        List<Employee> after = mapper.findAllWithCursor(anchor.getId(), 2);
        for (Employee e : after) {
            System.out.printf("  ID: %d, 이름: %s%n", e.getId(), e.getName());
        }

        System.out.println();
        System.out.println("활용: '이 메시지로 이동' 기능 후 위아래 로딩");
    }

    private SeekResult getSeekPage(Integer lastSalary, Long lastId, int pageSize) {
        List<Employee> employees;

        if (lastSalary == null || lastId == null) {
            employees = mapper.findAllWithSeekFirst(pageSize + 1);
        } else {
            employees = mapper.findAllWithSeek(lastSalary, lastId, pageSize + 1);
        }

        boolean hasNext = employees.size() > pageSize;
        if (hasNext) {
            employees = employees.subList(0, pageSize);
        }

        Employee last = employees.isEmpty() ? null : employees.get(employees.size() - 1);
        Integer nextSalary = last != null ? last.getSalary() : null;
        Long nextId = last != null ? last.getId() : null;

        return new SeekResult(employees, hasNext, nextSalary, nextId);
    }

    private int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("숫자를 입력해주세요.");
            }
        }
    }

    private static class SeekResult {
        final List<Employee> employees;
        final boolean hasNext;
        final Integer lastSalary;
        final Long lastId;

        SeekResult(List<Employee> employees, boolean hasNext, Integer lastSalary, Long lastId) {
            this.employees = employees;
            this.hasNext = hasNext;
            this.lastSalary = lastSalary;
            this.lastId = lastId;
        }
    }
}
