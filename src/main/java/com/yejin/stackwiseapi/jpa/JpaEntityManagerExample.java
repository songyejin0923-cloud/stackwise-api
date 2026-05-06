package com.yejin.stackwiseapi.jpa;

import com.yejin.stackwiseapi.jpa.entity.Member;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Scanner;

/**
 * JPA EntityManager 직접 사용 예제
 *
 * <pre>
 * ============================================================
 * JPA의 핵심 장점: DB 독립성 (Database Independence)
 * ============================================================
 *
 * JDBC/MyBatis에서는 DB마다 SQL 문법이 다릅니다:
 *
 * [페이지네이션 예시]
 * - MySQL:      SELECT * FROM members LIMIT 10 OFFSET 0
 * - PostgreSQL: SELECT * FROM members LIMIT 10 OFFSET 0  (동일하지만...)
 * - Oracle:     SELECT * FROM (SELECT m.*, ROWNUM rn FROM members m WHERE ROWNUM &lt;= 10) WHERE rn &gt; 0
 * - SQL Server: SELECT * FROM members ORDER BY id OFFSET 0 ROWS FETCH NEXT 10 ROWS ONLY
 *
 * [자동 증가 ID]
 * - MySQL:      AUTO_INCREMENT
 * - PostgreSQL: SERIAL 또는 IDENTITY
 * - Oracle:     SEQUENCE + TRIGGER
 *
 * [문자열 연결]
 * - MySQL:      CONCAT(a, b) 또는 ||
 * - PostgreSQL: a || b
 * - Oracle:     a || b 또는 CONCAT(a, b)
 *
 * [Boolean 타입]
 * - MySQL:      TINYINT(1) - 0/1
 * - PostgreSQL: BOOLEAN - true/false
 * - Oracle:     NUMBER(1) 또는 CHAR(1)
 *
 * ============================================================
 * JPA 사용 시: 동일한 Java 코드로 모든 DB에서 동작!
 * ============================================================
 *
 * persistence.xml의 hibernate.dialect만 변경하면 됩니다:
 * - MySQL:      org.hibernate.dialect.MySQLDialect
 * - PostgreSQL: org.hibernate.dialect.PostgreSQLDialect
 * - SQL Server: org.hibernate.dialect.SQLServerDialect
 * - Oracle:     org.hibernate.dialect.OracleDialect
 * - H2:         org.hibernate.dialect.H2Dialect
 *
 * JPA가 알아서 각 DB에 맞는 SQL을 생성합니다!
 * </pre>
 */
public class JpaEntityManagerExample {

    // persistence.xml에서 설정한 persistence-unit 이름
    // "mysql-pu" / "postgres-pu" / "mssql-pu" 중 선택
    private static final String PERSISTENCE_UNIT = "mysql-pu";
//    private static final String PERSISTENCE_UNIT = "postgres-pu";
//    private static final String PERSISTENCE_UNIT = "mssql-pu";

    private EntityManagerFactory emf;
    private Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        JpaEntityManagerExample app = new JpaEntityManagerExample();
        app.run();
    }

    public void run() {
        System.out.println("JPA EntityManager CRUD 예제");
        System.out.println("사용 중인 Persistence Unit: " + PERSISTENCE_UNIT);
        System.out.println();

        // EntityManagerFactory 생성 (애플리케이션당 1개)
        emf = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT);

        try {
            while (true) {
                printMenu();
                int choice = readInt("선택: ");

                switch (choice) {
                    case 1 -> selectAllMembers();
                    case 2 -> selectMemberById();
                    case 3 -> insertMember();
                    case 4 -> updateMember();
                    case 5 -> deleteMember();
                    case 6 -> jpqlExample();
                    case 0 -> {
                        System.out.println("\n프로그램을 종료합니다.");
                        return;
                    }
                    default -> System.out.println("\n잘못된 선택입니다.");
                }
            }
        } finally {
            // EntityManagerFactory 종료
            if (emf != null) {
                emf.close();
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== 메뉴 ===");
        System.out.println("1. 전체 회원 조회");
        System.out.println("2. 회원 검색 (ID)");
        System.out.println("3. 회원 등록");
        System.out.println("4. 회원 수정");
        System.out.println("5. 회원 삭제");
        System.out.println("6. JPQL 예제");
        System.out.println("0. 종료");
    }

    // ==================== CREATE ====================
    private void insertMember() {
        System.out.println("\n[회원 등록]");

        String name = readString("이름: ");
        String email = readString("이메일: ");
        int age = readInt("나이: ");

        // EntityManager 생성 (트랜잭션 단위로 생성/종료)
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();  // 트랜잭션 시작

            // 엔티티 생성 및 저장
            // JPA가 DB에 맞는 INSERT SQL을 자동 생성!
            // MySQL: INSERT INTO jpa_members (name, email, age, created_at) VALUES (?, ?, ?, ?)
            // PostgreSQL: INSERT INTO jpa_members (name, email, age, created_at) VALUES ($1, $2, $3, $4)
            Member member = new Member(name, email, age);
            em.persist(member);  // 영속성 컨텍스트에 저장

            tx.commit();  // 트랜잭션 커밋 → 실제 DB에 INSERT

            System.out.println("회원 등록 완료! (ID: " + member.getId() + ")");

        } catch (Exception e) {
            tx.rollback();
            System.err.println("등록 실패: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    // ==================== READ (전체) ====================
    private void selectAllMembers() {
        System.out.println("\n[전체 회원 목록]");

        EntityManager em = emf.createEntityManager();

        try {
            // JPQL (Java Persistence Query Language) 사용
            // SQL이 아닌 엔티티 기반 쿼리!
            // JPA가 DB에 맞는 SQL로 변환해줌
            TypedQuery<Member> query = em.createQuery(
                "SELECT m FROM Member m ORDER BY m.id", Member.class);
            List<Member> members = query.getResultList();

            if (members.isEmpty()) {
                System.out.println("데이터가 없습니다.");
            } else {
                for (Member member : members) {
                    System.out.printf("ID: %d, 이름: %s, 이메일: %s, 나이: %d%n",
                        member.getId(),
                        member.getName(),
                        member.getEmail(),
                        member.getAge());
                }
            }

        } finally {
            em.close();
        }
    }

    // ==================== READ (단건) ====================
    private void selectMemberById() {
        System.out.println("\n[회원 검색]");

        long id = readLong("검색할 ID: ");

        EntityManager em = emf.createEntityManager();

        try {
            // find(): 기본키로 엔티티 조회
            // JPA가 DB에 맞는 SELECT SQL을 자동 생성!
            Member member = em.find(Member.class, id);

            if (member != null) {
                System.out.println("ID: " + member.getId());
                System.out.println("이름: " + member.getName());
                System.out.println("이메일: " + member.getEmail());
                System.out.println("나이: " + member.getAge());
                System.out.println("생성일: " + member.getCreatedAt());
            } else {
                System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
            }

        } finally {
            em.close();
        }
    }

    // ==================== UPDATE ====================
    private void updateMember() {
        System.out.println("\n[회원 수정]");

        long id = readLong("수정할 회원 ID: ");

        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            // 먼저 엔티티 조회
            Member member = em.find(Member.class, id);

            if (member == null) {
                System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
                tx.rollback();
                return;
            }

            String name = readString("새 이름: ");
            int age = readInt("새 나이: ");

            // 엔티티 수정 → JPA가 변경 감지(Dirty Checking)!
            // 별도의 UPDATE 호출 없이 엔티티만 수정하면 됨
            // 커밋 시점에 JPA가 자동으로 UPDATE SQL 생성
            member.setName(name);
            member.setAge(age);

            tx.commit();  // 변경 감지 → UPDATE SQL 실행

            System.out.println("회원 정보 수정 완료!");

        } catch (Exception e) {
            tx.rollback();
            System.err.println("수정 실패: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    // ==================== DELETE ====================
    private void deleteMember() {
        System.out.println("\n[회원 삭제]");

        long id = readLong("삭제할 회원 ID: ");

        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            Member member = em.find(Member.class, id);

            if (member == null) {
                System.out.println("ID " + id + "인 회원을 찾을 수 없습니다.");
                tx.rollback();
                return;
            }

            String confirm = readString("정말 삭제하시겠습니까? (y/n): ");
            if (!confirm.equalsIgnoreCase("y")) {
                System.out.println("삭제가 취소되었습니다.");
                tx.rollback();
                return;
            }

            // 엔티티 삭제
            // JPA가 DB에 맞는 DELETE SQL 자동 생성
            em.remove(member);

            tx.commit();

            System.out.println("회원 삭제 완료!");

        } catch (Exception e) {
            tx.rollback();
            System.err.println("삭제 실패: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    // ==================== JPQL 예제 ====================
    private void jpqlExample() {
        System.out.println("\n[JPQL 예제 - DB 독립적인 쿼리]");

        EntityManager em = emf.createEntityManager();

        try {
            // 1. 조건 검색
            System.out.println("\n--- 나이가 20 이상인 회원 ---");
            List<Member> adults = em.createQuery(
                    "SELECT m FROM Member m WHERE m.age >= :age", Member.class)
                .setParameter("age", 20)
                .getResultList();

            for (Member m : adults) {
                System.out.println(m);
            }

            // 2. 페이지네이션 - JPA가 DB에 맞게 SQL 생성!
            // MySQL: LIMIT ? OFFSET ?
            // PostgreSQL: LIMIT ? OFFSET ?
            // Oracle: ROWNUM 기반 서브쿼리
            // SQL Server: OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            System.out.println("\n--- 페이지네이션 (첫 2명) ---");
            List<Member> page = em.createQuery(
                    "SELECT m FROM Member m ORDER BY m.id", Member.class)
                .setFirstResult(0)   // offset
                .setMaxResults(2)    // limit
                .getResultList();

            for (Member m : page) {
                System.out.println(m);
            }

            // 3. 집계 함수
            System.out.println("\n--- 평균 나이 ---");
            Double avgAge = em.createQuery(
                    "SELECT AVG(m.age) FROM Member m", Double.class)
                .getSingleResult();
            System.out.println("평균 나이: " + avgAge);

        } finally {
            em.close();
        }
    }

    // ==================== 유틸리티 메서드 ====================
    private String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private int readInt(String prompt) {
        System.out.print(prompt);
        int value = scanner.nextInt();
        scanner.nextLine();
        return value;
    }

    private long readLong(String prompt) {
        System.out.print(prompt);
        long value = scanner.nextLong();
        scanner.nextLine();
        return value;
    }
}
