package com.yejin.stackwiseapi.jdbc;

import com.yejin.stackwiseapi.jdbc.util.JdbcConnectionUtil;

import java.sql.*;

/**
 * JDBC CRUD 연습 예제 클래스
 * <pre>
 * <font color="green"><b>송예진</b> 천재</font>
 * </pre>
 * @since 2026-04-29
 * @author 송예진
 */
public class JdbcExample {

    private final JdbcConnectionUtil util = new JdbcConnectionUtil();

    enum MenuAction {
        SELECT_ALL(1, "전체 회원 조회"),
        SELECT_BY_ID(2, "회원 검색"),
        INSERT(3, "회원 등록"),
        UPDATE(4, "회원 수정"),
        DELETE(5, "회원 삭제"),
        EXIT(6, "종료");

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
            System.out.println("=== 메뉴 ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public static void main(String[] args) {
        JdbcExample app = new JdbcExample();
        app.run();
    }

    private void run() {
        System.out.println("JDBC CRUD 연습프로그램");

        while (true) {
            MenuAction.printMenu();
            int choice = util.readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println();
                System.err.println("잘못된 선택입니다. 다시 시도하세요.");
                continue;
            }

            switch (action) {
                case SELECT_ALL-> selectAllMembers();
                case SELECT_BY_ID -> selectMemberById();
                case INSERT -> insertMember();
                case UPDATE -> updateMember();
                case DELETE -> deleteMember();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    return;
                }
            }
        }
    }

    private void insertMember() {
        System.out.println();
        System.out.println("[회원등록]");

        String name = util.readString("이름: ");
        String email = util.readString("이메일: ");
        int age = util.readInt("나이: ");

        String sql = "INSERT INTO members (name, email, age) VALUES (?, ?, ?)";

        try (Connection conn = util.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
        ) {
            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setInt(3, age);

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        System.out.println("회원 등록 완료!(ID: " + generatedKeys.getLong(1) + ")");
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("등록 실패: " + e.getMessage());
        }
    }

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");

        String sql = "SELECT id, name, email, age, created_at FROM members ORDER BY id";

        try (Connection conn = util.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)
        ) {
            boolean hasData = false;
            while (rs.next()) {
                hasData = true;
                System.out.printf(
                    "ID: %d, 이름: %s, 이메일: %s, 나이: %d%n",
                    rs.getLong("id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getInt("age")
                );
            }

            if (!hasData) {
                System.out.println("데이터가 없습니다.");
            }

        } catch (SQLException e) {
            System.err.println("조회 실패: " + e.getMessage());
        }
    }

    private void selectMemberById() {
        System.out.println();
        System.out.println("[회원검색]");

        long id = util.readLong("검색할 ID: ");

        String sql = "SELECT id, name, email, age, created_at FROM members WHERE id = ?";

        try (Connection conn = util.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
        ) {
            pstmt.setLong(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("ID: " + rs.getLong("id"));
                    System.out.println("이름: " + rs.getString("name"));
                    System.out.println("이메일: " + rs.getString("email"));
                    System.out.println("나이: " + rs.getInt("age"));
                    System.out.println("생성일: " + rs.getTimestamp("created_at"));
                } else {
                    System.out.println("ID: " + id + "인 회원을 찾을 수 없습니다.");
                }
            }
        } catch (SQLException e) {
            System.err.println("조회 실패: " + e.getMessage());
        }
    }

    private void updateMember() {
        System.out.println();
        System.out.println("[회원수정]");

        long id = util.readLong("수정할 회원 ID: ");

        if (!memberExist(id)) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        String name = util.readString("새 이름: ");
        int age = util.readInt("새 나이: ");

        String sql = "UPDATE members SET name = ?, age = ? WHERE id = ?";

        try (
            Connection conn = util.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setString(1, name);
            pstmt.setInt(2, age);
            pstmt.setLong(3, id);


            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("회원 정보 수정 완료");
            } else {
                System.out.println("수정된 데이터가 없습니다.");
            }
        } catch (SQLException e) {
            System.out.println("수정 실패: " + e.getMessage());
        }
    }

    private void deleteMember() {
        System.out.println();
        System.out.println("[회원 삭제]");

        long id = util.readLong("삭제할 회원 ID: ");

        if (!memberExist(id)) {
            System.out.println("ID: " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        String confirm = util.readString("정말 삭제하시겠습니까? (y/n): ");
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("삭제가 취소되었습니다.");
            return;
        }

        // TODO: 숙제 - 혼자 해보기(hint: update와 비슷함)

        String sql = "DELETE FROM members WHERE id = ?";

        try (
            Connection conn = util.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setLong(1, id);


            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("회원 정보 삭제 완료");
            } else {
                System.out.println("삭제된 데이터가 없습니다.");
            }
        } catch (SQLException e) {
            System.out.println("삭제 실패: " + e.getMessage());
        }

    }

    private boolean memberExist(long id) {
        String sql = "SELECT 1 FROM members WHERE id =?";

        try (
            Connection conn = util.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)
        ) {
            pstmt.setLong(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                return true;
            }
        } catch (SQLException e) {
            return false;
        }
    }

}
