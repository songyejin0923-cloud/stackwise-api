package com.yejin.stackwiseapi.var;

/**
 * 환경변수, JVM 시스템 프로퍼티, 프로그램 인자 차이점 예제
 * <pre>
 * 1. 환경변수 (Environment Variable)
 *    - OS 레벨에서 설정
 *    - 모든 프로세스가 공유
 *    - System.getenv("KEY")
 *
 * 2. JVM 시스템 프로퍼티 (System Property)
 *    - JVM 실행 시 -D 옵션으로 전달
 *    - 해당 JVM 프로세스에서만 유효
 *    - System.getProperty("key")
 *
 * 3. 프로그램 인자 (Program Arguments)
 *    - main() 메서드의 args[]로 전달
 *    - 애플리케이션 레벨
 *    - main(String[] args)
 *
 * 실행 방법:
 * java -Djvm.property=jvm_value \
 *      -jar app.jar \
 *      --program.arg=program_value
 *
 * 또는 Gradle:
 * ./gradlew bootRun \
 *      -Djvm.property=jvm_value \
 *      --args='--program.arg=program_value'
 * </pre>
 */
public class VariableTypesExample {

    public static void main(String[] args) {
        System.out.println("=".repeat(50));
        System.out.println("환경변수, JVM 프로퍼티, 프로그램 인자 비교");
        System.out.println("=".repeat(50));

        // 1. 환경변수 (OS Level)
        printEnvironmentVariables();

        // 2. JVM 시스템 프로퍼티
        printSystemProperties();

        // 3. 프로그램 인자
        printProgramArguments(args);

        // 비교 테이블
        printComparisonTable();
    }

    private static void printEnvironmentVariables() {
        System.out.println("1. 환경변수 (Environment Variables)");
        System.out.println("-".repeat(50));
        System.out.println("설정: export MY_VAR=value (Linux/Mac)");
        System.out.println("      set MY_VAR=value (Windows)");
        System.out.println("조회: System.getenv(\"KEY\")");
        System.out.println();

        // 주요 환경변수 출력
        String[] keys = {"PATH", "JAVA_HOME", "USER", "HOME", "MY_CUSTOM_VAR"};
        for (String key : keys) {
            String value = System.getenv(key);
            if (value != null) {
                // PATH는 너무 길어서 축약
                if (key.equals("PATH") && value.length() > 50) {
                    value = value.substring(0, 50) + "...";
                }
                System.out.printf("  %s = %s%n", key, value);
            } else {
                System.out.printf("  %s = (설정 안됨)%n", key);
            }
        }
        System.out.println();
    }

    private static void printSystemProperties() {
        System.out.println("2. JVM 시스템 프로퍼티 (System Properties)");
        System.out.println("-".repeat(50));
        System.out.println("설정: java -Dkey=value -jar app.jar");
        System.out.println("조회: System.getProperty(\"key\")");
        System.out.println();

        // 주요 시스템 프로퍼티
        String[][] props = {
            {"java.version", "Java 버전"},
            {"java.home", "JDK 경로"},
            {"os.name", "OS 이름"},
            {"user.dir", "현재 작업 디렉토리"},
            {"my.custom.property", "커스텀 프로퍼티 (-D로 전달)"}
        };

        for (String[] prop : props) {
            String value = System.getProperty(prop[0]);
            if (value != null) {
                if (value.length() > 50) {
                    value = value.substring(0, 50) + "...";
                }
                System.out.printf("  %s = %s%n", prop[0], value);
            } else {
                System.out.printf("  %s = (설정 안됨) ← %s%n", prop[0], prop[1]);
            }
        }
        System.out.println();
    }

    private static void printProgramArguments(String[] args) {
        System.out.println("3. 프로그램 인자 (Program Arguments)");
        System.out.println("-".repeat(50));
        System.out.println("설정: java -jar app.jar arg1 arg2 --key=value");
        System.out.println("조회: main(String[] args)");
        System.out.println();

        if (args.length == 0) {
            System.out.println("  (인자 없음)");
            System.out.println("  예시: java -jar app.jar --name=boki --debug");
        } else {
            for (int i = 0; i < args.length; i++) {
                System.out.printf("  args[%d] = %s%n", i, args[i]);
            }
        }
        System.out.println();
    }

    private static void printComparisonTable() {
        System.out.println("=".repeat(50));
        System.out.println("비교 정리");
        System.out.println("=".repeat(50));

        System.out.println("| 구분          | 환경변수          | JVM 프로퍼티       | 프로그램 인자      |");
        System.out.println("|---------------|-------------------|--------------------|--------------------|");
        System.out.println("| 레벨          | OS                | JVM                | Application        |");
        System.out.println("| 설정 방법     | export KEY=val    | -Dkey=val          | arg1 arg2          |");
        System.out.println("| 조회 방법     | System.getenv()   | System.getProperty | main(args)         |");
        System.out.println("| 범위          | 모든 프로세스     | 해당 JVM만         | 해당 실행만        |");
        System.out.println("| 변경          | 재설정 필요       | 재시작 필요        | 재시작 필요        |");
        System.out.println("| 용도          | DB 비밀번호, 경로 | 메모리, GC 설정    | 실행 옵션          |");
        System.out.println();

        System.out.println("실행 예시:");
        System.out.println("-".repeat(50));
        System.out.println("# 환경변수 설정 후 실행");
        System.out.println("export MY_CUSTOM_VAR=hello");
        System.out.println();
        System.out.println("# JVM 프로퍼티 + 프로그램 인자");
        System.out.println("java -Dmy.custom.property=world \\");
        System.out.println("     -jar app.jar \\");
        System.out.println("     --name=boki --debug");
    }
}
