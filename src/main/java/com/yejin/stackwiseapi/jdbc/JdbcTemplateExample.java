package com.yejin.stackwiseapi.jdbc;


import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;

@SpringBootApplication
public class JdbcTemplateExample {

    private final JdbcTemplate jdbcTemplate;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcTemplateExample(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcTemplateExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcTemplateExample.class).run();
        }
    }

    enum MenuAction {
        SELECT_ALL(1, "전체 회원 조회"),
        SELECT_BY_ID(2, "회원 검색 (ID)"),
        INSERT(3, "회원 등록"),
        UPDATE(4, "회원 수정"),
        DELETE(5, "회원 삭제"),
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
            System.out.println("=== 메뉴 (JdbcTemplate) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    private void run() {
        System.out.println("JdbcTemplate CRUD 연습 프로그램");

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
                case SELECT_ALL -> selectAllMembers();
                case SELECT_BY_ID -> selectMemberById();
                case INSERT -> insertMember();
                case UPDATE -> updateMember();
                case DELETE -> deleteMember();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void insertMember() {
        System.out.println();
        System.out.println("[회원 등록]");

        String name = util.readString("이름: ");
        String email = util.readString("이메일: ");
        int age = util.readInt("나이: ");

        String sql = "INSERT INTO members (name, email, age) VALUES (?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setInt(3, age);
            return ps;
        }, keyHolder);

        if (rows > 0) {
            System.out.println("회원 등록 완료! (ID: " + keyHolder.getKey() + ")");
        }
    }

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");

        String sql = "SELECT id, name, email, age, created_at, updated_at FROM members ORDER BY id";

        List<Member> members = jdbcTemplate.query(sql, memberRowMapper);

        if (members.isEmpty()) {
            System.out.println("데이터가 없습니다.");
        } else {
            for (Member m : members) {
                System.out.printf("ID: %d, 이름: %s, 이메일: %s, 나이: %d%n",
                    m.id(), m.name(), m.email(), m.age()
                );
            }
        }
    }

    private void selectMemberById() {
        System.out.println();
        System.out.println("[회원 검색]");

        long id = util.readLong("검색할 ID: ");

        String sql = "SELECT id, name, email, age, created_at, updated_at FROM members WHERE id = ?";

        try {
            Member member = jdbcTemplate.queryForObject(sql, memberRowMapper, id);
            System.out.println("ID: " + member.id());
            System.out.println("이름: " + member.name());
            System.out.println("이메일: " + member.email());
            System.out.println("나이: " + member.age());
            System.out.println("생성일: " + member.createdAt());
        } catch (Exception e) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
        }
    }

    private void updateMember() {
        System.out.println();
        System.out.println("[회원 수정]");

        long id = util.readLong("수정 회원 id: ");

        String countSql = "SELECT COUNT(*) FROM members WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(countSql, Integer.class, id);
        if (count == null || count == 0) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        String name = util.readString("새 이름: ");
        int age = util.readInt("새 나이: ");

        String sql = "UPDATE members SET name = ?, age= ? WHERE id = ?";

        int rows = jdbcTemplate.update(sql, name, age, id);

        if (rows > 0) {
            System.out.println("회원 정보 수정 완료!");
        }
    }

    private void deleteMember() {
        System.out.println();
        System.out.println("[회원 삭제]");

        long id = util.readLong("삭제할 회원 ID: ");

        String confirm = util.readString("정말 삭제하시겠습니까? (y/n): ");
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("삭제가 취소되었습니다.");
            return;
        }

        String sql = "DELETE FROM members WHERE id = ?";

        int rows = jdbcTemplate.update(sql, id);

        if (rows > 0) {
            System.out.println("회원 삭제 완료!");
        } else {
            System.out.println("삭제된 데이터가 없습니다.");
        }
    }

    private final RowMapper<Member> memberRowMapper = (rs, rowNum) -> new Member(
        rs.getLong("id"),
        rs.getString("name"),
        rs.getString("email"),
        rs.getInt("age"),
        rs.getTimestamp("created_at"),
        rs.getTimestamp("updated_at")
    );

    record Member(Long id, String name, String email, Integer age, Timestamp createdAt, Timestamp updatedAt) {


    }
}
