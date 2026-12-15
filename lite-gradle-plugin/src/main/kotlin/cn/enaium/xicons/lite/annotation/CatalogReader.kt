package cn.enaium.xicons.lite.annotation

import cn.enaium.xicons.lite.sha256Hex
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.gradle.api.GradleException
import java.io.File
import java.util.zip.ZipFile

internal data class CatalogIcon(
    val interfaceFqn: String,
    val name: String,
    val svgContent: String,
    val catalogId: String,
    val source: String,
)

internal object CatalogReader {

    const val FORMAT = 1

    fun read(files: Collection<File>): Map<String, CatalogIcon> {
        val result = linkedMapOf<String, CatalogIcon>()
        files.sortedBy { it.absolutePath }.forEach { file ->
            if (!file.isFile) {
                throw GradleException("Xicons catalog archive not found: $file")
            }
            readCatalog(file, result)
        }
        return result
    }

    private fun readCatalog(file: File, result: MutableMap<String, CatalogIcon>) {
        ZipFile(file).use { zip ->
            val manifest = zip.getEntry("manifest.json")
                ?: throw GradleException("Xicons catalog '$file' is missing manifest.json.")
            val root = try {
                zip.getInputStream(manifest).bufferedReader(Charsets.UTF_8).use {
                    JsonParser.parseReader(it).asJsonObject
                }
            } catch (e: Exception) {
                throw GradleException("Failed to parse manifest.json in xicons catalog '$file': ${e.message}", e)
            }
            val format = root.get("format")?.takeIf { it.isJsonPrimitive }?.asInt
            if (format != FORMAT) {
                throw GradleException(
                    "Unsupported xicons catalog format '$format' in '$file' (expected $FORMAT)."
                )
            }
            val catalogId = root.requiredString("id", file)
            val icons = root.get("icons")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: throw GradleException("Xicons catalog '$file' manifest has no icons array.")
            icons.forEachIndexed { index, element ->
                if (!element.isJsonObject) {
                    throw GradleException("Xicons catalog '$file' icon #$index is not an object.")
                }
                val icon = element.asJsonObject
                val name = icon.requiredString("name", file)
                val interfaceFqn = icon.requiredString("interface", file)
                val svgPath = icon.requiredString("svg", file)
                val expectedHash = icon.requiredString("sha256", file)
                val existing = result[interfaceFqn]
                if (existing != null) {
                    throw GradleException(
                        "Icon interface '$interfaceFqn' is provided by both " +
                            "'${existing.catalogId}' (${existing.source}) and " +
                            "'$catalogId' (${file.name}!$svgPath)."
                    )
                }
                val svgEntry = zip.getEntry(svgPath)
                    ?: throw GradleException(
                        "Xicons catalog '$file' manifest references missing entry '$svgPath'."
                    )
                val bytes = zip.getInputStream(svgEntry).use { it.readBytes() }
                val actualHash = sha256Hex(bytes)
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    throw GradleException(
                        "SVG '$svgPath' in xicons catalog '$file' failed SHA-256 verification " +
                            "(expected $expectedHash, got $actualHash)."
                    )
                }
                result[interfaceFqn] = CatalogIcon(
                    interfaceFqn = interfaceFqn,
                    name = name,
                    svgContent = String(bytes, Charsets.UTF_8),
                    catalogId = catalogId,
                    source = "${file.name}!$svgPath",
                )
            }
        }
    }

    private fun JsonObject.requiredString(key: String, file: File): String {
        val element = get(key)
        if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
            throw GradleException(
                "Xicons catalog '$file' manifest is missing string property '$key'."
            )
        }
        return element.asString
    }
}
