package com.yejin.stackwiseapi.jdbc;


import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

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
//                    case SELECT_BY_ID -> selectMemberById();
//                    case INSERT -> insertMember();
//                    case UPDATE -> updateMember();
//                    case DELETE -> deleteMember();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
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

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록] - JdbcTemplete.query()");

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

    record Member(Long id, String name, String email, Integer age, Timestamp createdAt, Timestamp updatedAt) {

    }
}
