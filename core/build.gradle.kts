plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

dependencies {
    api(libs.okhttp)   // requisições HTTP
    api(libs.jsoup)    // leitura de HTML (LinkedIn)
    api(libs.gson)     // leitura de JSON (Gupy, Sólides, GitHub, Remotive)

    testImplementation(libs.junit)
}

// Executa o monitor no PC e imprime as vagas no terminal:
//   gradlew :core:monitorar
tasks.register<JavaExec>("monitorar") {
    group = "vagas"
    description = "Busca as vagas em todas as fontes e imprime no terminal."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("br.com.vagasmonitor.core.cli.MonitorCli")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dfile.encoding=UTF-8")
}
