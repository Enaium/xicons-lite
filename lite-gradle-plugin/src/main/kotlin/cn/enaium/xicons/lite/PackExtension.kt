package cn.enaium.xicons.lite

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFile
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import org.gradle.api.provider.Property
import org.gradle.api.tasks.TaskProvider
import cn.enaium.xicons.lite.task.GeneratePackTask

/**
 * Configuration of a compile-only icon resource pack.
 *
 * A pack contains SVG files, generated marker interfaces (one per icon) and a
 * catalog zip. Consumers add the pack as `compileOnly` and select interfaces
 * with `@UseXIcons`; no icon SVG or interface ships in the consumer runtime.
 */
class PackExtension internal constructor(objects: ObjectFactory) {

    /** Package of the generated marker interfaces, e.g. `cn.enaium.xicons.icons.fluent`. */
    val packageName: Property<String> = objects.property(String::class.java)

    /** SVG files or directories containing SVG files. */
    val sources: ConfigurableFileCollection = objects.fileCollection()

    /**
     * Adds SVG files or directories. A directory is scanned recursively.
     */
    fun from(vararg paths: Any) {
        sources.from(*paths)
    }

    fun from(paths: Iterable<*>) {
        sources.from(paths)
    }

    internal var configured: Boolean = false

    internal var task: TaskProvider<GeneratePackTask>? = null

    internal var catalogFile: Provider<RegularFile>? = null
}
