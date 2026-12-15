pluginManagement {
    includeBuild("lite-gradle-plugin")
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

plugins {
    // Settings plugins cannot read the version catalog, so this one is pinned here.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "xicons-lite"

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal()
        mavenCentral()
        google()
    }
}

include("lite-core")
include("icon-packs:lite-icons-antd")
include("icon-packs:lite-icons-carbon")
include("icon-packs:lite-icons-fa")
include("icon-packs:lite-icons-fluent")
include("icon-packs:lite-icons-intellij")
include("icon-packs:lite-icons-ionicons4")
include("icon-packs:lite-icons-ionicons5")
include("icon-packs:lite-icons-material")
include("icon-packs:lite-icons-remix")
include("icon-packs:lite-icons-tabler")
include("lite-swing")
include("lite-jfx")
include("lite-imgui")
include("samples:config")
include("samples:annotation")
