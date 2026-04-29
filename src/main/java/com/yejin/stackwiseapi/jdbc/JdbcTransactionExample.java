package com.yejin.stackwiseapi.jdbc;

import java.sql.*;
import java.util.Scanner;

public class JdbcTransactionExample {
    private static final String URL = "jdbc:mysql://localhost:3306/stackwise-db?serverTimezone=Asia/Seoul";
    private final static String USER = System.getenv("MYSQL_USER");
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD");

    private final Scanner scanner = new Scanner(System.in);

    enum MenuAction {
        SHOW_ACCOUNTS(1, "전체 계좌 조회"),
        TRANSFER_WITH_TX(2, "계좌 이체 (트랜젝션 o)"),
        TRANSFER_WITHOUT_TX(3, "계좌 이체 (트랜젝션 x)"),
        RESET_ACCOUNTS(4, "계좌 전액 초기화"),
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
            System.out.println("=== 메뉴 ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public static void main(String[] args) {
        JdbcTransactionExample app = new JdbcTransactionExample();
        app.run();
    }

    private void run() {
        System.out.println("JDBC 트랜젝션 연습(계좌이체)");

        while (true) {
            MenuAction.printMenu();
            int choice = readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println();
                System.err.println("잘못된 선택입니다. 다시 시도하세요.");
                continue;
            }

            switch (action) {
                case SHOW_ACCOUNTS -> showAllAccounts();
                case TRANSFER_WITH_TX -> transferWithTransaction();
                case TRANSFER_WITHOUT_TX -> transferWithoutTransaction();
                case RESET_ACCOUNTS -> resetAccounts();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    return;
                }
            }
        }
    }

    private void showAllAccounts() {
        System.out.println();
        System.out.println("[전체 계좌 현황]");

        String sql = "SELECT id, owner_name, balance FROM accounts ORDER BY id";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql);
        ) {
            long totalBalance = 0;

            while (rs.next()) {
                long balance = rs.getLong("balance");
                totalBalance += balance;
                System.out.printf("ID: %d, 예금주: %s, 잔액: %,d원%n",
                    rs.getLong("id"),
                    rs.getString("owner_name"),
                    balance
                );
            }
            System.out.printf("총 합계: %,d%n", totalBalance);

        } catch (SQLException e) {
            System.err.println("조회 실패: " + e.getMessage());

        }
    }

    // ==================== 트랜잭션 O (안전) ====================
    private void transferWithTransaction() {
        System.out.println();
        System.out.println("[계좌 이체 - 트랜잭션 사용]");
        System.out.println("(출금 -> 입금이 하나의 트랜잭션으로 처리됨)");

        long fromId = readLong("출금 계좌 ID: ");
        long toId = readLong("입금 계좌 ID: ");
        long amount = readLong("이체 금액: ");

        Connection conn = null;
        try {
            conn = getConnection();

            // 트랜잭션 시작: Auto-commit 비활성화
            conn.setAutoCommit(false);
            System.out.println();
            System.out.println("트랜잭션 시작 (setAutoCommit(false))");

            // 1단계: 출금 계좌에서 차감
            System.out.println("1. 출금 계좌에서 " + amount + "원 차감 시도...");
            String withdrawSql = "UPDATE accounts SET balance = balance - ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(withdrawSql)) {
                pstmt.setLong(1, amount);
                pstmt.setLong(2, fromId);
                pstmt.executeUpdate(); //이게없으면실행이안됨이...
            }
            System.out.println("   -> 출금 완료 (아직 커밋 안됨)");

            // 잔액 체크 (마이너스면 에러)
            String checkSql = "SELECT balance FROM accounts WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                pstmt.setLong(1, fromId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next() && rs.getLong("balance") < 0) {
                        throw new SQLException("잔액 부족! 현재 잔액: " + rs.getLong("balance") + "원");
                    }
                }
            }

            // 2단계: 입금 계좌에 추가
            System.out.println("2. 입금 계좌에 " + amount + "원 추가 시도...");
            String depositSql = "UPDATE accounts SET balance = balance + ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(depositSql)) {
                pstmt.setLong(1, amount);
                pstmt.setLong(2, toId);
                pstmt.executeUpdate();
            }
            System.out.println("   -> 입금 완료 (아직 커밋 안됨)");

            // 3단계: 이체 내역 기록
            System.out.println("3. 이체 내역 기록...");
            String historySql = "INSERT INTO transfer_history (from_account_id, to_account_id, amount, status) VALUES (?, ?, ?, 'SUCCESS')";
            try (PreparedStatement pstmt = conn.prepareStatement(historySql)) {
                pstmt.setLong(1, fromId);
                pstmt.setLong(2, toId);
                pstmt.setLong(3, amount);
                pstmt.executeUpdate();
            }
            System.out.println("   -> 내역 기록 완료");

            // 모든 작업 성공 -> 커밋
            conn.commit();
            System.out.println();
            System.out.println("트랜잭션 커밋 완료! (모든 변경사항이 DB에 반영됨)");

        } catch (SQLException e) {
            // 에러 발생 -> 롤백
            System.err.println();
            System.err.println("에러 발생: " + e.getMessage());

            if (conn != null) {
                try {
                    conn.rollback();
                    System.out.println("트랜잭션 롤백 완료! (모든 변경사항이 취소됨)");
                    System.out.println("   -> 출금 계좌 잔액 복원됨");
                    System.out.println("   -> 데이터 일관성 유지됨");
                } catch (SQLException rollbackEx) {
                    System.err.println("롤백 실패: " + rollbackEx.getMessage());
                }
            }

        } finally {
            // 연결 반환 전 auto-commit 복원
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // ==================== 트랜잭션 X (위험!) ====================
    private void transferWithoutTransaction() {
        System.out.println();
        System.out.println("[계좌 이체 - 트랜잭션 미사용]");
        System.out.println("(출금과 입금이 각각 별도로 커밋됨 - 위험!)");
        System.out.println("※ 잔액보다 큰 금액 입력 시 마이너스 잔액 발생!");

        long fromId = readLong("출금 계좌 ID: ");
        long toId = readLong("입금 계좌 ID: ");
        long amount = readLong("이체 금액: ");

        try (Connection conn = getConnection()) {
            // Auto-commit이 기본값(true)이므로 각 UPDATE가 즉시 커밋됨

            // 1단계: 출금 (즉시 커밋!)
            System.out.println();
            System.out.println("1. 출금 계좌에서 차감... (즉시 커밋됨!)");
            String withdrawSql = "UPDATE accounts SET balance = balance - ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(withdrawSql)) {
                pstmt.setLong(1, amount);
                pstmt.setLong(2, fromId);
                pstmt.executeUpdate();
            }
            System.out.println("   -> 출금 완료 & 커밋됨 (이미 DB에 반영!)");

            // 잔액 체크 (마이너스면 에러) - 하지만 이미 커밋됨!
            String checkSql = "SELECT balance FROM accounts WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                pstmt.setLong(1, fromId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next() && rs.getLong("balance") < 0) {
                        throw new SQLException("잔액 부족! 현재 잔액: " + rs.getLong("balance") + "원 (이미 마이너스!)");
                    }
                }
            }

            // 2단계: 입금 (여기까지 안 오면 돈이 사라짐!)
            System.out.println("2. 입금 계좌에 추가...");
            String depositSql = "UPDATE accounts SET balance = balance + ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(depositSql)) {
                pstmt.setLong(1, amount);
                pstmt.setLong(2, toId);
                pstmt.executeUpdate();
            }
            System.out.println("   -> 입금 완료 & 커밋됨");

            System.out.println();
            System.out.println("이체 완료!");

        } catch (SQLException e) {
            System.err.println();
            System.err.println("에러 발생: " + e.getMessage());
            System.err.println("문제: 출금은 이미 커밋됨! 롤백 불가!");
            System.err.println("   -> 잔액이 마이너스가 됨 (데이터 불일치)");
            System.err.println("   -> 1번 메뉴로 확인해보세요!");
            System.err.println("   -> 이것이 트랜잭션이 필요한 이유입니다.");
        }
    }

    private void resetAccounts() {
        System.out.println();
        System.out.println("[계좌 잔액 초기화]");

        String sql = """
            UPDATE accounts SET balance = CASE id
                WHEN 1 THEN 100000
                WHEN 2 THEN 50000
                WHEN 3 THEN 30000
            END
            WHERE id IN (1, 2, 3)
            """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate(sql);
            System.out.println("계좌 잔액이 초기값으로 복원 되었습니다.");
            System.out.println("   홍길동: 100,000원 / 김영희: 50,000원 / 이철수: 30,000원");
        } catch (SQLException e) {
            System.err.println("초기화 실패: " + e.getMessage());
        }
    }

    // ==================== 유틸리티 ====================
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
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

    private long readLong(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Long.parseLong(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("숫자를 입력해주세요.");
            }
        }
    }
}
