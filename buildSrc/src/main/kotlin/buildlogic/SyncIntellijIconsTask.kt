package buildlogic

import com.google.gson.JsonParser
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Downloads every SVG icon listed in the JetBrains icon gallery
 * (https://intellij-icons.jetbrains.design, Apache 2.0).
 *
 * Lite uses one flat `intellij` icon pack instead of the letter-group modules
 * of the original XIcons build, so every downloaded SVG is written directly
 * into `<outputDir>/`. Names are flattened and de-duplicated so light and dark
 * variants and equal icon names from different sets cannot collide.
 */
abstract class SyncIntellijIconsTask : DefaultTask() {

    /** Gallery base URL, e.g. `https://intellij-icons.jetbrains.design`. */
    @get:Input
    abstract val galleryUrl: Property<String>

    /** Receives flat `<icon>.svg` files for the whole IntelliJ gallery. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun sync() {
        val base = galleryUrl.get().trimEnd('/')
        val outputRoot = outputDir.get().asFile
        outputRoot.mkdirs()

        val sets = loadSets(base)
        val jobs = ArrayList<Pair<String, File>>()
        val usedNames = HashMap<String, String>()
        val expectedFiles = HashSet<File>()

        fun uniqueName(candidate: String, source: String, dark: Boolean): String {
            var name = candidate
            var index = 2
            while (true) {
                val outputs = buildList {
                    add(name)
                    if (dark) add("${name}Dark")
                }
                if (outputs.none { it in usedNames }) {
                    outputs.forEach { usedNames[it] = source }
                    return name
                }
                name = candidate + index
                index++
            }
        }

        for (entry in sets) {
            val setName = entry.get("set").asString
            val prefix = if (setName == MAIN_SET) "" else sanitizeSet(setName)
            for (icon in entry.get("icons")?.asJsonArray ?: continue) {
                val iconObject = icon.asJsonObject
                if (iconObject.get("kind")?.asString != "svg") continue
                val section = iconObject.get("section")?.asString.orEmpty()
                val name = iconObject.get("name").asString
                val dark = iconObject.get("dark")?.asBoolean ?: false
                val variants = iconObject.get("variants")?.asInt ?: 1
                val baseName = uniqueName(
                    prefix + flatName(section, name),
                    "$setName/$section/$name",
                    dark,
                )
                if (!dark || variants > 1) {
                    val file = File(outputRoot, "$baseName.svg")
                    expectedFiles.add(file)
                    jobs.add(url(base, setName, section, name, "") to file)
                }
                if (dark) {
                    val file = File(outputRoot, "${baseName}Dark.svg")
                    expectedFiles.add(file)
                    jobs.add(url(base, setName, section, name, "_dark") to file)
                }
            }
        }

        logger.lifecycle("Downloading ${jobs.size} IntelliJ icons into ${outputRoot.path}")
        val pool = Executors.newFixedThreadPool(24)
        val failed = ArrayList<String>()
        try {
            jobs.forEach { (url, file) ->
                pool.submit {
                    if (file.exists()) return@submit
                    try {
                        val bytes = stripDoctype(fetch(url))
                        synchronized(this) {
                            file.parentFile.mkdirs()
                            file.writeBytes(bytes)
                        }
                    } catch (e: HttpStatusException) {
                        // A few data.json entries reference unpublished assets
                        // (dark-only icons); skip those.
                        synchronized(failed) { failed.add("${e.status} $url") }
                    } catch (e: Exception) {
                        synchronized(failed) { failed.add("$url: ${e.message}") }
                    }
                }
            }
        } finally {
            pool.shutdown()
            pool.awaitTermination(30, TimeUnit.MINUTES)
        }

        val unexpected = failed.filterNot { it.startsWith("404") }
        if (unexpected.isNotEmpty()) {
            throw GradleException(
                "Failed to download ${unexpected.size} IntelliJ icons:\n" +
                    unexpected.joinToString("\n")
            )
        }
        outputRoot.listFiles { file ->
            file.isFile && file.extension.equals("svg", ignoreCase = true) && file !in expectedFiles
        }?.forEach { it.delete() }

        val downloaded = outputRoot.listFiles { file -> file.extension.equals("svg", ignoreCase = true) }
            ?.size ?: 0
        logger.lifecycle("IntelliJ icons ready: $downloaded files in ${outputRoot.path}")
        failed.forEach { logger.info("skipped unpublished icon: $it") }
    }

    private fun loadSets(base: String) = withRetry("$base/data.json") {
        JsonParser.parseString(download("$base/data.json").decodeToString()).asJsonArray
            .map { it.asJsonObject }
    }

    /** Removes a legacy `<!DOCTYPE ...>` prolog some gallery SVGs carry. */
    private fun stripDoctype(bytes: ByteArray): ByteArray {
        val text = String(bytes, Charsets.ISO_8859_1)
        val start = text.indexOf("<!DOCTYPE")
        if (start < 0) return bytes
        var inSubset = false
        var end = -1
        for (i in start until text.length) {
            when (text[i]) {
                '[' -> inSubset = true
                ']' -> inSubset = false
                '>' -> if (!inSubset) {
                    end = i
                    break
                }
            }
        }
        if (end < 0) return bytes
        return (text.substring(0, start) + text.substring(end + 1)).toByteArray(Charsets.ISO_8859_1)
    }

    private fun fetch(url: String): ByteArray = withRetry(url) { download(url) }

    private fun download(url: String): ByteArray {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        try {
            val status = conn.responseCode
            if (status !in 200..299) throw HttpStatusException(status)
            val bytes = conn.inputStream.use { it.readBytes() }
            val expected = conn.contentLengthLong
            if (expected >= 0 && bytes.size.toLong() != expected) {
                throw IOException("$url: truncated response, ${bytes.size} of $expected bytes")
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    private fun <T> withRetry(url: String, block: () -> T): T {
        var last: Exception? = null
        for (attempt in 1..ATTEMPTS) {
            try {
                return block()
            } catch (e: HttpStatusException) {
                if (e.status < 500) throw e
                last = e
            } catch (e: Exception) {
                last = e
            }
            if (attempt < ATTEMPTS) {
                logger.lifecycle("Retrying $url (attempt ${attempt + 1}/$ATTEMPTS): ${last?.message}")
                Thread.sleep(RETRY_DELAY_MS * attempt)
            }
        }
        throw IOException("failed to download $url after $ATTEMPTS attempts", last)
    }

    private class HttpStatusException(val status: Int) : IOException("HTTP $status")

    private fun url(base: String, set: String, section: String, name: String, suffix: String): String {
        val sec = if (section.isEmpty()) "" else "/" + section.split("/").joinToString("/") { encode(it) }
        return "$base/icons/${encode(set)}$sec/${encode(name)}$suffix.svg"
    }

    private fun sanitizeSet(set: String): String = set.filter { it.isLetterOrDigit() }

    private fun encode(part: String): String =
        URLEncoder.encode(part, Charsets.UTF_8).replace("+", "%20")

    private fun flatName(section: String, name: String): String {
        val joined = (section.split('/', '_', '-', ' ') + name.split('_', '-', ' '))
            .filter { it.isNotEmpty() }
            .joinToString("") { part -> part.replaceFirstChar { it.uppercaseChar() } }
        return joined.filter { it.isLetterOrDigit() }
    }

    private companion object {
        const val MAIN_SET = "AllIcons"
        const val CONNECT_TIMEOUT_MS = 30_000
        const val READ_TIMEOUT_MS = 60_000
        const val ATTEMPTS = 4
        const val RETRY_DELAY_MS = 1_000L
    }
}
