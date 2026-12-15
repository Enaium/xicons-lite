package cn.enaium.xicons.lite.task

import cn.enaium.xicons.lite.classNameFor
import cn.enaium.xicons.lite.generator.loadIcon
import cn.enaium.xicons.lite.generator.svgFiles
import cn.enaium.xicons.lite.imgui.ImguiIconWriter
import cn.enaium.xicons.lite.imgui.RESERVED_IMGUI_NAMES
import cn.enaium.xicons.lite.requireLibraryName
import cn.enaium.xicons.lite.requirePackageName
import org.gradle.api.GradleException
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Generates one Kotlin file per SVG with a public [cn.enaium.xicons.imgui.Icon]
 * property and pre-flattened, pre-tessellated [cn.enaium.xicons.imgui.IconData].
 */
@CacheableTask
abstract class GenerateImguiIconsTask : GenerateKotlinIconsTask() {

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
            if (className in RESERVED_IMGUI_NAMES) {
                throw GradleException(
                    "SVG '$file' maps to the reserved name '$className'. Rename the file."
                )
            }
            className to file
        }
        val duplicates = icons.groupBy({ it.first }, { it.second }).filterValues { it.size > 1 }
        if (duplicates.isNotEmpty()) {
            throw GradleException(
                duplicates.entries.joinToString(
                    prefix = "SVG files map to the same generated icon name:\n",
                    separator = "\n"
                ) { (name, conflict) ->
                    "  $name <- ${conflict.joinToString { it.absolutePath }}"
                }
            )
        }

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        icons.forEach { (className, file) ->
            val icon = try {
                loadIcon(file, className, floats = false)
            } catch (e: Exception) {
                throw GradleException("Failed to parse SVG '$file': ${e.message}", e)
            }
            if (icon.shapes.isEmpty()) {
                throw GradleException("SVG '$file' contains no drawable shapes.")
            }
            try {
                ImguiIconWriter.write(outDir, "$packageName.$library", icon)
            } catch (e: Exception) {
                throw GradleException("Failed to generate ImGui icon '$file': ${e.message}", e)
            }
        }
        logger.info("Generated ${icons.size} ImGui icon(s) for '$library' in $outDir")
    }
}
