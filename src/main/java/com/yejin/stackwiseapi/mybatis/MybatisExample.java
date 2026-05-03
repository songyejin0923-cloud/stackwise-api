package com.yejin.stackwiseapi.mybatis;

import com.yejin.stackwiseapi.mybatis.mapper.MemberXmlMapper;
import com.yejin.stackwiseapi.mybatis.model.Member;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Scanner;

public class MybatisExample {

    private static final String CONFIG_PATH = "mybatis/mybatis-config.xml";
    private final SqlSessionFactory sqlSessionFactory;
    private final Scanner scanner = new Scanner(System.in);

    public MybatisExample() throws IOException {
        InputStream inputStream = Resources.getResourceAsStream(CONFIG_PATH);

        this.sqlSessionFactory = new SqlSessionFactoryBuilder().build(inputStream);
    }

    public static void main(String[] args) {
        try {
            new MybatisExample().run();
        } catch (IOException e) {
            System.out.println("MyBatis 설정 파일을 읽을 수 없습니다.: " + e.getMessage());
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
            System.out.println("=== 메뉴 (순수 Mybatis) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    private void run() {
        System.out.println("순수 Mybatis 예제(Spring X)");

        while (true) {
            MenuAction.printMenu();
            int choice = readInt("선택: ");
            MenuAction action = MenuAction.fromValue(choice);

            if (action == null) {
                System.out.println();
                System.out.println("잘못된 선택입니다");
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

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");

        try (SqlSession session = sqlSessionFactory.openSession()) {
            MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);
            List<Member> members = mapper.findAll();

            if (members.isEmpty()) {
                System.out.println("데이터가 없습니다.");
            } else {
                for (Member m : members) {
                    System.out.printf("ID: %d, 이름: %s, 이메일: %s, 나이: %d%n", m.getId(), m.getName(), m.getEmail(), m.getAge());
                }
            }
            System.out.println("총 " + members.size() + "건");
        }
    }

    private void selectMemberById() {
        System.out.println();
        System.out.println("[회원 검색]");
        long id = readLong("검색할 ID: ");
        try (SqlSession session = sqlSessionFactory.openSession()) {
            MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);
            Member member = mapper.findById(id);

            if (member != null) {
                System.out.println("멤버: " + member);
            } else {
                System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            }
        }
    }

    private void insertMember() {
        System.out.println();
        System.out.println("[회원 등록]");

        String name = readString("이름: ");
        String email = readString("이메일: ");
        int age = readInt("나이: ");

//        Member member = new Member(null, name, email, age, null);
        Member member = Member.builder()
            .name(name)
            .email(email)
            .age(age)
            .build();
        System.out.println("저장 전");
        System.out.println(member);

        try (SqlSession session = sqlSessionFactory.openSession()) {
            MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);
            int rows = mapper.insert(member);
            System.out.println("저장 후");
            System.out.println(member);

            if (rows > 0) {
                session.commit(); // 트랜잭션 커밋(순수 Mybatis는 수동!)
                System.out.println("회원 등록 완료! (ID: " + member.getId() + ")");
            }
        }
    }

    private void updateMember() {
        System.out.println();
        System.out.println("[회원 수정]");

        long id = readLong("수정할 회원 ID: ");

        try (SqlSession session = sqlSessionFactory.openSession()) {
            MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);

            Member existing = mapper.findById(id);
            if (existing == null) {
                System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
                return;
            }
            System.out.println("현재 이름: " + existing.getName() + "/ 나이: " + existing.getAge() + "세");

            String name = readString("새 이름: ");
            int age = readInt("새 나이: ");

            Member member = new Member(id, name, existing.getEmail(), age, null);
            int rows = mapper.update(member);
            System.out.println("업데이트 후 이름: " + member.getName() + " /나이: " + member.getAge() + "세");

            if (rows > 0) {
                session.commit();
                System.out.println("회원 정보 수정 완료");
            }
        }
    }

    private void deleteMember() {
        System.out.println();
        System.out.println("[회원 삭제]");

        long id = readLong("삭제할 회원 ID: ");

        String confirm = readString("정말 삭제하시겠습니까? (y/n): ");
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("삭제가 취소되었습니다.");
            return;
        }

        try (SqlSession session = sqlSessionFactory.openSession()) {
            MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);
            int rows = mapper.delete(id);

            if (rows > 0) {
                session.commit();
                System.out.println("회원 삭제 완료");
            } else {
                System.out.println("삭제된 데이터가 없습니다.");
            }
        }
    }

    public int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.err.println("숫자를 입력해주세요.");
            }
        }
    }

    public String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public long readLong(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Long.parseLong(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.err.println("숫자를 입력해주세요.");
            }
        }
    }

}
