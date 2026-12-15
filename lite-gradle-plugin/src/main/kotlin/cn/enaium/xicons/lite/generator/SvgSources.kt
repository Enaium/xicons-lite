package cn.enaium.xicons.lite.generator

import org.gradle.api.file.FileCollection
import java.io.File

/** All SVG files in [sources], recursively, in a deterministic order. */
internal fun svgFiles(sources: FileCollection): List<File> =
    sources.asFileTree.files
        .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
        .sortedBy { it.absolutePath }
