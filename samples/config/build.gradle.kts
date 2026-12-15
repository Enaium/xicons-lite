import org.gradle.api.tasks.JavaExec
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.javafx)
    alias(libs.plugins.compencil)
    alias(libs.plugins.xicons)
}

val javafxVersion: String = libs.versions.javafx.asProvider().get()

javafx {
    version = javafxVersion
    modules("javafx.controls")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(compose.desktop.currentOs)
    implementation(project(":lite-swing"))
    implementation(project(":lite-jfx"))
    implementation(project(":lite-imgui"))
    implementation(libs.sdl.kmp)
    implementation(libs.compencil.runtime)
    implementation(libs.compencil.ui)
    implementation(libs.compencil.foundation)
    implementation(libs.compencil.graphics)
    implementation(libs.compencil.material3)
    implementation(libs.compencil.platform.sdl)
    implementation(libs.compencil.thorvg)
}

// Scheme 1: generate icons directly from the configured SVG folders.
xicons {
    compose {
        packageName.set("samples.config.icons.compose")
        libraries {
            create("fluent") {
                from(layout.projectDirectory.dir("icons/fluent"))
            }
            create("antd") {
                from(layout.projectDirectory.dir("icons/antd"))
            }
        }
    }
    compencil {
        packageName.set("samples.config.icons.compencil")
        libraries {
            create("fluent") {
                from(layout.projectDirectory.dir("icons/fluent"))
            }
            create("antd") {
                from(layout.projectDirectory.dir("icons/antd"))
            }
        }
    }
    imgui {
        packageName.set("samples.config.icons.imgui")
        libraries {
            create("fluent") {
                from(layout.projectDirectory.dir("icons/fluent"))
            }
            create("antd") {
                from(layout.projectDirectory.dir("icons/antd"))
            }
        }
    }
    swing {
        packageName.set("samples.config.icons.swing")
        libraries {
            create("fluent") {
                from(layout.projectDirectory.dir("icons/fluent"))
            }
            create("antd") {
                from(layout.projectDirectory.dir("icons/antd"))
            }
        }
    }
    jfx {
        packageName.set("samples.config.icons.jfx")
        libraries {
            create("fluent") {
                from(layout.projectDirectory.dir("icons/fluent"))
            }
            create("antd") {
                from(layout.projectDirectory.dir("icons/antd"))
            }
        }
    }
}

val demoMains = mapOf(
    "Compose" to "samples.config.compose.ComposeMainKt",
    "Swing" to "samples.config.swing.SwingMainKt",
    "Jfx" to "samples.config.jfx.JfxMainKt",
    "Imgui" to "samples.config.imgui.ImguiMainKt",
    "Compencil" to "samples.config.compencil.CompencilMainKt",
)

demoMains.forEach { (name, mainClass) ->
    tasks.register<JavaExec>("run$name") {
        group = "application"
        description = "Runs the $name sample."
        this.mainClass.set(mainClass)
        classpath = sourceSets["main"].runtimeClasspath
        if (System.getProperty("os.name").lowercase().contains("mac") &&
            (name == "Imgui" || name == "Compencil")
        ) {
            jvmArgs("--enable-native-access=ALL-UNNAMED", "-XstartOnFirstThread")
        }
    }
}
