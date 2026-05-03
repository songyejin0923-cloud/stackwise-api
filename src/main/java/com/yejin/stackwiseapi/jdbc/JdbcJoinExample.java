package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

@SpringBootApplication
public class JdbcJoinExample {

    private final JdbcClient jdbcClient;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcJoinExample(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcJoinExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcJoinExample.class).run();
        }
    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회"),
        INNER_JOIN(2, "INNER JOIN(부서가 있는 직원만)"),
        LEFT_JOIN(3, "LEFT JOIN (모든 직원 + 부서)"),
        RIGHT_JOIN(4, "RIGHT JOIN (모든 부서 + 직원)"),
        SELF_JOIN(5, "SELF JOIN (직원+매니저)"),
        COMPLEX_JOIN(6, "복합 JOIN (직원 + 부서 + 매니저"),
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
            System.out.println("===메뉴(JOIN)예제===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("JdbcClient JOIN 연습 프로그램");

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
                case INNER_JOIN -> innerJoinExample();
                case LEFT_JOIN -> leftJoinExample();
                case RIGHT_JOIN -> rightJoinExample();
                case SELF_JOIN -> selfJoinExample();
                case COMPLEX_JOIN -> complexJoinExample();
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
        List<Department> departments = jdbcClient.sql("SELECT id, name FROM departments ORDER BY id")
            .query(Department.class)
            .list();
        for (Department d : departments) {
            System.out.printf("ID: %d 부서명: %s%n", d.id(), d.name());
        }

        System.out.println();
        System.out.println("---- employees ----");
        List<Employee> employees = jdbcClient.sql("""
                SELECT id, name, department_id, manager_id, salary FROM employees ORDER BY id""")
            .query(Employee.class)
            .list();

        for (Employee e : employees) {
            System.out.printf(
                "ID: %d 이름: %s, 부서ID: %s, 메니저ID: %s, 급여: %d%n",
                e.id(), e.name(),
                e.departmentId() != null ? e.departmentId() : "NULL",
                e.managerId() != null ? e.managerId() : "NULL",
                e.salary()
            );
        }
    }


    private void innerJoinExample() {
        System.out.println();
        System.out.println("[INNER JOIN] - 부서가 있는 직원만 조회");
        System.out.println("양쪽 테이블에 모두 매칭되는 행만 변환");
        System.out.println();

        String sql = """
            SELECT e.id, e.name AS employeeName, d.name AS departmentName
            FROM employees e
            INNER JOIN departments d ON e.department_id = d.id
            ORDER BY e.id""";

        List<EmployeeWithDepartment> results = jdbcClient.sql(sql).query(EmployeeWithDepartment.class).list();

        System.out.println("결과: (부서 미배정인 '신입사'는 제외됨)");
        for (EmployeeWithDepartment r : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s%n",
                r.id(), r.employeeName(), r.departmentName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void leftJoinExample() {
        System.out.println();
        System.out.println("[LEFT JOIN] - 모든 직원 + 부서 정보");
        System.out.println("왼쪽 테이블 (employees) 전체 + 오른쪽 매칭 (없으면 NULL)");
        System.out.println();

        String sql = """
            SELECT e.id, e.name AS employeeName,
            COALESCE(d.name, '미배정') AS departmentName
            FROM employees e
            LEFT JOIN departments d ON e.department_id = d.id
            ORDER BY e.id
            """;

        List<EmployeeWithDepartment> results = jdbcClient.sql(sql).query(EmployeeWithDepartment.class).list();

        System.out.println("결과: (부서 없는 직원도 포함됨)");
        for (EmployeeWithDepartment r : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s%n",
                r.id(), r.employeeName(), r.departmentName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    // Record 클래스들 (JdbcClient 자동 매핑용)
    private void rightJoinExample() {
        System.out.println();
        System.out.println("[RIGHT JOIN] - 모든 부서 + 직원 정보");
        System.out.println("오른쪽 테이블 (departments) 전체 + 왼쪽 매칭 (없으면 NULL)");
        System.out.println();

        String sql = """
            SELECT d.id AS departmentId, d.name AS departmentName,
            COALESCE(e.name, '없음') AS employeeName
            FROM employees e
            RIGHT JOIN departments d ON e.department_id = d.id
            ORDER BY d.id, e.id
            """;

        List<DepartmentWithEmployee> results = jdbcClient.sql(sql).query(DepartmentWithEmployee.class).list();

        System.out.println("결과: (직원 없는 부서도 포함됨)");
        for (DepartmentWithEmployee r : results) {
            System.out.printf("  부서ID: %d, 부서: %s, 직원: %s%n",
                r.departmentId(), r.departmentName(), r.employeeName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void selfJoinExample() {
        System.out.println();
        System.out.println("[SELF JOIN} - 직원 + 매니저 이름");
        System.out.println("같은 테이블을 자기 자신과 조인 (employees를 e, m 두 번 사용)");
        System.out.println();

        String sql = """
            SELECT e.id, e.name AS employeeName,
                   COALESCE(s.name, '없음') AS managerName
            FROM employees e
            LEFT JOIN employees s ON e.manager_id = s.id
            ORDER BY e.id
            """;

        List<EmployeeWithManager> results = jdbcClient.sql(sql).query(EmployeeWithManager.class).list();

        System.out.println("결과: ");
        for (EmployeeWithManager r : results) {
            System.out.printf("ID: %d, 직원: %s, 매니저: %s%n",
                r.id(), r.employeeName(), r.managerName());
        }

        System.out.println("총 " + results.size() + "건");
    }

    private void complexJoinExample() {
        System.out.println();
        System.out.println("[복합 JOIN] - 직원 + 부서 + 매니저");
        System.out.println("여러 테이블을 한 번에 조인");
        System.out.println();

        String sql = """
            SELECT e.id, e.name AS employeeName,
                   COALESCE(d.name, '미배정') AS departmentName,
                   COALESCE(m.name, '없음') AS managerName,
                   e.salary
            FROM employees e
            LEFT JOIN departments d ON e.department_id = d.id
            LEFT JOIN employees m ON e.manager_id = m.id
            ORDER BY e.id
            """;

        System.out.println("SQL:");
        System.out.println("  SELECT e.id, e.name, d.name, m.name, e.salary");
        System.out.println("  FROM employees e");
        System.out.println("  LEFT JOIN departments d ON e.department_id = d.id");
        System.out.println("  LEFT JOIN employees m ON e.manager_id = m.id");
        System.out.println();

        List<EmployeeFullInfo> results = jdbcClient.sql(sql)
            .query(EmployeeFullInfo.class)
            .list();

        System.out.println("결과:");
        for (EmployeeFullInfo r : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s, 매니저: %s, 급여: %d%n",
                r.id(), r.employeeName(), r.departmentName(), r.managerName(), r.salary());
        }
        System.out.println("총 " + results.size() + "건");
    }

    record Department(Long id, String name) {


    }

    record Employee(Long id, String name, Long departmentId, Long managerId, Integer salary) {
    }

    record EmployeeWithDepartment(Long id, String employeeName, String departmentName) {
    }

    record DepartmentWithEmployee(Long departmentId, String departmentName, String employeeName) {
    }

    record EmployeeWithManager(Long id, String employeeName, String managerName) {
    }

    record EmployeeFullInfo(Long id, String employeeName, String departmentName, String managerName, Integer salary) {
    }


}
