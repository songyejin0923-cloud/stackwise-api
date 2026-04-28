package com.yejin.stackwiseapi.jdbc;

import java.sql.*;
import java.util.Scanner;

public class JdbcExample {

    private static final String URL = "jdbc:mysql://localhost:3306/stackwise-db?serverTimezone=Asia/Seoul";
    private final static String USER = "yejin";
    private static final String PASSWORD = "secret";

    private final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        JdbcExample app = new JdbcExample();
        app.run();
    }

    private void run() {
        System.out.println("JDBC CRUD 연습프로그램");

        while (true) {
            printMenu();
            int choice = readInt("선택: ");

            switch (choice) {
                case 1 -> selectAllMembers();
                case 2 -> selectMemberById();
                case 3 -> insertMember();
                case 4 -> updateMember();
                case 5 -> deleteMember();
                case 0 -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    return;
                }
                default -> {
                    System.out.println();
                    System.err.println("잘못된 선택입니다. 다시 시도하세요.");
                }
            }
        }
    }

    private void insertMember() {
        System.out.println();
        System.out.println("[회원등록]");

        String name = readString("이름: ");
        String email = readString("이메일: ");
        int age = readInt("나이: ");

        String sql = "INSERT INTO members (name, email, age) VALUES (?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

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
            System.err.println("등록실패: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void selectAllMembers() {

    }

    private void selectMemberById() {

    }

    private void updateMember() {
    }

    private void deleteMember() {
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== 메뉴 ===");
        System.out.println("1. 전체 회원 조회");
        System.out.println("2. 회원 검색 (ID)");
        System.out.println("3. 회원 등록");
        System.out.println("4. 회원 수정");
        System.out.println("5. 회원 삭제");
        System.out.println("0. 종료");
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.err.println("숫자를 입력해주세요.");
            }
        }
    }

    private String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
