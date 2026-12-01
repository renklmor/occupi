val mockitoAgent = configurations.create("mockitoAgent")
val frontendDistDir = rootProject.file("frontend/dist")
val generatedFrontendDir = layout.buildDirectory.dir("generated/frontend-static")

plugins {
    id("java")
    id("jacoco")
    id("org.sonarqube") version "7.2.3.7755"
    id("org.springframework.boot") version "3.4.0"
    id("io.spring.dependency-management") version "1.1.6"
    kotlin("jvm")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":backend:db-connector"))
    implementation(project(":backend:sensor-contract"))

    // Spring Boot
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("io.micrometer:micrometer-registry-prometheus")
    // JSR310 for LocalDateTime serialization
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.0")
    // Mockito
    testImplementation("org.mockito:mockito-core:5.+")
    testImplementation("org.mockito:mockito-junit-jupiter:5.16.0")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    mockitoAgent("org.mockito:mockito-core:5.+") { isTransitive = false }
    // PostgreSQL
    implementation("org.postgresql:postgresql:42.7.7")
    // Flyway
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    testImplementation("com.h2database:h2:2.3.232")
    developmentOnly("com.h2database:h2:2.3.232") // in-memory DB for the local demo profile
    testImplementation("org.junit.jupiter:junit-jupiter:5+")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Spring Security + JWT
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("io.jsonwebtoken:jjwt-api:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.6")
    implementation(kotlin("stdlib-jdk8"))
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks {
    val prepareFrontendAssets by registering(Copy::class) {
        from(frontendDistDir)
        into(generatedFrontendDir)
        includeEmptyDirs = false

        // Keep backend build runnable even when frontend build was skipped.
        doFirst {
            if (!frontendDistDir.exists()) {
                logger.lifecycle("No frontend dist found at ${frontendDistDir.path}; bootJar will not include UI assets.")
            }
        }
    }

    named<ProcessResources>("processResources") {
        dependsOn(prepareFrontendAssets)

        // If a freshly built frontend is available, prefer it over checked-in fallback static files.
        doFirst {
            if (frontendDistDir.exists()) {
                exclude("static/**")
            }
        }

        from(generatedFrontendDir) {
            into("static")
        }
    }

    test {
        jvmArgs("-javaagent:${mockitoAgent.asPath}")
    }
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required = true
        html.required = true
    }
}

sonar {
    properties {
        property("sonar.projectKey", "Occupi")
        property("sonar.projectName", "Occupi")
        property("sonar.host.url", System.getenv("SONAR_HOST_URL").takeUnless { it.isNullOrBlank() } ?: "http://localhost:9000")
        System.getenv("SONAR_TOKEN").takeUnless { it.isNullOrBlank() }
            ?.let { property("sonar.token", it) }
        property("sonar.java.coveragePlugin", "jacoco")
        property("sonar.coverage.jacoco.xmlReportPaths",
            "${layout.buildDirectory.get()}/reports/jacoco/test/jacocoTestReport.xml")
    }
}

