import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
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
            mainClass.set("samples.config.imgui.ImguiMainKt")
        }
    }

    wasmJs {
        browser()
    }

    iosArm64()
    iosX64()
    iosSimulatorArm64()

    macosArm64 {
        binaries {
            executable {
                entryPoint = "samples.config.imgui.main"
            }
        }
    }
    macosX64()

    tvosArm64()
    tvosSimulatorArm64()

    watchosArm64()
    watchosSimulatorArm64()
    watchosDeviceArm64()

    linuxX64()
    linuxArm64()

    mingwX64()

    androidNativeArm32()
    androidNativeArm64()
    androidNativeX64()
    androidNativeX86()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":lite-imgui"))
        }
        jvmMain.dependencies {
            implementation(libs.sdl.kmp)
        }
        macosMain.dependencies {
            implementation(libs.sdl.kmp)
        }
    }
}

xicons {
    imgui {
        packageName.set("samples.config.icons.imgui")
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
    description = "Runs the configured SVG ImGui sample on the macOS native target."
    dependsOn(macosExecutable.runTaskProvider!!)
}

tasks.withType<JavaExec>().configureEach {
    if (name == "jvmRun" && System.getProperty("os.name").lowercase().contains("mac")) {
        jvmArgs("--enable-native-access=ALL-UNNAMED", "-XstartOnFirstThread")
    }
}
