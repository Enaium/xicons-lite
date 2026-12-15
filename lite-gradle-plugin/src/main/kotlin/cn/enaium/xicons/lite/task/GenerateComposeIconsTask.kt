package cn.enaium.xicons.lite.task

import cn.enaium.xicons.lite.classNameFor
import cn.enaium.xicons.lite.generator.ComposeIcon
import cn.enaium.xicons.lite.generator.ComposeIconWriter
import cn.enaium.xicons.lite.generator.vectorStyleOf
import cn.enaium.xicons.lite.generator.loadIcon
import cn.enaium.xicons.lite.generator.svgFiles
import cn.enaium.xicons.lite.requireLibraryName
import cn.enaium.xicons.lite.requirePackageName
import org.gradle.api.GradleException
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.Locale

/**
 * Generates one Compose `ImageVector` property per SVG file, plus the object
 * that groups them by icon style.
 */
@CacheableTask
abstract class GenerateComposeIconsTask : GenerateKotlinIconsTask() {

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
            val (style, property) = vectorStyleOf(className)
            Triple(className, style, property) to file
        }

        val duplicateClasses = icons.groupBy({ it.first.first }, { it.second }).filterValues { it.size > 1 }
        if (duplicateClasses.isNotEmpty()) {
            throw GradleException(
                duplicateClasses.entries.joinToString(
                    prefix = "SVG files map to the same generated icon name:\n",
                    separator = "\n"
                ) { (name, conflict) ->
                    "  $name <- ${conflict.joinToString { it.absolutePath }}"
                }
            )
        }
        val duplicateProperties = icons
            .groupBy({ "${it.first.second}.${it.first.third}" }, { it.second })
            .filterValues { it.size > 1 }
        if (duplicateProperties.isNotEmpty()) {
            throw GradleException(
                duplicateProperties.entries.joinToString(
                    prefix = "SVG files map to the same Compose property:\n",
                    separator = "\n"
                ) { (name, conflict) ->
                    "  $name <- ${conflict.joinToString { it.absolutePath }}"
                }
            )
        }

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        val styles = linkedSetOf<String>()
        val collectionName = library.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.ROOT) else char.toString()
        } + "Icons"

        icons.forEach { (parts, file) ->
            val (className, style, propertyName) = parts
            styles.add(style)
            val icon = try {
                loadIcon(file, className, floats = true)
            } catch (e: Exception) {
                throw GradleException("Failed to parse SVG '$file': ${e.message}", e)
            }
            if (icon.shapes.isEmpty()) {
                throw GradleException("SVG '$file' contains no drawable shapes.")
            }
            ComposeIconWriter.writeIcon(
                outputDir = outDir,
                packageName = "$packageName.$library",
                collectionPackageName = packageName,
                collectionName = collectionName,
                icon = ComposeIcon(icon, propertyName, style),
            )
        }
        ComposeIconWriter.writeCollection(
            outputDir = outDir,
            packageName = packageName,
            collectionName = collectionName,
            styles = styles,
        )
        logger.info("Generated ${icons.size} Compose icon(s) for '$library' in $outDir")
    }
}
