import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    id("com.vanniktech.maven.publish")
}

kotlin {
    applyDefaultHierarchyTemplate()
    explicitApi()

    jvmToolchain(21)

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    js {
        browser()
    }

    wasmJs {
        browser()
    }

    macosArm64()
    macosX64()

    linuxX64()
    linuxArm64()

    mingwX64()

    iosArm64()
    iosX64()
    iosSimulatorArm64()

    tvosArm64()
    tvosX64()
    tvosSimulatorArm64()

    watchosArm64()
    watchosX64()
    watchosSimulatorArm64()
    watchosDeviceArm64()

    androidNativeArm32()
    androidNativeArm64()
    androidNativeX64()
    androidNativeX86()

    sourceSets {
        commonMain.dependencies {
            // Pure runtime marker + annotation; no dependencies.
        }
    }
}
