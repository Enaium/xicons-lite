package cn.enaium.xicons.lite.task

import cn.enaium.xicons.lite.annotation.AnnotatedIcon
import cn.enaium.xicons.lite.annotation.AnnotatedObject
import cn.enaium.xicons.lite.annotation.AnnotationParser
import cn.enaium.xicons.lite.annotation.CatalogReader
import cn.enaium.xicons.lite.annotation.PathIconAnnotationWriter
import cn.enaium.xicons.lite.compencil.CompencilIconWriter
import cn.enaium.xicons.lite.generator.ComposeIconWriter
import cn.enaium.xicons.lite.imgui.ImguiIconWriter
import cn.enaium.xicons.lite.generator.loadIcon
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Scans Kotlin sources for `@UseXIcons` annotated objects, resolves the icon
 * interfaces against the compile-only pack catalogs, and generates runtime
 * icon implementations for the selected framework.
 */
@CacheableTask
abstract class GenerateAnnotatedIconsTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val kotlinSources: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val catalogZips: ConfigurableFileCollection

    @get:Input
    abstract val framework: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val frameworkName = framework.get()
        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        val kotlinDir = File(outDir, "kotlin")
        kotlinDir.mkdirs()

        val sourceFiles = kotlinSources.asFileTree.files.filter {
            it.isFile && it.extension.equals("kt", ignoreCase = true)
        }
        val usages = AnnotationParser.parse(sourceFiles)
        if (usages.isEmpty()) return

        val catalogs = CatalogReader.read(catalogZips.files)
        val seenObjects = mutableSetOf<String>()
        val annotatedObjects = usages.map { usage ->
            if (usage.packageName.isEmpty()) {
                throw GradleException(
                    "@UseXIcons at ${usage.file}:${usage.line} must annotate an object in a named package."
                )
            }
            val objectFqn = "${usage.packageName}.${usage.objectName}"
            if (!seenObjects.add(objectFqn)) {
                throw GradleException(
                    "More than one @UseXIcons annotation targets object '$objectFqn'."
                )
            }
            val icons = mutableListOf<AnnotatedIcon>()
            val seenProperties = mutableMapOf<String, String>()
            usage.references.forEach { reference ->
                val catalogIcon = usage.candidateInterfaces(reference).firstNotNullOfOrNull { catalogs[it] }
                    ?: throw GradleException(
                        "Cannot resolve icon '$reference' in @UseXIcons at ${usage.file}:${usage.line}. " +
                            "Add the icon pack containing that interface as a compileOnly dependency " +
                            "(so its catalog zip is added to the annotated generator)."
                    )
                val propertyName = catalogIcon.interfaceFqn.substringAfterLast('.')
                if (!Regex("[A-Za-z_][A-Za-z0-9_]*").matches(propertyName)) {
                    throw GradleException(
                        "Icon interface '${catalogIcon.interfaceFqn}' does not have a valid simple name."
                    )
                }
                val previous = seenProperties.putIfAbsent(propertyName, reference)
                if (previous != null) {
                    throw GradleException(
                        "@UseXIcons at ${usage.file}:${usage.line} lists two icons that both map to " +
                            "property '$propertyName' ('$previous' and '$reference')."
                    )
                }
                val icon = try {
                    loadIcon(
                        content = catalogIcon.svgContent,
                        sourceFile = File(catalogIcon.source),
                        className = propertyName,
                        floats = frameworkName != "swing" && frameworkName != "jfx",
                    )
                } catch (e: Exception) {
                    throw GradleException(
                        "Failed to parse SVG for icon '${catalogIcon.interfaceFqn}' " +
                            "from ${catalogIcon.source}: ${e.message}",
                        e,
                    )
                }
                if (icon.shapes.isEmpty()) {
                    throw GradleException(
                        "SVG for icon '${catalogIcon.interfaceFqn}' from ${catalogIcon.source} " +
                            "contains no drawable shapes."
                    )
                }
                icons += AnnotatedIcon(propertyName, catalogIcon.interfaceFqn, icon)
            }
            AnnotatedObject(
                packageName = usage.packageName,
                generatedPackageName = "${usage.packageName}.$frameworkName",
                objectName = usage.objectName,
                sourceFile = usage.file.absolutePath,
                icons = icons,
            )
        }

        annotatedObjects.forEach { annotated ->
            when (frameworkName) {
                "compose" -> ComposeIconWriter.writeAnnotatedObject(kotlinDir, annotated)
                "compencil" -> CompencilIconWriter.writeAnnotatedObject(kotlinDir, annotated)
                "imgui" -> ImguiIconWriter.writeAnnotatedObject(kotlinDir, annotated)
                "swing" -> PathIconAnnotationWriter.writeAnnotatedObject(kotlinDir, annotated, jfx = false)
                "jfx" -> PathIconAnnotationWriter.writeAnnotatedObject(kotlinDir, annotated, jfx = true)
                else -> throw GradleException("Unsupported xicons.useXIcons framework '$frameworkName'.")
            }
        }
    }
}
