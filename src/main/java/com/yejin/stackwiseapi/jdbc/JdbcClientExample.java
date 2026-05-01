package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@SpringBootApplication
public class JdbcClientExample {

    private final JdbcClient jdbcClient;
    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    public JdbcClientExample(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(JdbcClientExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(JdbcClientExample.class).run();
        }
    }

    enum MenuAction {
        SELECT_ALL(1, "전체 회원 조회"),
        SELECT_BY_ID(2, "회원 검색 (ID)"),
        INSERT(3, "회원 등록"),
        UPDATE(4, "회원 수정"),
        DELETE(5, "회원 삭제"),
        COUNT(6, "회원 수 조회"),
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
            System.out.println("=== 메뉴 (JdbcClient) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("JdbcClient CRUD 연습 프로그램 (Spring 6.1+ 최신 API)");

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
                case COUNT -> countMembers();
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

        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbcClient.sql("""
                INSERT INTO members (name, email, age)
                VALUES (:name, :email, :age)
                """)
            .param("name", name)
            .param("email", email)
            .param("age", age)
            .update(keyHolder);

        if (rows > 0) {
            System.out.println("회원 등록 완료! (ID: " + keyHolder.getKey() + ")");
        }
    }

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");

        List<Member> members = jdbcClient.sql("""
                SELECT id, name, email, age, created_at
                FROM members
                ORDER BY id
                """)
            .query(Member.class)
            .list();

        if (members.isEmpty()) {
            System.out.println("데이터가 없습니다.");
        } else {
            for (Member m : members) {
                System.out.printf("ID: %d 이름: %s 이메일: %s 나이: %d%n", m.id(), m.name(), m.email(), m.age());
            }
        }
    }

    private void selectMemberById() {
        System.out.println();
        System.out.println("[회원 검색]");

        long id = util.readLong("검색할 ID: ");

        Optional<Member> memberOpt = jdbcClient.sql("""
                SELECT id, name, email, age, created_at
                FROM members
                WHERE id = :id
                """)
            .param("id", id)
            .query(Member.class)
            .optional();

        memberOpt.ifPresentOrElse(
            member -> {
                System.out.println("ID: " + member.id());
                System.out.println("이름: " + member.name());
                System.out.println("이메일: " + member.email());
                System.out.println("나이: " + member.age());
                System.out.println("생성일: " + member.createdAt());
            },
            () -> System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.")
        );
    }

    private void updateMember() {
        System.out.println();
        System.out.println("[회원 수정]");

        long id = util.readLong("수정할 회원 id");
        boolean exists = jdbcClient.sql("SELECT COUNT(*) FROM members WHERE id = :id")
            .param("id", id)
            .query(Integer.class)
            .single() > 0;

        if (!exists) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        String name = util.readString("새 이름: ");
        int age = util.readInt("새 나이: ");
        int rows = jdbcClient.sql("UPDATE members SET name = :name, age = :age WHERE id = :id")
            .param("name", name)
            .param("age", age)
            .param("id", id)
            .update();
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

        int rows = jdbcClient.sql("DELETE FROM members WHERE id = :id")
            .param("id", id)
            .update();

        if (rows > 0) {
            System.out.println("회원 삭제 완료!");
        } else {
            System.out.println("삭제된 회원이 없습니다.");
        }
    }

    private void countMembers() {
        System.out.println();
        System.out.println("[회원 수 조회]");

        Integer count = jdbcClient.sql("SELECT COUNT(*) FROM members")
            .query(Integer.class)
            .single();

        System.out.println("총 회원수: " + count + "명");
    }


    // JdbcClient는 Record 필드명과 컬럼명이 일치하면 자동 매핑!
    // (snake_case -> camelCase 자동 변환: created_at -> createdAt)
    record Member(Long id, String name, String email, Integer age, Timestamp createdAt) {
    }
}
