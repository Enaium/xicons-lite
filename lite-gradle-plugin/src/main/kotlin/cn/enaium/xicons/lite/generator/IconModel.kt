package cn.enaium.xicons.lite.generator

import cn.enaium.xicons.lite.svg.SvgShape
import cn.enaium.xicons.lite.svg.extractViewBox
import cn.enaium.xicons.lite.svg.parseSvg
import cn.enaium.xicons.lite.svg.parseViewBox
import java.io.File

internal data class ParsedIcon(
    val className: String,
    val sourceFile: File,
    val viewBoxWidth: Double,
    val viewBoxHeight: Double,
    val shapes: List<SvgShape>
)

internal fun loadIcon(file: File, className: String, floats: Boolean): ParsedIcon =
    loadIcon(file.readText(), file, className, floats)

internal fun loadIcon(content: String, sourceFile: File, className: String, floats: Boolean): ParsedIcon {
    val (width, height) = parseViewBox(extractViewBox(content))
    return ParsedIcon(
        className = className,
        sourceFile = sourceFile,
        viewBoxWidth = width,
        viewBoxHeight = height,
        shapes = parseSvg(content, floats)
    )
}

/** Path commands per generated helper method (JVM methods are capped at 64KB of bytecode). */
internal const val COMMANDS_PER_METHOD = 250
