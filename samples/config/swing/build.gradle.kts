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
    implementation(project(":lite-swing"))
}

xicons {
    swing {
        packageName.set("samples.config.icons.swing")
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
    description = "Runs the configured SVG Swing sample."
    mainClass.set("samples.config.swing.SwingMainKt")
    classpath = sourceSets["main"].runtimeClasspath
}
