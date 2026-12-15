import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    id("com.vanniktech.maven.publish")
    alias(libs.plugins.xicons)
}

kotlin {
    jvmToolchain(21)
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }
    wasmJs {
        browser()
    }
    macosArm64()
}

xicons {
    pack {
        packageName.set("cn.enaium.xicons.icons.carbon")
        from(rootProject.layout.buildDirectory.dir("icon-sources/carbon"))
    }
}

tasks.named("generateXiconsPack") {
    dependsOn(rootProject.tasks.named("syncIconSources"))
}
