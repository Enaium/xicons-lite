import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    alias(libs.plugins.xicons)
}

val javafxPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    when {
        os.contains("mac") || os.contains("darwin") ->
            if (arch == "aarch64" || arch == "arm64") "mac-aarch64" else "mac"
        os.contains("win") -> "win"
        else -> if (arch == "aarch64" || arch == "arm64") "linux-aarch64" else "linux"
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

dependencies {
    implementation(project(":lite-jfx"))
    implementation(variantOf(libs.javafx.base) { classifier(javafxPlatform) })
    implementation(variantOf(libs.javafx.graphics) { classifier(javafxPlatform) })
    implementation(variantOf(libs.javafx.controls) { classifier(javafxPlatform) })
}

xicons {
    jfx {
        packageName.set("samples.config.icons.jfx")
        libraries {
            create("fluent") {
                from(rootProject.file("samples/config/icons/fluent"))
            }
            create("antd") {
                from(rootProject.file("samples/config/icons/antd"))
            }
        }
    }
}

tasks.register<JavaExec>("jvmRun") {
    group = "application"
    description = "Runs the configured SVG JavaFX sample."
    mainClass.set("samples.config.jfx.JfxMainKt")
    classpath = sourceSets["main"].runtimeClasspath
}
