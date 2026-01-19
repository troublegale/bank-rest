import org.springframework.boot.gradle.tasks.bundling.BootWar

plugins {
    java
    id("org.springframework.boot") version "3.5.6"
    id("io.spring.dependency-management") version "1.1.7"
    war
}

group = "com.example"
version = "0.0.1-SNAPSHOT"
description = "Bank REST Test Assignment"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-data-jpa") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logback")
        exclude(group = "ch.qos.logback", module = "logback-classic")
    }
    implementation("org.springframework.boot:spring-boot-starter-security") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logback")
        exclude(group = "ch.qos.logback", module = "logback-classic")
    }
    implementation("org.springframework.boot:spring-boot-starter-validation") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logback")
        exclude(group = "ch.qos.logback", module = "logback-classic")
    }
    implementation("org.springframework.boot:spring-boot-starter-web") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logback")
        exclude(group = "ch.qos.logback", module = "logback-classic")
    }
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.15") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logback")
        exclude(group = "ch.qos.logback", module = "logback-classic")
    }


    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")

    implementation("io.jsonwebtoken:jjwt-api:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.13.0")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.13.0")

    runtimeOnly("org.postgresql:postgresql")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")

    providedRuntime("org.springframework.boot:spring-boot-starter-tomcat")
    providedRuntime("jakarta.servlet:jakarta.servlet-api")
    providedRuntime("org.jboss.logging:jboss-logging")
    providedRuntime("jakarta.transaction:jakarta.transaction-api")
}

tasks.withType<BootWar> {
    mainClass.set("com.example.BankcardsApplication")
}

tasks.test {
    useJUnitPlatform()
}
