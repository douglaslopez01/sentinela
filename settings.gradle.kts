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

// core = lógica de busca em Java puro (roda no PC e no celular)
include(":core")
// app  = aplicativo Android (interface, banco local, notificações)
include(":app")
// web  = versão site (servidor na nuvem, acesso pelo navegador de qualquer lugar)
include(":web")
