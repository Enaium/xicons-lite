import org.gradle.plugin.compatibility.compatibility

plugins {
    `kotlin-dsl`
    `java-gradle-plugin`
    `maven-publish`
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.gradle.plugin.publish)
}

group = "cn.enaium.xicons"
version = "1.0.1"

repositories {
    mavenCentral()
    gradlePluginPortal()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

dependencies {
    implementation(libs.kotlinpoet)
    implementation(libs.gson)
    // Only used to attach generated Kotlin sources to Kotlin source sets. The
    // classes are supplied by the Kotlin plugin of the consuming build.
    compileOnly(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    website.set("https://github.com/Enaium/xicons-lite")
    vcsUrl.set("https://github.com/Enaium/xicons-lite.git")
    plugins {
        create("xicons") {
            id = "cn.enaium.xicons"
            implementationClass = "cn.enaium.xicons.lite.XIconsPlugin"
            displayName = "XIcons Lite"
            description = "Generates Swing, JavaFX, Compose, Compencil and ImGui icons from SVG files at build time."
            tags.set(listOf("icons", "icon-pack", "svg", "compose", "swing", "javafx", "imgui", "compencil"))
            compatibility {
                features {
                    configurationCache = false
                }
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()
    pom {
        name.set("XIcons Lite Gradle plugin")
        description.set("Generates icon sources from SVG files at build time.")
        url.set("https://github.com/Enaium/xicons-lite")
        licenses {
            license {
                name.set("MIT")
                url.set("https://mit-license.org/")
            }
        }
        developers {
            developer {
                name.set("Enaium")
                url.set("https://github.com/Enaium")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/Enaium/xicons-lite.git")
            developerConnection.set("scm:git:ssh://github.com/Enaium/xicons-lite.git")
            url.set("https://github.com/Enaium/xicons-lite")
        }
    }
}
