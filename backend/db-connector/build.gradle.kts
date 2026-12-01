plugins {
    id("java-library")
    id("io.spring.dependency-management") version "1.1.6"
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:3.4.0")
    }
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-data-jpa")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}
