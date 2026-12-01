import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Chave de assinatura do instalador (arquivo local, fora do controle de versão).
// Se não existir, o APK é assinado com a chave de debug — também instala normalmente.
val assinatura = Properties().apply {
    val arquivo = rootProject.file("keystore.properties")
    if (arquivo.exists()) arquivo.inputStream().use { load(it) }
}

val versao = "1.1.2"

android {
    namespace = "br.com.vagasmonitor.app"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "br.com.vagasmonitor"
        minSdk = 26          // Android 8.0 ou superior
        targetSdk = 36
        versionCode = 4
        versionName = versao
    }

    signingConfigs {
        create("release") {
            if (!assinatura.isEmpty) {
                storeFile = rootProject.file(assinatura.getProperty("storeFile"))
                storePassword = assinatura.getProperty("storePassword")
                keyAlias = assinatura.getProperty("keyAlias")
                keyPassword = assinatura.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (assinatura.isEmpty) "debug" else "release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    // O núcleo de busca (core) é um módulo Maven; o app compila o mesmo código-fonte junto com ele.
    sourceSets {
        getByName("main") {
            java.srcDir("../core/src/main/java")
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            )
        }
    }
}

dependencies {
    // Bibliotecas do núcleo (as mesmas versões do core/pom.xml)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.gson)

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.swiperefreshlayout)
    implementation(libs.viewpager2)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(libs.work.runtime)
    implementation(libs.mlkit.text)   // lê o texto dos prints (OCR, roda offline no celular)
}

// Gera o instalador em  instalador/Sentinela-<versão>.apk
//   gradlew gerarInstalador
tasks.register<Copy>("gerarInstalador") {
    group = "vagas"
    description = "Compila o app e copia o APK instalável para a pasta instalador/."
    dependsOn("assembleRelease")
    from(layout.buildDirectory.dir("outputs/apk/release"))
    include("*.apk")
    into(rootProject.layout.projectDirectory.dir("instalador"))
    rename { "Sentinela-$versao.apk" }
}
