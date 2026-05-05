package com.yejin.stackwiseapi.mybatis;

import com.yejin.stackwiseapi.mybatis.dto.MemberSearchCondition;
import com.yejin.stackwiseapi.mybatis.mapper.MemberXmlMapper;
import com.yejin.stackwiseapi.mybatis.model.Member;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * MyBatis XML 방식 + 동적 쿼리 예제
 * <pre>
 * 실행 전 필수: resources/sql/schema.sql 실행
 *
 * XML 방식 특징:
 * - 복잡한 동적 쿼리에 강력
 * - SQL과 Java 코드 분리
 * - 동적 SQL 태그 지원: if, choose, where, set, foreach, trim
 *
 * 동적 SQL 태그:
 * - {@literal <if>}: 조건부 SQL 포함
 * - {@literal <choose>/<when>/<otherwise>}: switch문처럼 동작
 * - {@literal <where>}: WHERE 절 자동 처리 (AND/OR 접두사 제거)
 * - {@literal <set>}: UPDATE SET 절 자동 처리 (콤마 제거)
 * - {@literal <foreach>}: IN 절, 배치 INSERT 등
 * - {@literal <trim>}: 접두사/접미사 커스텀 처리
 * - {@literal <sql>/<include>}: 재사용 가능한 SQL 조각
 *
 * 실행 방법:
 * 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
 * 2. schema.sql 내용 복사하여 실행
 * 3. 이 클래스의 main 메서드 직접 실행
 * </pre>
 */
@SpringBootApplication
public class MybatisDynamicQueryExample {

    private final MemberXmlMapper memberMapper;
    private final Scanner scanner = new Scanner(System.in);

    public MybatisDynamicQueryExample(MemberXmlMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MybatisDynamicQueryExample.class)
            .web(WebApplicationType.NONE)
            .run(args)) {
            ctx.getBean(MybatisDynamicQueryExample.class).run();
        }
    }

    enum MenuAction {
        SEARCH_IF(1, "조건 검색 (<if> + <where>)"),
        SEARCH_CHOOSE(2, "정렬 검색 (<choose>/<when>)"),
        UPDATE_SET(3, "선택적 수정 (<set>)"),
        SEARCH_FOREACH(4, "다중 ID 검색 (<foreach> IN)"),
        BATCH_INSERT(5, "배치 등록 (<foreach> INSERT)"),
        SELECT_ALL(6, "전체 회원 조회"),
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
            System.out.println("=== 메뉴 (MyBatis 동적 쿼리) ===");
            for (MenuAction action : values()) {
                System.out.println(action.value + ". " + action.label);
            }
        }
    }

    public void run() {
        System.out.println("MyBatis 동적 쿼리 예제 (XML 방식)");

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
                case SEARCH_IF -> dynamicSearchWithIf();
                case SEARCH_CHOOSE -> dynamicSearchWithChoose();
                case UPDATE_SET -> dynamicUpdateWithSet();
                case SEARCH_FOREACH -> dynamicSearchWithForeach();
                case BATCH_INSERT -> batchInsertWithForeach();
                case SELECT_ALL -> selectAllMembers();
                case EXIT -> {
                    System.out.println();
                    System.out.println("프로그램을 종료합니다.");
                    System.exit(0);
                }
            }
        }
    }

    private void dynamicSearchWithIf() {
        System.out.println();
        System.out.println("[조건 검색] - <if> + <where> 태그");
        System.out.println("(입력하지 않으면 해당 조건 무시)");

        String name = readStringOrNull("이름 (Enter=무시): ");
        String email = readStringOrNull("이메일 (Enter=무시): ");
        Integer minAge = readIntOrNull("최소 나이 (Enter=무시): ");
        Integer maxAge = readIntOrNull("최대 나이 (Enter=무시): ");

        MemberSearchCondition condition = MemberSearchCondition.builder()
            .name(name)
            .email(email)
            .minAge(minAge)
            .maxAge(maxAge)
            .build();

        System.out.println();
        System.out.println("생성된 조건: " + condition);

        List<Member> members = memberMapper.searchWithCondition(condition);
        printMemberList(members);
    }

    private void dynamicSearchWithChoose() {
        System.out.println();
        System.out.println("[정렬 검색] - <choose>/<when>/<otherwise> 태그");
        System.out.println("1. 이름순 | 2. 나이순 | 3. 최신순 | 기타. ID순(기본)");

        int sortChoice = readInt("정렬 기준 선택: ");
        String orderBy = switch (sortChoice) {
            case 1 -> "name";
            case 2 -> "age";
            case 3 -> "created_at";
            default -> "id";
        };

        MemberSearchCondition condition = MemberSearchCondition.builder()
            .orderBy(orderBy)
            .build();

        List<Member> members = memberMapper.searchWithOrder(condition);
        printMemberList(members);
    }

    private void dynamicUpdateWithSet() {
        System.out.println();
        System.out.println("[선택적 수정] - <set> 태그");
        System.out.println("(입력한 필드만 UPDATE)");

        long id = readLong("수정할 회원 ID: ");

        Member existing = memberMapper.findById(id);
        if (existing == null) {
            System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            return;
        }

        System.out.println("현재 정보: " + existing.getName() + " / " + existing.getAge() + "세");

        String name = readStringOrNull("새 이름 (Enter=유지): ");
        Integer age = readIntOrNull("새 나이 (Enter=유지): ");

        if (name == null && age == null) {
            System.out.println("수정할 내용이 없습니다.");
            return;
        }

        Member updateMember = new Member();
        updateMember.setId(id);
        updateMember.setName(name);
        updateMember.setAge(age);

        int rows = memberMapper.updateSelective(updateMember);

        if (rows > 0) {
            System.out.println("회원 정보 수정 완료!");
            Member updated = memberMapper.findById(id);
            System.out.println("수정 후: " + updated.getName() + " / " + updated.getAge() + "세");
        }
    }

    private void dynamicSearchWithForeach() {
        System.out.println();
        System.out.println("[다중 ID 검색] - <foreach> IN 절");

        String idsInput = readString("검색할 ID들 (쉼표로 구분, 예: 1,2,3): ");

        List<Long> ids = Arrays.stream(idsInput.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(Long::parseLong)
            .toList();

        if (ids.isEmpty()) {
            System.out.println("ID를 입력해주세요.");
            return;
        }

        List<Member> members = memberMapper.findByIds(ids);
        printMemberList(members);
    }

    private void batchInsertWithForeach() {
        System.out.println();
        System.out.println("[배치 등록] - <foreach> 다중 INSERT");

        int count = readInt("등록할 회원 수: ");
        if (count <= 0 || count > 10) {
            System.out.println("1~10 사이의 숫자를 입력해주세요.");
            return;
        }

        List<Member> members = new java.util.ArrayList<>();
        for (int i = 1; i <= count; i++) {
            System.out.println();
            System.out.println("--- " + i + "번째 회원 ---");
            String name = readString("이름: ");
            String email = readString("이메일: ");
            int age = readInt("나이: ");
            members.add(new Member(null, name, email, age, null));
        }

        int rows = memberMapper.batchInsert(members);
        System.out.println();
        System.out.println(rows + "명의 회원이 등록되었습니다!");
    }

    private void selectAllMembers() {
        System.out.println();
        System.out.println("[전체 회원 목록]");
        List<Member> members = memberMapper.findAll();
        printMemberList(members);
    }

    private void printMemberList(List<Member> members) {
        System.out.println();
        if (members.isEmpty()) {
            System.out.println("데이터가 없습니다.");
        } else {
            for (Member m : members) {
                System.out.printf("ID: %d, 이름: %s, 이메일: %s, 나이: %d%n",
                    m.getId(), m.getName(), m.getEmail(), m.getAge());
            }
        }
        System.out.println("총 " + members.size() + "건");
    }

    private String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String readStringOrNull(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? null : input;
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

    private Integer readIntOrNull(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) return null;
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return null;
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
