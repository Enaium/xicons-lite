package cn.enaium.xicons.lite

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import java.util.Locale

internal fun Project.createXIconsExtension(): XIconsExtension =
    extensions.create("xicons", XIconsExtension::class.java)

internal fun generateTaskName(framework: FrameworkIconsExtension, library: String): String =
    "generateXicons${framework.taskPrefix}${library.uppercaseFirstChar()}"

internal fun Project.registerAggregateTask(name: String, taskType: Class<out Task>, description: String) {
    val taskContainer = tasks
    taskContainer.register(name) {
        group = "xicons"
        this.description = description
        dependsOn(taskContainer.withType(taskType))
    }
}

/** Validates every configured framework after the project has been evaluated. */
internal fun Project.validateXIconsExtension(
    extension: XIconsExtension,
    kotlinTarget: KotlinSourceTarget,
) {
    afterEvaluate {
        val frameworks = listOf(
            extension.swingConfig,
            extension.jfxConfig,
            extension.composeConfig,
            extension.imguiConfig,
            extension.compencilConfig,
        )
        val active = frameworks.filter { it.configured || it.libraries.isNotEmpty() }
        val hasPack = extension.packConfig.configured
        val hasUseXIcons = extension.useXIconsConfig.configured
        if (active.isEmpty() && !hasPack && !hasUseXIcons) {
            throw GradleException(
                "No xicons framework, pack or useXIcons block configured. Add at least one block in xicons:\n" +
                    "xicons {\n" +
                    "    swing { libraries { create(\"fluent\") { from(\"icons/fluent\") } } }\n" +
                    "}"
            )
        }
        active.forEach { validateLibraries(it) }

        if (hasPack) {
            if (!kotlinTarget.isApplied) {
                throw GradleException(
                    "xicons.pack requires a Kotlin plugin (Kotlin Multiplatform, Kotlin JVM or Kotlin Android)."
                )
            }
            if (!extension.packConfig.packageName.isPresent) {
                throw GradleException("xicons.pack.packageName must be configured.")
            }
            requirePackageName(extension.packConfig.packageName.get())
        }

        if (hasUseXIcons) {
            if (!kotlinTarget.isApplied) {
                throw GradleException(
                    "xicons.useXIcons requires a Kotlin plugin (Kotlin Multiplatform, Kotlin JVM or Kotlin Android)."
                )
            }
            val selected = extension.useXIconsConfig.frameworks
            if (selected.isEmpty()) {
                throw GradleException(
                    "xicons.useXIcons requires at least one framework (compose, compencil, imgui, swing or jfx)."
                )
            }
            if ((selected.contains("swing") || selected.contains("jfx")) &&
                !kotlinTarget.hasJvmTarget()
            ) {
                throw GradleException(
                    "xicons.useXIcons.swing()/jfx() requires a Kotlin project with a JVM target."
                )
            }
        }

        val javaFrameworks = active.filter { it.id == "swing" || it.id == "jfx" }
        if (javaFrameworks.isNotEmpty() &&
            !kotlinTarget.hasJvmTarget() &&
            !plugins.hasPlugin("java")
        ) {
            throw GradleException(
                "Swing/JavaFX xicons generation requires a Kotlin project with a JVM target " +
                    "(or the Java plugin)."
            )
        }

        val kotlinFrameworks = active.filter { it.id == "compose" || it.id == "imgui" || it.id == "compencil" }
        if (kotlinFrameworks.isNotEmpty() && !kotlinTarget.isApplied) {
            throw GradleException(
                "Compose/ImGui/Compencil xicons generation requires a Kotlin plugin " +
                    "(Kotlin Multiplatform, Kotlin JVM or Kotlin Android)."
            )
        }
    }
}

internal fun validateLibraries(framework: FrameworkIconsExtension) {
    if (framework.libraries.isEmpty()) {
        throw GradleException(
            "No xicons libraries configured for ${framework.displayName}.\n" +
                "Add at least one library in the ${framework.id} block:\n" +
                "xicons {\n" +
                "    ${framework.id} {\n" +
                "        libraries {\n" +
                "            create(\"fluent\") { from(\"icons/fluent\") }\n" +
                "        }\n" +
                "    }\n" +
                "}"
        )
    }
    requirePackageName(framework.packageName.get())
    val seen = mutableSetOf<String>()
    framework.libraries.forEach { library ->
        requireLibraryName(library.name)
        if (!seen.add(library.name.lowercase(Locale.ROOT))) {
            throw GradleException(
                "xicons ${framework.displayName} library names must be unique ignoring case " +
                    "('${library.name}' is declared twice)."
            )
        }
    }
}
