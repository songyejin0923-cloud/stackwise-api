# 환경변수, JVM 프로퍼티, 프로그램 인자

## 요약

| 구분 | 환경변수 | JVM 프로퍼티 | 프로그램 인자 |
|------|----------|--------------|---------------|
| **레벨** | OS | JVM | Application |
| **설정** | `export KEY=value` | `-Dkey=value` | `arg1 --key=value` |
| **조회 (Java)** | `System.getenv("KEY")` | `System.getProperty("key")` | `main(String[] args)` |
| **조회 (Spring)** | `@Value("${KEY}")` | `@Value("${key}")` | `@Value("${key}")` |
| **범위** | 모든 프로세스 | 해당 JVM만 | 해당 실행만 |
| **용도** | DB 비밀번호, API 키 | 메모리, GC 설정 | 실행 옵션 |

---

## 1. 환경변수 (Environment Variable)

**OS 레벨**에서 설정하며, 모든 자식 프로세스가 상속받음.

### 설정 방법

```bash
# Linux/Mac (일시적)
export MY_VAR=hello

# Linux/Mac (영구적)
echo 'export MY_VAR=hello' >> ~/.bashrc

# Windows
set MY_VAR=hello
```

### Java에서 조회

```java
String value = System.getenv("MY_VAR");
```

### 용도

- DB 비밀번호, API 키 (코드에 하드코딩 방지)
- 환경별 설정 (dev, prod)
- Docker/Kubernetes 설정 주입

---

## 2. JVM 시스템 프로퍼티 (System Property)

**JVM 실행 시** `-D` 옵션으로 전달. 해당 JVM에서만 유효.

### 설정 방법

```bash
# 실행 시 전달
java -Dmy.property=value -jar app.jar

# Gradle
./gradlew bootRun -Dmy.property=value
```

### Java에서 조회/설정

```java
// 조회
String value = System.getProperty("my.property");

// 코드에서 설정 (가능하지만 비권장)
System.setProperty("my.property", "value");
```

### 기본 제공 프로퍼티

```java
System.getProperty("java.version");    // Java 버전
System.getProperty("java.home");       // JDK 경로
System.getProperty("os.name");         // OS 이름
System.getProperty("user.dir");        // 현재 디렉토리
System.getProperty("file.encoding");   // 파일 인코딩
```

### 용도

- JVM 설정 (`-Xmx`, `-Xms`는 별도)
- 애플리케이션 설정 오버라이드
- 디버그 모드 활성화

---

## 3. 프로그램 인자 (Program Arguments)

**애플리케이션 실행 시** 전달하는 인자.

### 설정 방법

```bash
# 일반 인자
java -jar app.jar arg1 arg2 arg3

# 옵션 형태 (Spring Boot)
java -jar app.jar --server.port=9090 --spring.profiles.active=prod

# Gradle
./gradlew bootRun --args='--server.port=9090'
```

### Java에서 조회

```java
public static void main(String[] args) {
    for (String arg : args) {
        System.out.println(arg);
    }
}
```

### Spring Boot에서 조회

```java
@Component
public class MyRunner implements CommandLineRunner {

    private final ApplicationArguments appArgs;

    @Override
    public void run(String... args) {
        // --key=value 형태
        List<String> values = appArgs.getOptionValues("key");

        // 일반 인자
        List<String> nonOption = appArgs.getNonOptionArgs();
    }
}
```

---

## Spring Boot 통합

Spring Boot는 모든 변수 소스를 `Environment`로 통합.

### @Value로 조회 (모든 소스에서)

```java
@Value("${my.property:default}")
private String myProperty;
```

### Environment API

```java
@Autowired
private Environment env;

String value = env.getProperty("my.property");
```

### 우선순위 (높은 것이 덮어씀)

1. 프로그램 인자 (`--key=value`)
2. JVM 프로퍼티 (`-Dkey=value`)
3. 환경변수 (`export KEY=value`)
4. `application.yml`
5. `@PropertySource`
6. 기본값

### 환경변수 → 프로퍼티 변환

```
SERVER_PORT       → server.port
SPRING_DATA_URL   → spring.data.url
MY_APP_SECRET_KEY → my.app.secret-key
```

---

## 실행 예시

```bash
# 환경변수 설정
export DB_PASSWORD=secret123
export SPRING_PROFILES_ACTIVE=prod

# JVM 프로퍼티 + 프로그램 인자로 실행
java -Xmx512m \
     -Dserver.port=9090 \
     -Dmy.debug=true \
     -jar app.jar \
     --spring.datasource.url=jdbc:mysql://localhost/db \
     --logging.level.root=DEBUG
```

---

## 파일 목록

| 파일 | 설명 |
|------|------|
| `VariableTypesExample.java` | 순수 Java 예제 (Spring 없이) |
| `SpringVariableExample.java` | Spring Boot 통합 예제 |
