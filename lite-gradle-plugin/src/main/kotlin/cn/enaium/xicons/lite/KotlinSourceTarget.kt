package cn.enaium.xicons.lite

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

/**
 * Chooses the Kotlin source set that receives generated Compose/ImGui icons:
 * `commonMain` for Kotlin Multiplatform and `main` for Kotlin JVM/Android.
 */
internal class KotlinSourceTarget(private val project: Project) {

    private var pluginId: String? = null
    private var sourceSetName: String? = null
    private val pending = mutableListOf<Pair<TaskProvider<out Task>, Provider<Directory>>>()

    init {
        register("org.jetbrains.kotlin.multiplatform", "commonMain")
        register("org.jetbrains.kotlin.jvm", "main")
        register("org.jetbrains.kotlin.android", "main")
    }

    val isApplied: Boolean
        get() = sourceSetName != null

    val sourceSetNameOrNull: String?
        get() = sourceSetName

    fun sourceSetSourceDirs(): List<java.io.File> {
        val id = pluginId ?: return emptyList()
        val sourceSet = sourceSetName ?: return emptyList()
        val kotlin = project.extensions.getByType(KotlinProjectExtension::class.java)
        return kotlin.sourceSets.getByName(sourceSet).kotlin.srcDirs.toList()
    }

    fun attach(task: TaskProvider<out Task>, outputDir: Provider<Directory>) {
        val id = pluginId
        val sourceSet = sourceSetName
        if (id != null && sourceSet != null) {
            attachNow(id, sourceSet, task, outputDir)
        } else {
            pending.add(task to outputDir)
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
            sourceSetName = sourceSet
            val queued = pending.toList()
            pending.clear()
            queued.forEach { (task, outputDir) -> attachNow(id, sourceSet, task, outputDir) }
        }
    }

    private fun attachNow(
        id: String,
        sourceSet: String,
        task: TaskProvider<out Task>,
        outputDir: Provider<Directory>,
    ) {
        project.pluginManager.withPlugin(id) {
            val kotlin = project.extensions.getByType(KotlinProjectExtension::class.java)
            kotlin.sourceSets.getByName(sourceSet).kotlin.srcDir(outputDir)
        }
    }
}
