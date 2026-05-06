# MyBatis 역사와 특징

## MyBatis란?

**SQL Mapper** 프레임워크로, SQL은 직접 작성하고 **결과 매핑만 자동화**합니다.

```
[개발자] → SQL 직접 작성 → [MyBatis] → 결과를 객체로 매핑 → [Java 객체]
```

---

## 역사

| 시기 | 내용 |
|------|------|
| 2001 | **iBATIS** 탄생 (Clinton Begin이 개발) |
| 2004 | Apache Software Foundation으로 이관 |
| 2010 | Apache에서 독립, **MyBatis**로 이름 변경 |
| 2010 | Google Code로 이전 |
| 2013 | GitHub로 이전 |
| 현재 | 한국/일본/중국에서 특히 인기 |

### 왜 이름이 바뀌었나?

- Apache 재단의 정책과 프로젝트 방향성 차이
- 더 자유로운 발전을 위해 독립
- "iBATIS"는 Apache에 남고, 새 이름 "MyBatis"로 재탄생

---

## 왜 MyBatis가 인기인가?

### 1. SQL을 직접 작성

```xml
<!-- 복잡한 쿼리도 그대로 작성 가능 -->
<select id="findComplexData">
    SELECT a.*, b.name,
           (SELECT COUNT(*) FROM orders WHERE user_id = a.id) as order_count
    FROM users a
    LEFT JOIN departments b ON a.dept_id = b.id
    WHERE a.status = 'ACTIVE'
</select>
```

- DBA가 작성한 SQL 그대로 사용 가능
- 쿼리 튜닝/최적화 자유로움
- 복잡한 JOIN, 서브쿼리 제약 없음

### 2. 기존 DB 스키마 유지

- 레거시 시스템과 호환성 우수
- 테이블 구조 변경 불필요
- 기존 SQL 자산 활용 가능

### 3. 학습 곡선 낮음

- SQL 알면 바로 사용 가능
- JPA/Hibernate보다 진입 장벽 낮음
- 동작 방식이 직관적

### 4. 동적 쿼리 강력

```xml
<select id="search">
    SELECT * FROM users
    <where>
        <if test="name != null">AND name = #{name}</if>
        <if test="age != null">AND age = #{age}</if>
    </where>
</select>
```

- 조건에 따라 SQL이 동적으로 생성
- 복잡한 검색 조건 처리 용이

---

## MyBatis vs JPA 비교

| 구분 | MyBatis | JPA |
|------|---------|-----|
| **분류** | SQL Mapper | ORM (Object-Relational Mapping) |
| **SQL** | 직접 작성 | 자동 생성 |
| **매핑** | 결과 → 객체 | 객체 ↔ 테이블 양방향 |
| **학습** | 쉬움 (SQL만 알면 됨) | 어려움 (영속성 컨텍스트 등) |
| **복잡한 쿼리** | 강함 (SQL 직접 작성) | 약함 (JPQL, QueryDSL 필요) |
| **DB 종속성** | 있음 (SQL이 DB 종속) | 적음 (Dialect로 추상화) |
| **유지보수** | SQL 분산 관리 | 엔티티 중심 관리 |

### 언제 MyBatis?

- 복잡한 쿼리가 많은 경우
- 레거시 DB와 연동
- DBA 협업이 중요한 경우
- SQL 튜닝이 빈번한 경우

### 언제 JPA?

- 단순 CRUD 중심
- 새로 설계하는 프로젝트
- 객체 중심 설계가 중요한 경우
- DB 변경 가능성이 있는 경우

---

## MyBatis vs JDBC 비교

| 구분 | JDBC | MyBatis |
|------|------|---------|
| **결과 매핑** | `rs.getString()` 직접 추출 | 자동 매핑 (`resultType`) |
| **동적 쿼리** | StringBuilder로 조립 | `<if>`, `<where>`, `<foreach>` 태그 |
| **리소스 관리** | Connection/Statement 수동 | 자동 |
| **예외** | SQLException (체크) | 런타임 예외 변환 |
| **파라미터** | `?` 인덱스 기반 | `#{name}` Named |
| **SQL 분리** | Java 코드에 섞임 | XML로 분리 가능 |

### MyBatis 장점 (JDBC 대비)

**1. 동적 쿼리가 간결함**

```java
// JDBC: StringBuilder로 직접 조립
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
<!-- MyBatis: 태그로 간결하게 -->
<select id="search" resultType="Member">
    SELECT * FROM members
    <where>
        <if test="name != null">AND name LIKE #{name}</if>
    </where>
</select>
```

**2. 결과 매핑 자동화**

```java
// JDBC: 일일이 추출
while (rs.next()) {
    Member m = new Member(
        rs.getLong("id"),
        rs.getString("name"),
        rs.getString("email"),
        rs.getInt("age")
    );
}
```

```xml
<!-- MyBatis: 자동 매핑 -->
<select id="findAll" resultType="Member">
    SELECT * FROM members
</select>
```

**3. 기타**
- Connection/Statement 리소스 관리 자동
- SQLException → 런타임 예외 변환
- Named Parameter (`#{param}`)로 가독성 향상

### MyBatis 단점 (JDBC 대비)

| 항목 | 설명 |
|------|------|
| **학습 곡선** | XML 설정, 동적 SQL 태그 문법 학습 필요 |
| **설정 오버헤드** | Mapper 인터페이스 + XML 파일 + 설정 |
| **의존성** | mybatis-spring-boot-starter 등 추가 필요 |
| **디버깅** | SQL이 XML에 있어 추적이 불편할 수 있음 |
| **단순 쿼리에 과함** | `SELECT * FROM x WHERE id = ?` 같은 단순 쿼리엔 오버헤드 |

### 언제 뭘 쓸까?

| 상황 | 추천 |
|------|------|
| 단순 CRUD, Spring Boot 3.2+ | **JdbcClient** |
| 복잡한 동적 쿼리, 레거시 DB | **MyBatis** |
| 학습/원리 이해 | **순수 JDBC** |

---

## MyBatis 2가지 방식

| 방식 | 도입 시기 | 특징 |
|------|----------|------|
| **XML** | 2001 (iBATIS) | 원조 방식, 복잡한 동적 쿼리에 강력 |
| **Annotation** | 2010 (MyBatis 3.0) | 간단한 쿼리용으로 추가됨 |

### 1. Annotation 방식

```java
@Mapper
public interface MemberMapper {

    @Select("SELECT * FROM members WHERE id = #{id}")
    Member findById(Long id);

    @Insert("INSERT INTO members (name, email) VALUES (#{name}, #{email})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Member member);
}
```

**장점:**
- XML 파일 불필요
- 간단한 쿼리에 적합
- 코드와 SQL이 함께 있어 파악 쉬움

**단점:**
- 복잡한 동적 쿼리 작성 어려움
- SQL이 Java 코드에 섞임

### 2. XML 방식

```java
// Mapper 인터페이스
@Mapper
public interface MemberMapper {
    List<Member> searchWithCondition(MemberSearchCondition condition);
}
```

```xml
<!-- XML 파일 -->
<select id="searchWithCondition" resultMap="memberResultMap">
    SELECT * FROM members
    <where>
        <if test="name != null">AND name LIKE #{name}</if>
        <if test="age != null">AND age = #{age}</if>
    </where>
</select>
```

**장점:**
- 복잡한 동적 쿼리에 강력
- SQL과 Java 코드 분리
- 다양한 동적 SQL 태그 지원

**단점:**
- XML 파일 별도 관리 필요
- 간단한 쿼리에는 과함

---

## XML 방식 매핑 규칙

XML의 `id`와 인터페이스의 **메서드명이 정확히 일치**해야 합니다.

```java
// MemberXmlMapper.java (인터페이스)
@Mapper
public interface MemberXmlMapper {
    List<Member> findAll();        // 메서드명: findAll
    Member findById(Long id);      // 메서드명: findById
}
```

```xml
<!-- MemberXmlMapper.xml -->
<mapper namespace="com.boki.stackwiseapi.mybatis.mapper.MemberXmlMapper">

    <select id="findAll" ...>      <!-- id와 메서드명 일치! -->
        SELECT * FROM members
    </select>

    <select id="findById" ...>     <!-- id와 메서드명 일치! -->
        SELECT * FROM members WHERE id = #{id}
    </select>
</mapper>
```

### 매칭 규칙

| 항목 | 설명 |
|------|------|
| `namespace` | 인터페이스의 **패키지 + 클래스명** (FQCN) |
| `id` | 인터페이스의 **메서드명**과 동일 |
| `parameterType` | 메서드 파라미터 타입 (생략 가능) |
| `resultType` / `resultMap` | 메서드 리턴 타입 |

### 동작 원리

```
memberMapper.findAll() 호출
    ↓
MyBatis가 namespace + id로 SQL 찾음
    ↓
"com.boki...MemberXmlMapper" + "findAll"
    ↓
해당 <select id="findAll"> 실행
```

불일치 시 `BindingException` 발생:
```
Invalid bound statement (not found):
com.boki.stackwiseapi.mybatis.mapper.MemberXmlMapper.findAll
```

---

## MyBatis + Spring 연동

### Spring 컨테이너가 필요한가?

| 방식 | Spring 컨테이너 | 이유 |
|------|----------------|------|
| 순수 JDBC | 불필요 | `DriverManager.getConnection()` 직접 사용 |
| MyBatis (순수) | 불필요 | `SqlSessionFactory` 직접 생성 가능 |
| MyBatis + Spring | **필요** | `@Mapper` Bean 주입, DataSource 자동 설정 |

`mybatis-spring-boot-starter`를 사용하면 Spring 컨테이너가 필요합니다.

### @Mapper vs @MapperScan

| 방식 | 위치 | 설명 |
|------|------|------|
| `@Mapper` | 각 인터페이스 | 개별 Mapper를 Bean으로 등록 |
| `@MapperScan` | Config 클래스 | 지정 패키지의 **모든** Mapper를 일괄 등록 |

```java
// 방법 1: 각 인터페이스에 @Mapper
@Mapper
public interface MemberXmlMapper { ... }

@Mapper
public interface MemberAnnotationMapper { ... }

// 방법 2: @MapperScan으로 일괄 등록
@Configuration
@MapperScan("com.boki.stackwiseapi.mybatis.mapper")
public class MybatisConfig { }
```

둘 다 사용해도 문제없음 (중복 등록되지 않음).

### @SpringBootApplication의 scanBasePackages

```java
@SpringBootApplication(scanBasePackages = "com.boki.stackwiseapi.mybatis")
public class MybatisExample { ... }
```

`@SpringBootApplication`은 **해당 클래스의 패키지와 하위 패키지**만 스캔합니다.

- `MybatisExample`이 `com.boki.stackwiseapi.mybatis`에 있으면
- `MybatisConfig`도 같은 패키지이므로 자동 스캔됨
- 따라서 `scanBasePackages`는 **생략 가능** (명시적으로 적은 것)

---

## 동적 SQL 태그 정리

| 태그 | 설명 | 예시 |
|------|------|------|
| `<if>` | 조건부 포함 | `<if test="name != null">AND name = #{name}</if>` |
| `<choose>` | switch문 | `<when test="...">...</when><otherwise>...</otherwise>` |
| `<where>` | WHERE 자동 처리 | 첫 AND/OR 제거, 조건 없으면 WHERE 생략 |
| `<set>` | SET 자동 처리 | 마지막 콤마 제거 |
| `<foreach>` | 컬렉션 순회 | IN 절, 배치 INSERT |
| `<trim>` | 접두사/접미사 처리 | where, set의 일반화 버전 |
| `<sql>` | SQL 조각 정의 | 재사용 가능한 컬럼 목록 등 |
| `<include>` | SQL 조각 포함 | `<include refid="columns"/>` |

---

## 이 프로젝트의 MyBatis 예제

### 학습 순서 (권장)

| 순서 | 파일 | 설명 | 실행 방식 |
|------|------|------|----------|
| 1 | `MybatisExample.java` | 순수 MyBatis (Spring 없음) | main() 직접 실행 |
| 2 | `MybatisSpringExample.java` | MyBatis + Spring 연동 | Spring Container 필요 |
| 3 | `MybatisAnnotationExample.java` | Annotation 방식 CRUD | Spring Container 필요 |
| 4 | `MybatisDynamicQueryExample.java` | 동적 쿼리 심화 (XML) | Spring Container 필요 |
| 5 | `MybatisJoinExample.java` | JOIN 쿼리 + 새 Mapper 추가 | Spring Container 필요 |

### 순수 MyBatis vs Spring 연동 비교

```java
// 순수 MyBatis: SqlSession 직접 관리
try (SqlSession session = sqlSessionFactory.openSession()) {
    MemberXmlMapper mapper = session.getMapper(MemberXmlMapper.class);
    List<Member> members = mapper.findAll();
    session.commit();  // 트랜잭션 수동 커밋
}

// Spring 연동: Mapper 주입받아 바로 사용
@Autowired
private MemberXmlMapper mapper;

List<Member> members = mapper.findAll();  // SqlSession 관리 자동!
```

### 파일 구조

```
mybatis/
├── MybatisExample.java              ← 1. 순수 MyBatis (Spring 없음)
├── MybatisSpringExample.java        ← 2. MyBatis + Spring 연동
├── MybatisAnnotationExample.java    ← 3. Annotation 방식
├── MybatisDynamicQueryExample.java  ← 4. 동적 쿼리 심화
├── MybatisJoinExample.java          ← 5. JOIN 쿼리
├── MybatisConfig.java               ← @MapperScan 설정
├── model/
│   ├── Member.java
│   ├── Employee.java                ← JOIN 예제용
│   └── Department.java              ← JOIN 예제용
├── dto/
│   └── MemberSearchCondition.java
├── mapper/
│   ├── MemberAnnotationMapper.java  (Annotation)
│   ├── MemberXmlMapper.java         (XML - Member)
│   └── EmployeeMapper.java          (XML - Employee/Department)
└── history.md

resources/mybatis/
├── mybatis-config.xml               ← 순수 MyBatis 설정 파일
└── mapper/
    ├── MemberXmlMapper.xml          (Member SQL)
    └── EmployeeMapper.xml           (Employee/Department SQL)
```

### 새 Mapper 추가하기

1. **Model 클래스 생성** (`model/` 패키지)
2. **Mapper 인터페이스 생성** (`mapper/` 패키지, `@Mapper` 어노테이션)
3. **Mapper XML 생성** (`resources/mybatis/mapper/`)
4. **순수 MyBatis 사용 시**: `mybatis-config.xml`에 mapper 추가

```xml
<!-- mybatis-config.xml -->
<mappers>
    <mapper resource="mybatis/mapper/MemberXmlMapper.xml"/>
    <mapper resource="mybatis/mapper/EmployeeMapper.xml"/>  <!-- 새로 추가 -->
</mappers>
```

### 핵심 컴포넌트 (순수 MyBatis)

| 컴포넌트 | 역할 | 생명주기 |
|----------|------|----------|
| `SqlSessionFactoryBuilder` | 설정 파일을 읽어 Factory 생성 | 1회 사용 후 버림 |
| `SqlSessionFactory` | SqlSession 생성 팩토리 | 애플리케이션 전체에서 1개 |
| `SqlSession` | DB 작업 단위 | 요청마다 생성, 반드시 close |

### JDBC 동적 쿼리와 비교

`jdbc/JdbcDynamicQueryExample.java`와 비교하면 MyBatis의 동적 SQL이 얼마나 편리한지 체감할 수 있습니다!
