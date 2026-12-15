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
    implementation(project(":lite-core"))
    implementation(project(":lite-jfx"))
    compileOnly(project(":icon-packs:lite-icons-fluent"))
    compileOnly(project(":icon-packs:lite-icons-tabler"))
    compileOnly(project(":icon-packs:lite-icons-antd"))
    implementation(variantOf(libs.javafx.base) { classifier(javafxPlatform) })
    implementation(variantOf(libs.javafx.graphics) { classifier(javafxPlatform) })
    implementation(variantOf(libs.javafx.controls) { classifier(javafxPlatform) })
}

xicons {
    useXIcons {
        jfx()
    }
}

tasks.register<JavaExec>("jvmRun") {
    group = "application"
    description = "Runs the annotation JavaFX sample."
    mainClass.set("samples.annotations.jfx.JfxMainKt")
    classpath = sourceSets["main"].runtimeClasspath
}
