import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.xicons)
}

@OptIn(ExperimentalWasmDsl::class, ExperimentalKotlinGradlePluginApi::class)
kotlin {
    applyDefaultHierarchyTemplate()
    jvmToolchain(25)

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_25)
        }
        mainRun {
            mainClass.set("samples.config.compose.ComposeMainKt")
        }
    }

    js {
        browser()
    }

    wasmJs {
        browser()
    }

    iosArm64()
    iosSimulatorArm64()
    macosArm64 {
        binaries {
            executable {
                entryPoint = "samples.config.compose.main"
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}

xicons {
    compose {
        packageName.set("samples.config.icons.compose")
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

val macosExecutable = (kotlin.targets.getByName("macosArm64") as KotlinNativeTarget)
    .binaries.getExecutable("debug")

tasks.register("nativeRun") {
    group = "application"
    description = "Runs the configured SVG Compose sample on the macOS native target."
    dependsOn(macosExecutable.runTaskProvider!!)
}
