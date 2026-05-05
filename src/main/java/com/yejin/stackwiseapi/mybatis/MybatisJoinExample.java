package com.yejin.stackwiseapi.mybatis;

import com.yejin.stackwiseapi.mybatis.mapper.EmployeeMapper;
import com.yejin.stackwiseapi.mybatis.model.Department;
import com.yejin.stackwiseapi.mybatis.model.Employee;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * MyBatis JOIN 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema_join.sql 실행
 *
 * JOIN 종류:
 * - INNER JOIN: 양쪽 테이블에 모두 매칭되는 행만 (교집합)
 * - LEFT JOIN: 왼쪽 테이블 전체 + 오른쪽 매칭 (없으면 NULL)
 * - RIGHT JOIN: 오른쪽 테이블 전체 + 왼쪽 매칭 (없으면 NULL)
 * - SELF JOIN: 같은 테이블을 자기 자신과 조인 (계층 구조)
 *
 * 새로운 Mapper 추가 예시:
 * - EmployeeMapper.java: Mapper 인터페이스 정의
 * - EmployeeMapper.xml: SQL 작성
 * - Employee.java, Department.java: 모델 클래스
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema_join.sql 내용 복사하여 실행
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class MybatisJoinExample {

    private final EmployeeMapper employeeMapper;
    private final Scanner scanner = new Scanner(System.in);

    public MybatisJoinExample(EmployeeMapper employeeMapper) {
        this.employeeMapper = employeeMapper;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MybatisJoinExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(MybatisJoinExample.class).run();
        }
    }

    enum MenuAction {
        SHOW_ALL_DATA(1, "전체 데이터 조회"),
        INNER_JOIN(2, "INNER JOIN (부서가 있는 직원만)"),
        LEFT_JOIN(3, "LEFT JOIN (모든 직원 + 부서)"),
        RIGHT_JOIN(4, "RIGHT JOIN (모든 부서 + 직원 수)"),
        SELF_JOIN(5, "SELF JOIN (직원 + 매니저)"),
        COMPLEX_JOIN(6, "복합 JOIN (직원 + 부서 + 매니저)"),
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
            System.out.println("=== 메뉴 (MyBatis JOIN) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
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

        System.out.println();
        System.out.println("--- departments ---");
        List<Department> departments = employeeMapper.findAllDepartments();
        for (Department d : departments) {
            System.out.printf("ID: %d, 부서명: %s%n", d.getId(), d.getName());
        }

        System.out.println();
        System.out.println("--- employees ---");
        List<Employee> employees = employeeMapper.findAllEmployees();
        for (Employee e : employees) {
            System.out.printf("ID: %d, 이름: %s, 부서ID: %s, 매니저ID: %s, 급여: %d%n",
                e.getId(), e.getName(),
                e.getDepartmentId() != null ? e.getDepartmentId() : "NULL",
                e.getManagerId() != null ? e.getManagerId() : "NULL",
                e.getSalary());
        }
    }

    private void innerJoinExample() {
        System.out.println();
        System.out.println("[INNER JOIN] - 부서가 있는 직원만 조회");
        System.out.println("양쪽 테이블에 모두 매칭되는 행만 반환");

        System.out.println();
        System.out.println("SQL:");
        System.out.println("  SELECT e.id, e.name, d.name AS department_name");
        System.out.println("  FROM employees e");
        System.out.println("  INNER JOIN departments d ON e.department_id = d.id");

        List<Employee> results = employeeMapper.findEmployeesWithDepartment();

        System.out.println();
        System.out.println("결과: (부서 미배정인 '신입사'는 제외됨)");
        for (Employee e : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s%n",
                e.getId(), e.getName(), e.getDepartmentName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void leftJoinExample() {
        System.out.println();
        System.out.println("[LEFT JOIN] - 모든 직원 + 부서 정보");
        System.out.println("왼쪽 테이블(employees) 전체 + 오른쪽 매칭 (없으면 NULL)");

        System.out.println();
        System.out.println("SQL:");
        System.out.println("  SELECT e.id, e.name, COALESCE(d.name, '미배정') AS department_name");
        System.out.println("  FROM employees e");
        System.out.println("  LEFT JOIN departments d ON e.department_id = d.id");

        List<Employee> results = employeeMapper.findAllEmployeesWithDepartment();

        System.out.println();
        System.out.println("결과: (부서 없는 '신입사'도 포함됨)");
        for (Employee e : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s%n",
                e.getId(), e.getName(), e.getDepartmentName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void rightJoinExample() {
        System.out.println();
        System.out.println("[RIGHT JOIN] - 모든 부서 + 직원 수");
        System.out.println("오른쪽 테이블(departments) 전체 + 왼쪽 매칭");

        System.out.println();
        System.out.println("SQL:");
        System.out.println("  SELECT d.name, COUNT(e.id) AS employee_count");
        System.out.println("  FROM employees e");
        System.out.println("  RIGHT JOIN departments d ON e.department_id = d.id");
        System.out.println("  GROUP BY d.id, d.name");

        List<Map<String, Object>> results = (List<Map<String, Object>>)
            (List<?>) employeeMapper.findAllDepartmentsWithEmployeeCount();

        System.out.println();
        System.out.println("결과: (직원 없는 '마케팅팀'도 포함됨)");
        for (Map<String, Object> row : results) {
            System.out.printf("  부서: %s, 직원 수: %s명%n",
                row.get("department_name"), row.get("employee_count"));
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void selfJoinExample() {
        System.out.println();
        System.out.println("[SELF JOIN] - 직원 + 매니저 이름");
        System.out.println("같은 테이블을 자기 자신과 조인 (employees를 e, m 두 번 사용)");

        System.out.println();
        System.out.println("SQL:");
        System.out.println("  SELECT e.id, e.name, COALESCE(m.name, '없음') AS manager_name");
        System.out.println("  FROM employees e");
        System.out.println("  LEFT JOIN employees m ON e.manager_id = m.id");

        List<Employee> results = employeeMapper.findEmployeesWithManager();

        System.out.println();
        System.out.println("결과:");
        for (Employee e : results) {
            System.out.printf("  ID: %d, 직원: %s, 매니저: %s%n",
                e.getId(), e.getName(), e.getManagerName());
        }
        System.out.println("총 " + results.size() + "건");
    }

    private void complexJoinExample() {
        System.out.println();
        System.out.println("[복합 JOIN] - 직원 + 부서 + 매니저");
        System.out.println("여러 테이블을 한 번에 조인");

        System.out.println();
        System.out.println("SQL:");
        System.out.println("  SELECT e.id, e.name, d.name, m.name, e.salary");
        System.out.println("  FROM employees e");
        System.out.println("  LEFT JOIN departments d ON e.department_id = d.id");
        System.out.println("  LEFT JOIN employees m ON e.manager_id = m.id");

        List<Employee> results = employeeMapper.findEmployeesFullInfo();

        System.out.println();
        System.out.println("결과:");
        for (Employee e : results) {
            System.out.printf("  ID: %d, 직원: %s, 부서: %s, 매니저: %s, 급여: %d%n",
                e.getId(), e.getName(), e.getDepartmentName(), e.getManagerName(), e.getSalary());
        }
        System.out.println("총 " + results.size() + "건");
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
