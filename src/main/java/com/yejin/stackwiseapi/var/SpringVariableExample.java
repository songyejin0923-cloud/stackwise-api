package com.yejin.stackwiseapi.var;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Spring Boot에서 변수 사용 방법
 * <pre>
 * Spring은 여러 소스의 변수를 통합 관리:
 * 1. 환경변수 → Environment, @Value("${VAR}")
 * 2. JVM 프로퍼티 → Environment, @Value("${key}")
 * 3. 프로그램 인자 → ApplicationArguments, @Value("${name}")
 * 4. application.yml → Environment, @Value("${key}")
 *
 * 우선순위 (높은 순):
 * 1. 프로그램 인자 (--key=value)
 * 2. JVM 프로퍼티 (-Dkey=value)
 * 3. 환경변수 (export KEY=value)
 * 4. application.yml
 *
 * 실행:
 * ./gradlew bootRun \
 *     -Dspring.main.class=com.boki.stackwiseapi.var.SpringVariableExample \
 *     -Dmy.jvm.prop=jvm_value \
 *     --args='--my.arg.prop=arg_value --spring.profiles.active=dev'
 * </pre>
 */
@Component
public class SpringVariableExample implements CommandLineRunner {

    // 환경변수 (없으면 기본값)
    @Value("${USER:unknown}")
    private String envUser;

    @Value("${MY_CUSTOM_VAR:not_set}")
    private String customEnvVar;

    // JVM 프로퍼티
    @Value("${java.version}")
    private String javaVersion;

    @Value("${my.jvm.prop:not_set}")
    private String myJvmProp;

    // 프로그램 인자 또는 application.yml
    @Value("${my.arg.prop:not_set}")
    private String myArgProp;

    // application.yml 값
    @Value("${spring.application.name:unknown}")
    private String appName;

    @Value("${server.port:8080}")
    private int serverPort;

    private final Environment environment;
    private final ApplicationArguments appArgs;

    public SpringVariableExample(Environment environment, ApplicationArguments appArgs) {
        this.environment = environment;
        this.appArgs = appArgs;
    }

    public static void main(String[] args) {
        new SpringApplicationBuilder(SpringVariableExample.class)
            .web(WebApplicationType.NONE)
            .run(args);
    }

    @Override
    public void run(String... args) {
        System.out.println("=".repeat(50));
        System.out.println("Spring Boot 변수 사용 예제");
        System.out.println("=".repeat(50));

        printValueAnnotation();
        printEnvironmentApi();
        printApplicationArguments();
        printPriority();
    }

    private void printValueAnnotation() {
        System.out.println("1. @Value 어노테이션");
        System.out.println("-".repeat(50));
        System.out.println("// 환경변수, JVM 프로퍼티, 프로그램 인자 모두 같은 방식으로 조회");
        System.out.println("@Value(\"${KEY:default}\")");
        System.out.println("private String value;");
        System.out.println();

        System.out.printf("  USER (환경변수)        = %s%n", envUser);
        System.out.printf("  MY_CUSTOM_VAR (환경변수) = %s%n", customEnvVar);
        System.out.printf("  java.version (JVM)     = %s%n", javaVersion);
        System.out.printf("  my.jvm.prop (JVM -D)   = %s%n", myJvmProp);
        System.out.printf("  my.arg.prop (--arg)    = %s%n", myArgProp);
        System.out.printf("  spring.application.name = %s%n", appName);
        System.out.printf("  server.port            = %d%n", serverPort);
        System.out.println();
    }

    private void printEnvironmentApi() {
        System.out.println("2. Environment API");
        System.out.println("-".repeat(50));
        System.out.println("// 주입받아서 동적으로 조회");
        System.out.println("environment.getProperty(\"key\")");
        System.out.println();

        System.out.printf("  environment.getProperty(\"USER\") = %s%n",
            environment.getProperty("USER"));
        System.out.printf("  environment.getProperty(\"java.version\") = %s%n",
            environment.getProperty("java.version"));
        System.out.printf("  environment.getProperty(\"server.port\") = %s%n",
            environment.getProperty("server.port"));
        System.out.printf("  environment.getActiveProfiles() = %s%n",
            String.join(", ", environment.getActiveProfiles()));
        System.out.println();
    }

    private void printApplicationArguments() {
        System.out.println("3. ApplicationArguments (프로그램 인자 전용)");
        System.out.println("-".repeat(50));
        System.out.println("// --key=value 형태의 인자 파싱");
        System.out.println();

        System.out.println("  Option Arguments (--key=value):");
        if (appArgs.getOptionNames().isEmpty()) {
            System.out.println("    (없음)");
        } else {
            for (String name : appArgs.getOptionNames()) {
                System.out.printf("    --%s = %s%n", name, appArgs.getOptionValues(name));
            }
        }

        System.out.println("  Non-Option Arguments:");
        if (appArgs.getNonOptionArgs().isEmpty()) {
            System.out.println("    (없음)");
        } else {
            for (String arg : appArgs.getNonOptionArgs()) {
                System.out.printf("    %s%n", arg);
            }
        }
        System.out.println();
    }

    private void printPriority() {
        System.out.println("=".repeat(50));
        System.out.println("Spring Boot 프로퍼티 우선순위 (높은 순)");
        System.out.println("=".repeat(50));

        System.out.println("1. 프로그램 인자        --server.port=9090");
        System.out.println("2. JVM 시스템 프로퍼티  -Dserver.port=9090");
        System.out.println("3. 환경변수             export SERVER_PORT=9090");
        System.out.println("4. application.yml      server.port: 9090");
        System.out.println("5. @PropertySource");
        System.out.println("6. 기본값");
        System.out.println();

        System.out.println("환경변수 → 프로퍼티 변환 규칙:");
        System.out.println("-".repeat(50));
        System.out.println("  SERVER_PORT       → server.port");
        System.out.println("  SPRING_DATA_URL   → spring.data.url");
        System.out.println("  MY_APP_SECRET_KEY → my.app.secret-key");
        System.out.println("  (대문자, _ → 소문자, . 또는 -)");
    }
}
