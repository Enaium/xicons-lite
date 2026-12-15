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
    implementation(project(":lite-core"))
    implementation(project(":lite-swing"))
    implementation(project(":lite-jfx"))
    implementation(project(":lite-imgui"))
    compileOnly(project(":icon-packs:lite-icons-fluent"))
    compileOnly(project(":icon-packs:lite-icons-tabler"))
    compileOnly(project(":icon-packs:lite-icons-antd"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(compose.desktop.currentOs)
    implementation(libs.sdl.kmp)
    implementation(libs.compencil.runtime)
    implementation(libs.compencil.ui)
    implementation(libs.compencil.foundation)
    implementation(libs.compencil.graphics)
    implementation(libs.compencil.material3)
    implementation(libs.compencil.platform.sdl)
    implementation(libs.compencil.thorvg)
}

// Scheme 2: generate icons from @UseXIcons references to compile-only icon packs.
xicons {
    useXIcons {
        compose()
        compencil()
        imgui()
        swing()
        jfx()
    }
}

val demoMains = mapOf(
    "Compose" to "samples.annotations.compose.ComposeMainKt",
    "Swing" to "samples.annotations.swing.SwingMainKt",
    "Jfx" to "samples.annotations.jfx.JfxMainKt",
    "Imgui" to "samples.annotations.imgui.ImguiMainKt",
    "Compencil" to "samples.annotations.compencil.CompencilMainKt",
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
