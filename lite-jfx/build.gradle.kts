import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    `java-library`
    id("com.vanniktech.maven.publish")
}

// JavaFX publishes one jar per platform. The library only needs the API to
// compile; consumers bring their own JavaFX runtime (for example through the
// org.openjfx.javafxplugin Gradle plugin).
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

dependencies {
    compileOnly(variantOf(libs.javafx.base) { classifier(javafxPlatform) })
    compileOnly(variantOf(libs.javafx.graphics) { classifier(javafxPlatform) })
    compileOnly(variantOf(libs.javafx.controls) { classifier(javafxPlatform) })
}

java {
    // JavaFX 27 class files target Java 25; the produced library still targets 8.
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}
