plugins {
    java
    id("org.springframework.boot") version "4.0.5"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.yejin"
version = "0.0.1-SNAPSHOT"
description = "stackwise-api"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    //web
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")

    //lombok
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")

    //swagger
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.0.2")

    //validation(검증도구)
    implementation("org.springframework.boot:spring-boot-starter-validation")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")

    // Crypto (Spring Security starter 없이 암복호화/해시 유틸만 사용)
    implementation("org.springframework.security:spring-security-crypto")

    // JWT
    implementation("io.jsonwebtoken:jjwt-api:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.13.0")

    // Thymeleaf (이메일 탬플릿 사용)
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")

    //JUnit(테스트도구)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mybatis.spring.boot:mybatis-spring-boot-starter-test:4.0.1")

    // DB
    runtimeOnly("com.mysql:mysql-connector-j")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("com.microsoft.sqlserver:mssql-jdbc")

    // 1. JDBC(Java DataBase Connectivity)
    implementation("org.springframework.boot:spring-boot-starter-jdbc")

    // 2. Mybatis
    implementation("org.mybatis:mybatis:3.5.19")
    implementation("org.mybatis.spring.boot:mybatis-spring-boot-starter:4.0.1")


    // 3. JPA
    // 3-1. 순수 JPA(EntityManager 사용)
//    implementation("org.hibernate.orm:hibernate-core:6.6.4.Final")

    // 3-2. Spring Data JPA
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")

    // Docker
    runtimeOnly("org.springframework.boot:spring-boot-docker-compose")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
