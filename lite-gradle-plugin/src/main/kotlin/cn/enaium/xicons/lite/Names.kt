package cn.enaium.xicons.lite

import org.gradle.api.GradleException
import java.util.Locale

/** Java/Kotlin package segments that cannot be used without backticks. */
private val RESERVED_PACKAGE_SEGMENTS = setOf(
    // Java keywords
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
    "class", "const", "continue", "default", "do", "double", "else", "enum",
    "extends", "final", "finally", "float", "for", "goto", "if", "implements",
    "import", "instanceof", "int", "interface", "long", "native", "new",
    "package", "private", "protected", "public", "return", "short", "static",
    "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
    "transient", "try", "void", "volatile", "while", "true", "false", "null",
    "_",
    // Kotlin hard keywords that are not already covered above
    "as", "in", "is", "object", "typealias", "typeof", "val", "var", "when"
)

private val SEGMENT = Regex("[A-Za-z_][A-Za-z0-9_]*")

internal fun requirePackageName(value: String) {
    val invalid = value.split('.').firstOrNull { !SEGMENT.matches(it) || it in RESERVED_PACKAGE_SEGMENTS }
    if (value.isBlank() || invalid != null) {
        throw GradleException(
            "xicons.packageName '$value' is not a valid Java/Kotlin package name" +
                (invalid?.let { " ('$it' is not a valid or is a reserved segment)" } ?: "")
        )
    }
}

internal fun requireLibraryName(value: String) {
    if (!SEGMENT.matches(value) || value in RESERVED_PACKAGE_SEGMENTS) {
        throw GradleException(
            "xicons library name '$value' is not a valid package segment. " +
                "Use letters, digits and underscores, starting with a letter or underscore, " +
                "and avoid Java/Kotlin keywords."
        )
    }
}

/**
 * Turns an SVG file name into a public Java/Kotlin class name:
 * `arrow-left.2.svg` becomes `ArrowLeft2`, `2x.svg` becomes `_2x`.
 */
internal fun classNameFor(fileName: String): String {
    val parts = fileName.split(Regex("[^A-Za-z0-9]+")).filter { it.isNotEmpty() }
    val joined = parts.joinToString("") { part ->
        part.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.ROOT) else char.toString()
        }
    }
    val base = joined.ifEmpty { "Icon" }
    return if (base.first().isDigit()) "_$base" else base
}

internal fun formatNumber(value: Double): String {
    if (value == value.toLong().toDouble()) return value.toLong().toString()
    return value.toString()
}

internal fun formatFloat(value: Double): String {
    val text = formatNumber(value)
    return if (text.contains('.')) "${text}f" else "$text.0f"
}
