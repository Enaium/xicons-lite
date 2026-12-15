import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compencil)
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
            mainClass.set("samples.config.compencil.CompencilMainKt")
        }
    }

    js {
        browser()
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
                entryPoint = "samples.config.compencil.main"
            }
        }
    }
    macosX64()

    tvosArm64()
    tvosX64()
    tvosSimulatorArm64()

    watchosArm64()
    watchosX64()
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
            implementation(libs.compencil.runtime)
            implementation(libs.compencil.ui)
            implementation(libs.compencil.foundation)
            implementation(libs.compencil.graphics)
            implementation(libs.compencil.material3)
        }
        jvmMain.dependencies {
            implementation(libs.sdl.kmp)
            implementation(libs.compencil.platform.sdl)
            implementation(libs.compencil.thorvg)
        }
        macosMain.dependencies {
            implementation(libs.sdl.kmp)
            implementation(libs.compencil.platform.sdl)
            implementation(libs.compencil.thorvg)
        }
    }
}

xicons {
    compencil {
        packageName.set("samples.config.icons.compencil")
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
    description = "Runs the configured SVG Compencil sample on the macOS native target."
    dependsOn(macosExecutable.runTaskProvider!!)
}

tasks.withType<JavaExec>().configureEach {
    if (name == "jvmRun" && System.getProperty("os.name").lowercase().contains("mac")) {
        jvmArgs("--enable-native-access=ALL-UNNAMED", "-XstartOnFirstThread")
    }
}
