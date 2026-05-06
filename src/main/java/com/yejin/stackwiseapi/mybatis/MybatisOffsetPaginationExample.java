package com.yejin.stackwiseapi.mybatis;

import com.yejin.stackwiseapi.mybatis.mapper.EmployeePaginationMapper;
import com.yejin.stackwiseapi.mybatis.model.Employee;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;
import java.util.Scanner;


@SpringBootApplication
public class MybatisOffsetPaginationExample {

    private final EmployeePaginationMapper mapper;
    private final Scanner scanner = new Scanner(System.in);

    public MybatisOffsetPaginationExample(EmployeePaginationMapper mapper) {
        this.mapper = mapper;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MybatisOffsetPaginationExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(MybatisOffsetPaginationExample.class).run();
        }

    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회"),
        BASIC_PAGINATION(2, "기본 Offset Pagination"),
        PAGE_NAVIGATION(3, "페이지 이동(이전/다음"),
        DIRECT_PAGE_ACCESS(4, "특정 페이지 직접 접근"),
        SHOW_PAGE_INFO(5, "페이지 정보 조회"),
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
            System.out.println("=== 메뉴 (MyBatis Offset Pagination) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    private void run() {
        System.out.println("MyBatis JOIN 예제");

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
                case BASIC_PAGINATION ->basicPagination();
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

        List<Employee> employees = mapper.findAll();
        System.out.println("총 "+ employees.size() + "건");
        for(Employee e : employees) {
            System.out.printf("ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }
    }

    private void basicPagination(){
        System.out.println();
        System.out.println("[기본 offset pagination]");

        int pageSize = 100_000;
        long totalCount = mapper.countAll();
        int totalPages = (int)Math.ceil((double) totalCount / pageSize);

        System.out.println();
        System.out.printf(
            "전체 데이터: %d, 페이지 크기: %d, 전체 페이지:%d%n",
            totalCount, pageSize, totalPages
        );

        for (int page = 1; page <= totalPages; page++) {
            System.out.println();
            System.out.printf("---%d 페이지 ---%n", page);

            int offset = (page - 1)*pageSize;
            System.out.printf("SQL: LIMIT %d OFFSET %d%n", pageSize, offset);

            List<Employee> employees = mapper.findAllWithOffset(pageSize, offset);
            for (Employee e : employees) {
                System.out.printf("ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
            }
        }
    }

    private void pageNavigation() {
        System.out.println();
        System.out.println("[페이지 이동]");

        int pageSize = 2;
        int currentPage = 1;
        long totalCount = mapper.countAll();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);

        while (true) {
            System.out.println();
            System.out.printf("현재 페이지: %d / %d%n", currentPage, totalPages);

            int offset = (currentPage - 1) * pageSize;
            List<Employee> employees = mapper.findAllWithOffset(pageSize, offset);
            for (Employee e : employees) {
                System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
            }

            System.out.println();
            System.out.println("1. 이전 페이지  2. 다음 페이지  0. 종료");
            int choice = readInt("선택: ");

            if (choice == 0) break;
            if (choice == 1 && currentPage > 1) currentPage--;
            if (choice == 2 && currentPage < totalPages) currentPage++;
        }
    }

    private void directPageAccess() {
        System.out.println();
        System.out.println("[특정 페이지 직접 접근]");

        int pageSize = 2;
        long totalCount = mapper.countAll();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);

        System.out.printf("전체 %d 페이지 중 이동할 페이지 번호를 입력하세요.%n", totalPages);
        int targetPage = readInt("페이지 번호: ");

        if (targetPage < 1 || targetPage > totalPages) {
            System.out.println("유효하지 않은 페이지 번호입니다.");
            return;
        }

        int offset = (targetPage - 1) * pageSize;

        System.out.println();
        System.out.printf("--- %d 페이지 (OFFSET: %d) ---%n", targetPage, offset);

        List<Employee> employees = mapper.findAllWithOffset(pageSize, offset);
        for (Employee e : employees) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }
    }

    private void showPageInfo() {
        System.out.println();
        System.out.println("[페이지 정보 조회]");

        int pageSize = readInt("페이지 크기 입력: ");
        int currentPage = readInt("현재 페이지 입력: ");

        long totalCount = mapper.countAll();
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
        List<Employee> employees = mapper.findAllWithOffset(pageSize, offset);
        for (Employee e : employees) {
            System.out.printf("  ID: %d, 이름: %s, 급여: %d%n", e.getId(), e.getName(), e.getSalary());
        }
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

}
