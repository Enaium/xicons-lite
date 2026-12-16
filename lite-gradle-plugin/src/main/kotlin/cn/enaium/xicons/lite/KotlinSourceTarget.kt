package cn.enaium.xicons.lite

import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSetContainer
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/**
 * Chooses the Kotlin source set that receives generated framework sources:
 * `commonMain` for Kotlin Multiplatform and `main` for Kotlin JVM/Android.
 * JVM-only outputs (Swing/JavaFX) use the JVM source set when the project is
 * multiplatform.
 */
internal class KotlinSourceTarget(private val project: Project) {

    private var pluginId: String? = null
    private var defaultSourceSetName: String? = null
    private val pending = mutableListOf<Provider<Directory>>()
    private val pendingJvm = mutableListOf<Provider<Directory>>()

    init {
        register("org.jetbrains.kotlin.multiplatform", "commonMain")
        register("org.jetbrains.kotlin.jvm", "main")
        register("org.jetbrains.kotlin.android", "main")
    }

    val isApplied: Boolean
        get() = sourceSetNameOrNull != null

    val sourceSetNameOrNull: String?
        get() = defaultSourceSetName

    /** Source sets that can contain Java sources and JVM-only generated Kotlin. */
    fun jvmSourceSetNames(): Set<String> = when (pluginId) {
        "org.jetbrains.kotlin.multiplatform" -> {
            val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
            kotlin.targets
                .filter { it.platformType == KotlinPlatformType.jvm }
                .mapTo(linkedSetOf()) { "${it.name}Main" }
        }
        null -> emptySet()
        else -> setOf("main")
    }

    /** Whether the project has a JVM target that can consume Swing/JavaFX. */
    fun hasJvmTarget(): Boolean {
        val id = pluginId ?: return false
        if (id != "org.jetbrains.kotlin.multiplatform") return true
        val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
        return kotlin.targets.any { it.platformType == KotlinPlatformType.jvm }
    }

    fun sourceSetSourceDirs(): List<java.io.File> {
        if (!isApplied) return emptyList()
        val kotlin = project.extensions.getByType(KotlinProjectExtension::class.java)
        return kotlin.sourceSets
            .filter { it.name == "main" || it.name.endsWith("Main") }
            .flatMap { it.kotlin.srcDirs }
            .distinct()
    }

    /**
     * Adds generated sources to the plugin's default Kotlin source set. The
     * source set may be declared after this call (for example, `jvmMain` is
     * created when the sample declares its JVM target).
     */
    fun attach(outputDir: Provider<Directory>) {
        if (isApplied) {
            attachNow(defaultSourceSetName!!, outputDir)
        } else {
            pending.add(outputDir)
        }
    }

    /** Adds generated Java sources to the JVM source set. */
    fun attachJava(outputDir: Provider<Directory>) {
        project.pluginManager.withPlugin("java-base") {
            val sourceSets = project.extensions.getByType(SourceSetContainer::class.java)
            sourceSets.configureEach {
                if (name == "main" || name in jvmSourceSetNames()) {
                    java.srcDir(outputDir)
                }
            }
        }
    }

    /**
     * Adds generated Kotlin sources to the project's JVM source set. The target
     * name is resolved when the source set is created, so `jvm("desktop")` and
     * other custom target names work as well.
     */
    fun attachJvm(outputDir: Provider<Directory>) {
        val id = pluginId
        if (id == null) {
            pendingJvm.add(outputDir)
            return
        }
        project.pluginManager.withPlugin(id) {
            val kotlin = project.extensions.getByType(KotlinProjectExtension::class.java)
            kotlin.sourceSets.configureEach {
                if (this.name in jvmSourceSetNames()) {
                    this.kotlin.srcDir(outputDir)
                }
            }
        }
    }

    private fun register(id: String, sourceSet: String) {
        project.pluginManager.withPlugin(id) {
            if (pluginId != null) return@withPlugin
            if (id == "org.jetbrains.kotlin.jvm" &&
                project.plugins.hasPlugin("org.jetbrains.kotlin.multiplatform")
            ) {
                return@withPlugin
            }
            pluginId = id
            defaultSourceSetName = sourceSet
            pending.forEach { outputDir -> attachNow(sourceSet, outputDir) }
            pending.clear()
            pendingJvm.forEach { outputDir -> attachJvm(outputDir) }
            pendingJvm.clear()
        }
    }

    private fun attachNow(sourceSet: String, outputDir: Provider<Directory>) {
        val id = pluginId ?: return
        project.pluginManager.withPlugin(id) {
            val kotlin = project.extensions.getByType(KotlinProjectExtension::class.java)
            kotlin.sourceSets.configureEach {
                if (this.name == sourceSet) {
                    this.kotlin.srcDir(outputDir)
                }
            }
        }
    }
}
