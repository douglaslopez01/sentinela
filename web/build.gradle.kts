import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("org.springframework.boot") version "4.0.9"
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    implementation(project(":core"))                                      // as mesmas buscas do app
    implementation("org.springframework.boot:spring-boot-starter-webmvc")   // site
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")// páginas HTML
    implementation("org.springframework.boot:spring-boot-starter-security") // login
    implementation("org.springframework.boot:spring-boot-starter-data-jpa") // banco de dados
    runtimeOnly("com.h2database:h2")                                        // banco em arquivo

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-webmvc-test")
    testImplementation("org.springframework.security:spring-security-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

// Arquivo final para o servidor: web/build/libs/vagas-monitor-web.jar
tasks.bootJar {
    archiveFileName.set("vagas-monitor-web.jar")
}
tasks.jar {
    enabled = false
}
