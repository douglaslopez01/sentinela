pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "VagasMonitor"

// O Gradle aqui é só para o app Android (o Android só compila com Gradle).
// O núcleo (core) e o site (web) são compilados com Maven: veja o pom.xml na raiz.
//
// app = aplicativo Android (interface, banco local, notificações).
//       Usa o código de core/src/main/java direto da pasta (veja app/build.gradle.kts).
include(":app")
