package cn.enaium.xicons.lite.task

import cn.enaium.xicons.lite.classNameFor
import cn.enaium.xicons.lite.generator.JavaIconWriter
import cn.enaium.xicons.lite.generator.RESERVED_JAVA_CLASS_NAMES
import cn.enaium.xicons.lite.generator.loadIcon
import cn.enaium.xicons.lite.generator.svgFiles
import cn.enaium.xicons.lite.requireLibraryName
import cn.enaium.xicons.lite.requirePackageName
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Generates one Java class per SVG file for Swing or JavaFX.
 */
@CacheableTask
abstract class GenerateJavaIconsTask : DefaultTask() {

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val libraryName: Property<String>

    /** `true` generates JavaFX icons, `false` generates Swing icons. */
    @get:Input
    abstract val jfx: Property<Boolean>

    /**
     * Swing draws strokes after the geometry has been scaled into the 24x24
     * viewport, so stroke widths must be scaled explicitly. JavaFX scales the
     * whole node, stroke included.
     */
    @get:Input
    abstract val scaleStrokeWidth: Property<Boolean>

    @get:InputFiles
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val packageName = packageName.get()
        val library = libraryName.get()
        requirePackageName(packageName)
        requireLibraryName(library)

        val files = svgFiles(sources)
        if (files.isEmpty()) {
            throw GradleException(
                "No SVG files found for xicons library '$library'. " +
                    "Add SVG files to the sources of that library."
            )
        }

        val icons = files.map { file ->
            val className = classNameFor(file.nameWithoutExtension)
            if (className in RESERVED_JAVA_CLASS_NAMES) {
                throw GradleException(
                    "SVG '$file' maps to the reserved class name '$className'. Rename the file."
                )
            }
            className to file
        }
        val duplicates = icons.groupBy({ it.first }, { it.second }).filterValues { it.size > 1 }
        if (duplicates.isNotEmpty()) {
            throw GradleException(
                duplicates.entries.joinToString(
                    prefix = "SVG files map to the same generated class name:\n",
                    separator = "\n"
                ) { (name, filesWithName) ->
                    "  $name <- ${filesWithName.joinToString { it.absolutePath }}"
                }
            )
        }

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        val packageDir = File(outDir, "$packageName.$library".replace('.', File.separatorChar))
        packageDir.mkdirs()

        icons.forEach { (className, file) ->
            val icon = try {
                loadIcon(file, className, floats = false)
            } catch (e: Exception) {
                throw GradleException("Failed to parse SVG '$file': ${e.message}", e)
            }
            if (icon.shapes.isEmpty()) {
                throw GradleException("SVG '$file' contains no drawable shapes.")
            }
            val source = JavaIconWriter.render(
                packageName = "$packageName.$library",
                icon = icon,
                jfx = jfx.get(),
                scaleStrokeWidth = scaleStrokeWidth.get(),
            )
            File(packageDir, "$className.java").writeText(source)
        }
        logger.info("Generated ${icons.size} icon(s) for '$library' in $packageDir")
    }
}
