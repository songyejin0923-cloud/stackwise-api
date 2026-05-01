package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SpringBootApplication
public class JdbcDynamicQueryExample {

    private final JdbcTemplate jdbcTemplate;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcDynamicQueryExample(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcDynamicQueryExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcDynamicQueryExample.class).run();
        }
    }

    enum MenuAction {
        SEARCH_CONDITIONS(1, "조건 검색 (StringBuilder + WHERE)"),
        SEARCH_ORDER(2, "정렬 검색 (ORDER BY 동적 생성)"),
        UPDATE_SELECTIVE(3, "선택적 수정 (SET 동적 생성)"),
        SEARCH_IN(4, "다중 ID 검색 (IN 절 동적 생성)"),
        SELECT_ALL(5, "전체 회원 조회"),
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
            System.out.println("=== 메뉴 (JDBC 동적 쿼리) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("JDBC 동적 쿼리 예제 (StringBuilder)");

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
                case SEARCH_CONDITIONS -> dynamicSearchWithConditions();
                case SEARCH_ORDER -> dynamicSearchWithOrder();
                case UPDATE_SELECTIVE -> dynamicUpdateSelective();
                case SEARCH_IN -> dynamicSearchWithIn();
                case SELECT_ALL -> selectAllMembers();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void dynamicSearchWithConditions() {
        System.out.println();
        System.out.println("[조건 검색] - StringBuilder로 WHERE 절 조립");
        System.out.println("(입력하지 않으면 해당 조건 무시)");

        String name = util.readStringOrNull("이름 (Enter=무시): ");
        String email = util.readStringOrNull("이메일 (Enter=무시): ");
        Integer minAge = util.readIntOrNull("최소 나이 (Enter=무시): ");
        Integer maxAge = util.readIntOrNull("최대 나이 (Enter=무시): ");

        // JDBC: StringBuilder로 SQL 직접 조립
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT id, name, email, age, created_at FROM members");

        List<Object> params = new ArrayList<>();
        List<String> conditions = new ArrayList<>();

        if (name != null && !name.isEmpty()) {
            conditions.add("name LIKE ?");
            params.add("%" + name + "%");
        }
        if (email != null && !email.isEmpty()) {
            conditions.add("email LIKE ?");
            params.add("%" + email + "%");
        }
        if (minAge != null) {
            conditions.add("age >= ?");
            params.add(minAge);
        }
        if (maxAge != null) {
            conditions.add("age <= ?");
            params.add(maxAge);
        }

        // WHERE 절 조립 (조건이 있을 때만)
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ");
            sql.append(String.join(" AND ", conditions));
        }

        sql.append(" ORDER BY id");

        // 생성된 SQL 출력
        System.out.println();
        System.out.println("생성된 SQL:");
        System.out.println("  " + sql);
        System.out.println("  파라미터: " + params);

        List<Member> members = jdbcTemplate.query(sql.toString(), memberRowMapper, params.toArray());
        printMemberList(members);
    }

    private void dynamicSearchWithOrder() {
        System.out.println();
        System.out.println("[정렬 검색] - ORDER BY 동적 생성");
        System.out.println("1. 이름순 | 2. 나이순 | 3. 최신순 | 기타. ID순(기본)");

        int sortChoice = util.readInt("정렬 기준 선택: ");

        // JDBC: switch문으로 직접 분기
        String orderBy = switch (sortChoice) {
            case 1 -> "name ASC";
            case 2 -> "age ASC";
            case 3 -> "created_at DESC";
            default -> "id ASC";
        };

        // 주의: ORDER BY는 PreparedStatement 파라미터로 전달 불가!
        // SQL Injection 방지를 위해 화이트리스트 방식 사용
        String sql = "SELECT id, name, email, age, created_at FROM members ORDER BY " + orderBy;

        System.out.println();
        System.out.println("생성된 SQL:");
        System.out.println("  " + sql);

        List<Member> members = jdbcTemplate.query(sql, memberRowMapper);
        printMemberList(members);
    }

    private void dynamicUpdateSelective() {
        System.out.println();
        System.out.println("[선택적 수정] - SET 절 동적 생성");
        System.out.println("(입력한 필드만 UPDATE)");

        long id = util.readLong("수정할 회원 ID: ");

        // 기존 데이터 조회
        String checkSql = "SELECT id, name, email, age, created_at FROM members WHERE id = ?";
        List<Member> existing = jdbcTemplate.query(checkSql, memberRowMapper, id);
        if (existing.isEmpty()) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        Member member = existing.get(0);
        System.out.println("현재 정보: " + member.name() + " / " + member.age() + "세");

        String name = util.readStringOrNull("새 이름 (Enter=유지): ");
        Integer age = util.readIntOrNull("새 나이 (Enter=유지): ");

        if (name == null && age == null) {
            System.out.println("수정할 내용이 없습니다.");
            return;
        }

        // JDBC: SET 절 직접 조립
        StringBuilder sql = new StringBuilder("UPDATE members SET ");
        List<Object> params = new ArrayList<>();
        List<String> setClauses = new ArrayList<>();

        if (name != null) {
            setClauses.add("name = ?");
            params.add(name);
        }
        if (age != null) {
            setClauses.add("age = ?");
            params.add(age);
        }

        sql.append(String.join(", ", setClauses));
        sql.append(" WHERE id = ?");
        params.add(id);

        System.out.println();
        System.out.println("생성된 SQL:");
        System.out.println("  " + sql);
        System.out.println("  파라미터: " + params);

        int rows = jdbcTemplate.update(sql.toString(), params.toArray());

        if (rows > 0) {
            System.out.println("회원 정보 수정 완료!");
        }
    }

    private void dynamicSearchWithIn() {
        System.out.println();
        System.out.println("[다중 ID 검색] - IN 절 동적 생성");

        String idsInput = util.readString("검색할 ID들 (쉼표로 구분, 예: 1,2,3): ");

        List<Long> ids = Arrays.stream(idsInput.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(Long::parseLong)
            .toList();

        if (ids.isEmpty()) {
            System.out.println("ID를 입력해주세요.");
            return;
        }

        // JDBC: IN 절의 ? 플레이스홀더 직접 생성
        String placeholders = String.join(",", ids.stream().map(i -> "?").toList());
        String sql = "SELECT id, name, email, age, created_at FROM members WHERE id IN (" + placeholders + ") ORDER BY id";

        System.out.println();
        System.out.println("생성된 SQL:");
        System.out.println("  " + sql);
        System.out.println("  파라미터: " + ids);

        List<Member> members = jdbcTemplate.query(sql, memberRowMapper, ids.toArray());
        printMemberList(members);
    }

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");
        String sql = "SELECT id, name, email, age, created_at FROM members ORDER BY id";
        List<Member> members = jdbcTemplate.query(sql, memberRowMapper);
        printMemberList(members);
    }

    private void printMemberList(List<Member> members) {
        System.out.println();
        if (members.isEmpty()) {
            System.out.println("데이터가 없습니다.");
        } else {
            for (Member m : members) {
                System.out.printf("ID: %d, 이름: %s, 이메일: %s, 나이: %d%n",
                    m.id(), m.name(), m.email(), m.age());
            }
        }
        System.out.println("총 " + members.size() + "건");
    }

    private final RowMapper<Member> memberRowMapper = (rs, rowNum) -> new Member(
        rs.getLong("id"),
        rs.getString("name"),
        rs.getString("email"),
        rs.getInt("age"),
        rs.getTimestamp("created_at")
    );

    record Member(Long id, String name, String email, Integer age, Timestamp createdAt) {
    }
}
