package cn.enaium.xicons.lite.annotation

import org.gradle.api.GradleException
import java.io.File

internal data class UseXIconsUsage(
    val file: File,
    val packageName: String,
    val objectName: String,
    val imports: Map<String, String>,
    val wildcardImports: List<String>,
    val references: List<String>,
    val line: Int,
) {
    /**
     * Returns fully-qualified interface names in resolution order for a class
     * literal reference. Explicit imports win, then same package, then
     * wildcard imports.
     */
    fun candidateInterfaces(reference: String): List<String> {
        val packagePrefix = if (packageName.isEmpty()) "" else "$packageName."
        val result = linkedSetOf<String>()
        val dot = reference.indexOf('.')
        if (dot > 0) {
            val first = reference.substring(0, dot)
            imports[first]?.let { result += it + reference.substring(dot) }
            result += reference
            result += packagePrefix + reference
            wildcardImports.forEach { result += "$it.$reference" }
        } else {
            imports[reference]?.let { result += it }
            result += packagePrefix + reference
            wildcardImports.forEach { result += "$it.$reference" }
        }
        return result.toList()
    }
}

internal object AnnotationParser {

    fun parse(files: Collection<File>): List<UseXIconsUsage> {
        val usages = mutableListOf<UseXIconsUsage>()
        files.filter { it.isFile && it.extension.equals("kt", ignoreCase = true) }
            .sortedBy { it.absolutePath }
            .forEach { file ->
                val raw = file.readText()
                if (!raw.contains("UseXIcons")) return@forEach
                usages += parseFile(file, raw)
            }
        return usages
    }

    private fun parseFile(file: File, raw: String): List<UseXIconsUsage> {
        val code = stripCommentsAndStrings(raw)
        if (!code.contains("UseXIcons")) return emptyList()

        val packageName = Regex(
            """(?m)^[ \t]*package[ \t]+([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)*)[ \t]*;?[ \t]*$"""
        ).find(code)?.groupValues?.get(1) ?: ""

        val imports = linkedMapOf<String, String>()
        val wildcardImports = mutableListOf<String>()
        val importRegex = Regex(
            """(?m)^[ \t]*import[ \t]+([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)*)(\.\*)?(?:[ \t]+as[ \t]+([A-Za-z_][A-Za-z0-9_]*))?[ \t]*;?[ \t]*$"""
        )
        importRegex.findAll(code).forEach { match ->
            val path = match.groupValues[1]
            if (match.groupValues[2].isNotEmpty()) {
                wildcardImports += path
            } else {
                val alias = match.groupValues[3].ifEmpty { path.substringAfterLast('.') }
                imports[alias] = path
            }
        }

        val result = mutableListOf<UseXIconsUsage>()
        val annotationRegex = Regex("""@(?:[A-Za-z_][A-Za-z0-9_]*\.)*UseXIcons\b""")
        var searchFrom = 0
        while (true) {
            val match = annotationRegex.find(code, searchFrom) ?: break
            val annotationStart = match.range.first
            val line = code.take(annotationStart).count { it == '\n' } + 1

            var index = match.range.last + 1
            while (index < code.length && code[index].isWhitespace()) index++
            if (index >= code.length || code[index] != '(') {
                throw GradleException(
                    "@UseXIcons at $file:$line must list icon interfaces, e.g. @UseXIcons(SearchOutlined::class)."
                )
            }
            val bodyStart = index + 1
            var depth = 1
            index++
            while (index < code.length && depth > 0) {
                when (code[index]) {
                    '(' -> depth++
                    ')' -> depth--
                }
                index++
            }
            if (depth != 0) {
                throw GradleException("Unclosed @UseXIcons argument list at $file:$line.")
            }
            val body = code.substring(bodyStart, index - 1)
            val references = Regex(
                """([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)*)[ \t\r\n]*::[ \t\r\n]*class"""
            ).findAll(body).map { it.groupValues[1] }.toList()
            if (references.isEmpty()) {
                throw GradleException(
                    "@UseXIcons at $file:$line lists no class literals such as SearchOutlined::class."
                )
            }

            val declaration = findAnnotatedObject(code, index)
                ?: throw GradleException(
                    "@UseXIcons at $file:$line must annotate a top-level object declaration " +
                        "(for example: @UseXIcons(...) object AppIcons)."
                )
            result += UseXIconsUsage(
                file = file,
                packageName = packageName,
                objectName = declaration.first,
                imports = imports,
                wildcardImports = wildcardImports,
                references = references,
                line = line,
            )
            searchFrom = declaration.second + 1
        }
        return result
    }

    /** Returns the object name and end index, skipping annotations and modifiers. */
    private fun findAnnotatedObject(code: String, from: Int): Pair<String, Int>? {
        var index = from
        val annotationName = Regex("""@[A-Za-z_][A-Za-z0-9_.]*""")
        val modifier = Regex(
            """(?:public|private|internal|protected|open|abstract|final|data|expect|actual|companion|inline|value|sealed|enum)\b"""
        )
        val objectDeclaration = Regex("""object[ \t\r\n]+([A-Za-z_][A-Za-z0-9_]*)""")
        while (true) {
            while (index < code.length && code[index].isWhitespace()) index++
            if (index >= code.length) return null
            if (code[index] == '@') {
                val annotation = annotationName.matchAt(code, index) ?: return null
                index = annotation.range.last + 1
                while (index < code.length && code[index].isWhitespace()) index++
                if (index < code.length && code[index] == '(') {
                    var depth = 1
                    index++
                    while (index < code.length && depth > 0) {
                        when (code[index]) {
                            '(' -> depth++
                            ')' -> depth--
                        }
                        index++
                    }
                }
                continue
            }
            val modifierMatch = modifier.matchAt(code, index)
            if (modifierMatch != null) {
                index = modifierMatch.range.last + 1
                continue
            }
            val objectMatch = objectDeclaration.matchAt(code, index) ?: return null
            return objectMatch.groupValues[1] to objectMatch.range.last
        }
    }

    /**
     * Replaces comments and string/char literals with spaces while preserving
     * newlines. Keeps annotation and declaration structure parseable without
     * matching lookalikes inside comments or strings.
     */
    private fun stripCommentsAndStrings(input: String): String {
        val out = StringBuilder(input.length)
        var i = 0
        var blockDepth = 0
        while (i < input.length) {
            val c = input[i]
            if (blockDepth > 0) {
                if (c == '/' && i + 1 < input.length && input[i + 1] == '*') {
                    blockDepth++
                    out.append("  ")
                    i += 2
                } else if (c == '*' && i + 1 < input.length && input[i + 1] == '/') {
                    blockDepth--
                    out.append("  ")
                    i += 2
                } else {
                    out.append(if (c == '\n') '\n' else ' ')
                    i++
                }
                continue
            }
            if (c == '/' && i + 1 < input.length && input[i + 1] == '/') {
                out.append("  ")
                i += 2
                while (i < input.length && input[i] != '\n') {
                    out.append(' ')
                    i++
                }
                continue
            }
            if (c == '/' && i + 1 < input.length && input[i + 1] == '*') {
                blockDepth = 1
                out.append("  ")
                i += 2
                continue
            }
            if (c == '"') {
                if (i + 2 < input.length && input[i + 1] == '"' && input[i + 2] == '"') {
                    out.append("   ")
                    i += 3
                    while (i < input.length) {
                        if (i + 2 < input.length &&
                            input[i] == '"' && input[i + 1] == '"' && input[i + 2] == '"'
                        ) {
                            out.append("   ")
                            i += 3
                            break
                        }
                        out.append(if (input[i] == '\n') '\n' else ' ')
                        i++
                    }
                } else {
                    out.append(' ')
                    i++
                    while (i < input.length) {
                        val ch = input[i]
                        if (ch == '\\' && i + 1 < input.length) {
                            out.append("  ")
                            i += 2
                        } else if (ch == '"' || ch == '\n') {
                            out.append(if (ch == '\n') '\n' else ' ')
                            i++
                            break
                        } else {
                            out.append(' ')
                            i++
                        }
                    }
                }
                continue
            }
            if (c == '\'') {
                out.append(' ')
                i++
                while (i < input.length) {
                    val ch = input[i]
                    if (ch == '\\' && i + 1 < input.length) {
                        out.append("  ")
                        i += 2
                    } else if (ch == '\'' || ch == '\n') {
                        out.append(if (ch == '\n') '\n' else ' ')
                        i++
                        break
                    } else {
                        out.append(' ')
                        i++
                    }
                }
                continue
            }
            out.append(c)
            i++
        }
        return out.toString()
    }
}
