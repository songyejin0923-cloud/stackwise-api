# JDBC 발전 과정 (구버전 → 최신버전)

## 1. 순수 JDBC (JdbcExample.java) - 가장 오래된 방식

```java
// 모든 것을 직접 관리해야 함
try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
     PreparedStatement pstmt = conn.prepareStatement(sql)) {

    pstmt.setString(1, name);
    pstmt.setString(2, email);
    ResultSet rs = pstmt.executeQuery();

    while (rs.next()) {
        rs.getString("name");  // 직접 추출
    }
} catch (SQLException e) {
    // 예외 처리 직접
}
```

**특징:**
- `Connection`, `PreparedStatement`, `ResultSet` 직접 관리
- `try-with-resources`로 리소스 닫기 필수
- `SQLException` 체크 예외 처리 필수
- 반복 코드가 많음 (boilerplate)

---

## 2. 순수 JDBC + 트랜잭션 (JdbcTransactionExample.java)

```java
Connection conn = getConnection();
conn.setAutoCommit(false);  // 트랜잭션 시작

try {
    // 출금
    pstmt.executeUpdate();
    // 입금
    pstmt.executeUpdate();

    conn.commit();  // 성공 시 커밋
} catch (SQLException e) {
    conn.rollback();  // 실패 시 롤백
} finally {
    conn.setAutoCommit(true);
    conn.close();
}
```

**특징:**
- `setAutoCommit(false)` → 수동 트랜잭션 관리
- 성공 시 `commit()`, 실패 시 `rollback()`
- `finally` 블록에서 auto-commit 복원 필요
- 코드가 복잡하고 실수하기 쉬움

---

## 3. Spring JdbcTemplate (JdbcTemplateExample.java) - Spring 전통 방식

```java
// Connection 관리 자동화
private final JdbcTemplate jdbcTemplate;

// 조회 - RowMapper 사용
List<Member> members = jdbcTemplate.query(sql, memberRowMapper);

// 단건 조회
Member member = jdbcTemplate.queryForObject(sql, memberRowMapper, id);

// INSERT/UPDATE/DELETE
int rows = jdbcTemplate.update(sql, name, age, id);
```

**장점:**
- Connection 열기/닫기 자동화
- `SQLException` → `DataAccessException` (런타임 예외로 변환)
- 반복 코드 대폭 감소
- `RowMapper`로 결과 매핑

**단점:**
- 위치 기반 파라미터 (`?`) 사용
- 콜백 패턴이 다소 복잡

---

## 4. Spring JdbcClient (JdbcClientExample.java) - 최신 방식 (Spring 6.1+ / Boot 3.2+)

```java
private final JdbcClient jdbcClient;

// Fluent API + Named Parameter
List<Member> members = jdbcClient.sql("""
        SELECT id, name, email, age, created_at
        FROM members
        WHERE age > :minAge
        """)
    .param("minAge", 20)
    .query(Member.class)   // Record 자동 매핑!
    .list();

// Optional 반환 (null-safe)
Optional<Member> member = jdbcClient.sql("SELECT * FROM members WHERE id = :id")
    .param("id", id)
    .query(Member.class)
    .optional();

// INSERT/UPDATE
int rows = jdbcClient.sql("INSERT INTO members (name, email) VALUES (:name, :email)")
    .param("name", name)
    .param("email", email)
    .update();
```

**장점:**
- **Fluent API**: 메서드 체이닝으로 가독성 향상
- **Named Parameter**: `:name` 형식으로 의미 명확
- **Record 자동 매핑**: `query(Member.class)` 만으로 매핑 완료
- **Optional 지원**: `optional()` 메서드로 null 안전
- **Text Block**: SQL 작성이 깔끔

---

## 비교 요약

| 구분 | 순수 JDBC | JdbcTemplate | JdbcClient |
|------|-----------|--------------|------------|
| **시기** | JDK 1.1+ | Spring 1.0+ | Spring 6.1+ |
| **Connection** | 수동 관리 | 자동 | 자동 |
| **예외** | SQLException (체크) | DataAccessException (런타임) | DataAccessException |
| **파라미터** | `?` 위치 기반 | `?` 위치 기반 | `:name` Named |
| **결과 매핑** | ResultSet 직접 | RowMapper | Record 자동 |
| **API 스타일** | 절차적 | 콜백 | Fluent |
| **null 처리** | 직접 | 예외 발생 | Optional |

---

## SQLException vs DataAccessException

| | SQLException | DataAccessException |
|---|---|---|
| **패키지** | `java.sql` (Java 표준) | `org.springframework.dao` (Spring) |
| **타입** | Checked Exception | Unchecked Exception (RuntimeException) |
| **처리** | 반드시 try-catch 또는 throws 필요 | 선택적 처리 |
| **정보** | DB 벤더별 에러 코드 | 의미 있는 예외 계층 |

```java
// SQLException - 반드시 처리해야 함
try {
    conn.prepareStatement(sql);
} catch (SQLException e) {  // 필수!
    ...
}

// DataAccessException - 선택적
jdbcTemplate.query(sql, rowMapper);  // try-catch 없어도 컴파일 됨
```

### Spring이 예외를 변환하는 이유

JdbcTemplate/JdbcClient 내부에서 SQLException을 DataAccessException으로 변환합니다:

```java
// JdbcTemplate 내부 (간략화)
public <T> List<T> query(String sql, RowMapper<T> rowMapper) {
    try {
        // JDBC 호출
    } catch (SQLException ex) {
        // SQLException → DataAccessException 변환!
        throw translateException("query", sql, ex);
    }
}
```

### DataAccessException 하위 클래스들

| 예외 | 상황 |
|------|------|
| `DuplicateKeyException` | 중복 키 (UNIQUE 제약조건 위반) |
| `DataIntegrityViolationException` | 무결성 위반 (FK, NOT NULL 등) |
| `EmptyResultDataAccessException` | queryForObject()에서 결과 없음 |
| `CannotGetJdbcConnectionException` | DB 연결 실패 |

→ DB 벤더에 상관없이 **일관된 예외 처리** 가능!

---

## 추천

- **신규 프로젝트**: `JdbcClient` 사용 (Spring Boot 3.2+)
- **레거시 유지보수**: `JdbcTemplate` 유지
- **학습 목적**: 순수 JDBC부터 이해하면 전체 원리 파악에 도움

---

## 이 프로젝트의 JDBC 예제

| 순서 | 파일 | 설명 | 실행 방식 |
|------|------|------|----------|
| 1 | `JdbcExample.java` | 순수 JDBC 기본 CRUD | main() 직접 실행 |
| 2 | `JdbcTransactionExample.java` | 순수 JDBC 트랜잭션 | main() 직접 실행 |
| 3 | `JdbcTemplateExample.java` | Spring JdbcTemplate | Spring Container 필요 |
| 4 | `JdbcClientExample.java` | Spring JdbcClient (최신) | Spring Container 필요 |
| 5 | `JdbcDynamicQueryExample.java` | 동적 쿼리 (StringBuilder) | Spring Container 필요 |
| 6 | `JdbcJoinExample.java` | JOIN 쿼리 (JdbcClient) | Spring Container 필요 |

### 실행 방식 차이

**순수 JDBC (1, 2번):**
- Spring 의존성 없음
- `DriverManager.getConnection()`으로 직접 DB 연결
- 환경변수로 DB 계정 설정 (MYSQL_USER, MYSQL_PASSWORD)

**Spring JDBC (3, 4, 5번):**
- Spring Container 필수 (ConfigurableApplicationContext)
- `JdbcTemplate`, `JdbcClient`는 Spring Bean으로 주입받음
- `application.yaml`의 datasource 설정 필요

```java
// 순수 JDBC - 바로 실행
public static void main(String[] args) {
    new JdbcExample().run();
}

// Spring JDBC - Container 띄운 후 실행
public static void main(String[] args) {
    try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(...)
            .web(WebApplicationType.NONE)
            .run(args)) {
        ctx.getBean(JdbcTemplateExample.class).run();
    }
}
```

**application.yaml 설정 (Spring JDBC 예제용):**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/stackwise-db?serverTimezone=Asia/Seoul
    username: root
    password: verysecret
    driver-class-name: com.mysql.cj.jdbc.Driver
```

### 동적 쿼리 비교 (JDBC vs MyBatis)

JDBC에서 동적 쿼리를 작성하려면 StringBuilder로 SQL을 직접 조립해야 합니다.
MyBatis는 XML 태그로 간결하게 처리합니다.

#### 1. 조건 검색 (WHERE)

```java
// JDBC: StringBuilder로 WHERE 절 조립
StringBuilder sql = new StringBuilder("SELECT * FROM members");
List<String> conditions = new ArrayList<>();
if (name != null) {
    conditions.add("name LIKE ?");
    params.add("%" + name + "%");
}
if (!conditions.isEmpty()) {
    sql.append(" WHERE ").append(String.join(" AND ", conditions));
}
```

```xml
<!-- MyBatis: <where> + <if> 태그 -->
<select id="search">
    SELECT * FROM members
    <where>
        <if test="name != null">AND name LIKE #{name}</if>
        <if test="minAge != null">AND age >= #{minAge}</if>
    </where>
</select>
```

#### 2. 정렬 (ORDER BY)

```java
// JDBC: switch문으로 분기
String orderBy = switch (sortChoice) {
    case 1 -> "name ASC";
    case 2 -> "age ASC";
    default -> "id ASC";
};
// 주의: ORDER BY는 PreparedStatement 파라미터로 전달 불가!
String sql = "SELECT * FROM members ORDER BY " + orderBy;
```

```xml
<!-- MyBatis: <choose>/<when> 태그 -->
<select id="searchWithOrder">
    SELECT * FROM members
    <choose>
        <when test="orderBy == 'name'">ORDER BY name</when>
        <when test="orderBy == 'age'">ORDER BY age</when>
        <otherwise>ORDER BY id</otherwise>
    </choose>
</select>
```

#### 3. 선택적 수정 (SET)

```java
// JDBC: SET 절 직접 조립
StringBuilder sql = new StringBuilder("UPDATE members SET ");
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
```

```xml
<!-- MyBatis: <set> 태그 (마지막 콤마 자동 제거!) -->
<update id="updateSelective">
    UPDATE members
    <set>
        <if test="name != null">name = #{name},</if>
        <if test="age != null">age = #{age},</if>
    </set>
    WHERE id = #{id}
</update>
```

#### 4. 다중 값 검색 (IN)

```java
// JDBC: IN 절의 ? 플레이스홀더 직접 생성
String placeholders = String.join(",", ids.stream().map(i -> "?").toList());
String sql = "SELECT * FROM members WHERE id IN (" + placeholders + ")";
```

```xml
<!-- MyBatis: <foreach> 태그 -->
<select id="findByIds">
    SELECT * FROM members WHERE id IN
    <foreach item="id" collection="ids" open="(" separator="," close=")">
        #{id}
    </foreach>
</select>
```

→ **MyBatis의 동적 SQL 태그가 왜 강력한지** 체감할 수 있습니다!

### JOIN 종류 (JdbcJoinExample.java)

| JOIN 종류 | 설명 | 결과 |
|-----------|------|------|
| **INNER JOIN** | 양쪽 테이블에 모두 매칭되는 행만 | 교집합 |
| **LEFT JOIN** | 왼쪽 테이블 전체 + 오른쪽 매칭 | 왼쪽 기준 |
| **RIGHT JOIN** | 오른쪽 테이블 전체 + 왼쪽 매칭 | 오른쪽 기준 |
| **SELF JOIN** | 같은 테이블을 자기 자신과 조인 | 계층 구조 |

```sql
-- INNER JOIN: 부서가 있는 직원만
SELECT e.name, d.name
FROM employees e
INNER JOIN departments d ON e.department_id = d.id;

-- LEFT JOIN: 모든 직원 (부서 없어도 포함)
SELECT e.name, COALESCE(d.name, '미배정')
FROM employees e
LEFT JOIN departments d ON e.department_id = d.id;

-- SELF JOIN: 직원 + 매니저 이름
SELECT e.name AS employee, m.name AS manager
FROM employees e
LEFT JOIN employees m ON e.manager_id = m.id;
```

**스키마:** `resources/sql/schema_join.sql`

---

## Pagination 방식 비교

### 1. Offset Pagination (JdbcOffsetPaginationExample.java)

```sql
SELECT * FROM employees ORDER BY id LIMIT 10 OFFSET 100;
```

| 장점 | 단점 |
|------|------|
| 구현이 간단 | OFFSET이 커질수록 느려짐 O(offset+limit) |
| 특정 페이지 직접 이동 가능 | 데이터 추가/삭제 시 페이지가 밀림 |
| 페이지 번호 UI에 적합 | 100만건에서 90만번째? → 90만 행 스캔 후 버림 |

**적합한 경우:** 관리자 페이지, 검색 결과 (페이지 번호 필요), 소규모 데이터

### 2. Cursor Pagination (JdbcCursorPaginationExample.java)

```sql
-- 첫 페이지
SELECT * FROM employees ORDER BY id LIMIT 10;

-- 다음 페이지 (마지막 ID가 100이었다면)
SELECT * FROM employees WHERE id > 100 ORDER BY id LIMIT 10;
```

| 장점 | 단점 |
|------|------|
| 항상 일정한 성능 O(limit) | 특정 페이지 직접 이동 불가 |
| 인덱스 활용으로 빠름 | 이전/다음만 가능 |
| 실시간 데이터 추가에 강함 | 커서 값 관리 필요 |

**적합한 경우:** 무한 스크롤 (SNS 피드), 실시간 채팅, 대용량 데이터

### 3. Hybrid Pagination (JdbcHybridPaginationExample.java)

**빅테크가 사용하는 방식: Cursor + Offset 조합**

```
┌─────────────────────────────────────────────────────────────────┐
│  [1] [2] [3] [4] [5] ... [100] [101] [102] ... [9999] [10000]   │
│                                                                  │
│  페이지 1~5: Offset 사용 (첫 부분은 빠름)                        │
│  페이지 6~: Cursor 기반 점프 (대규모 이동은 Cursor로)            │
└─────────────────────────────────────────────────────────────────┘
```

**왜 Hybrid인가?**
- Google, Meta, Netflix 등은 순수 Offset이나 Cursor만 쓰지 않음
- 첫 몇 페이지는 Offset으로 빠르게, 큰 점프는 Cursor로 효율적으로
- 사용자 경험(페이지 번호) + 성능(Cursor) 모두 확보

### Seek Method (복합 정렬)

급여 내림차순 + ID 오름차순처럼 **여러 컬럼으로 정렬**할 때 사용:

```sql
-- 급여 5000만원, ID 500 이후 데이터
SELECT * FROM employees
WHERE (salary < 50000000)
   OR (salary = 50000000 AND id > 500)
ORDER BY salary DESC, id ASC
LIMIT 10;
```

**필수 인덱스:** `INDEX idx_salary_id (salary, id)`

### 성능 비교 (100만건 기준)

| 방식 | 1페이지 | 50만 페이지 | 99만 페이지 |
|------|---------|-------------|-------------|
| **Offset** | ~1ms | ~500ms | ~1000ms |
| **Cursor** | ~1ms | ~1ms | ~1ms |

→ Cursor는 위치에 상관없이 **일정한 성능** 유지!

### 데이터 규모에 따른 성능 차이

Offset과 Cursor의 성능 차이는 **데이터가 많아질수록** 극적으로 벌어집니다.

#### 시간 복잡도

| 방식 | 시간 복잡도 | 설명 |
|------|-------------|------|
| **Offset** | O(offset + limit) | OFFSET만큼 행을 스캔 후 버림 |
| **Cursor/Seek** | O(log n + limit) | 인덱스로 시작점 탐색 후 limit만큼만 읽음 |

#### 데이터 규모별 예상 성능 (90% 지점 조회 기준)

| 데이터 수 | Offset (예상) | Cursor/Seek (인덱스 있을 때) | 성능 차이 |
|-----------|---------------|------------------------------|-----------|
| 100만 | ~700ms | ~1ms | 700배 |
| 1,000만 | ~7초 | ~1ms | 7,000배 |
| 1억 | ~70초 | ~1ms | 70,000배 |
| 10억 | ~12분 | ~1ms | 720,000배 |

> **핵심:** Cursor/Seek은 인덱스만 타면 데이터가 아무리 많아도 **거의 상수 시간**!

#### 왜 이런 차이가 발생하는가?

```
[Offset 방식 - 90만번째 조회]
┌─────────────────────────────────────────────────┐
│ 1, 2, 3, ... 899,998, 899,999, 900,000 │ 결과 10개 │
│ ←────── 90만 행 스캔 후 버림 ──────→ │←─ 반환 ─→│
└─────────────────────────────────────────────────┘

[Cursor 방식 - ID 900000 이후 조회]
┌─────────────────────────────────────────────────┐
│                    인덱스로 점프!               │
│                         ↓                       │
│                    900,001 ~ 900,010            │
│                    ←─── 10개만 읽음 ───→        │
└─────────────────────────────────────────────────┘
```

#### Seek Method가 느릴 때 체크리스트

1. **복합 인덱스 확인**: `SHOW INDEX FROM employees;`
2. **EXPLAIN 실행**: `type`이 `range`인지, `key`가 인덱스명인지 확인
3. **인덱스 순서**: `ORDER BY` 순서와 인덱스 컬럼 순서 일치 필요

```sql
-- 인덱스가 (salary, id)인 경우
ORDER BY salary DESC, id ASC  -- ✓ 인덱스 활용
ORDER BY id ASC, salary DESC  -- ✗ 인덱스 활용 불가
```

**스키마:** `resources/sql/schema_pagination.sql` (100만건 테스트 데이터)

**예제 파일:**

| 파일 | 설명 |
|------|------|
| `JdbcOffsetPaginationExample.java` | Offset 방식 + 페이지 이동 |
| `JdbcCursorPaginationExample.java` | Cursor 방식 + 무한 스크롤 |
| `JdbcHybridPaginationExample.java` | 빅테크 방식 + 성능 비교 |
