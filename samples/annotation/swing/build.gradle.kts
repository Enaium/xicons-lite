import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    alias(libs.plugins.xicons)
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

dependencies {
    implementation(project(":lite-core"))
    implementation(project(":lite-swing"))
    compileOnly(project(":icon-packs:lite-icons-fluent"))
    compileOnly(project(":icon-packs:lite-icons-tabler"))
    compileOnly(project(":icon-packs:lite-icons-antd"))
}

xicons {
    useXIcons {
        swing()
    }
}

tasks.register<JavaExec>("jvmRun") {
    group = "application"
    description = "Runs the annotation Swing sample."
    mainClass.set("samples.annotations.swing.SwingMainKt")
    classpath = sourceSets["main"].runtimeClasspath
}
