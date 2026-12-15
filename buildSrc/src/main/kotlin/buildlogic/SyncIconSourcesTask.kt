package buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Downloads the full `@sicons` SVG packages with bun and copies their SVG files
 * into `<outputDir>/<pack>/`.
 *
 * When [remixVersion] is set, `remixicon` is also installed and its SVGs are
 * flattened into `<outputDir>/remix` using PascalCase names, matching the
 * original XIcons layout.
 *
 * The generated SVG sources live under the root project's build directory and
 * are never tracked by git. The output directory is a task output, so normal
 * builds reuse the downloaded files without invoking bun again.
 */
abstract class SyncIconSourcesTask : DefaultTask() {

    /** `@sicons` package names to install, e.g. `fluent`, `tabler`, `antd`. */
    @get:Input
    abstract val packages: ListProperty<String>

    /** Pinned `@sicons` package versions keyed by package name. */
    @get:Input
    abstract val packageVersions: MapProperty<String, String>

    /** Pinned `remixicon` version; when present, generates `<outputDir>/remix`. */
    @get:Optional
    @get:Input
    abstract val remixVersion: Property<String>

    /** Receives `<pack>/<icon>.svg` for every requested package. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    /** Local bun cache holding `node_modules`. */
    @get:Internal
    abstract val cacheDir: DirectoryProperty

    @TaskAction
    fun sync() {
        val packs = packages.get()
        val versions = packageVersions.get()
        val remix = remixVersion.orNull
        if (packs.isEmpty() && remix == null) return
        val missingVersions = packs.filter { versions[it].isNullOrBlank() }
        if (missingVersions.isNotEmpty()) {
            throw GradleException(
                "Missing pinned @sicons versions for: ${missingVersions.joinToString()}."
            )
        }

        val cacheDir = this.cacheDir.get().asFile
        cacheDir.mkdirs()
        val scopeDir = File(cacheDir, "node_modules/@sicons")
        val installed = packs.all { pack ->
            packageVersion(File(scopeDir, "$pack/package.json")) == versions[pack]
        } && (remix == null ||
            packageVersion(File(cacheDir, "node_modules/remixicon/package.json")) == remix)
        if (!installed) {
            installWithBun(cacheDir, packs, versions, remix)
        }

        val targetRoot = outputDir.get().asFile
        targetRoot.deleteRecursively()
        targetRoot.mkdirs()

        packs.forEach { pack ->
            val source = File(scopeDir, pack)
            if (!source.isDirectory) {
                throw GradleException(
                    "Icon package '@sicons/$pack' was not found in $scopeDir after syncing."
                )
            }
            val target = File(targetRoot, pack)
            target.mkdirs()
            val usedNames = mutableSetOf<String>()
            source.walkTopDown()
                .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
                .sortedBy { it.relativeTo(source).invariantSeparatorsPath }
                .forEach { svg ->
                    var name = svg.nameWithoutExtension
                    var suffix = 2
                    while (!usedNames.add(name)) {
                        name = "${svg.nameWithoutExtension}${suffix++}"
                    }
                    svg.copyTo(File(target, "$name.svg"), overwrite = true)
                }
        }

        if (remix != null) {
            syncRemixIcons(cacheDir, targetRoot)
        }
    }

    private fun syncRemixIcons(cacheDir: File, targetRoot: File) {
        val source = File(cacheDir, "node_modules/remixicon/icons")
        if (!source.isDirectory) {
            throw GradleException(
                "Icon package 'remixicon' was not found in ${File(cacheDir, "node_modules/remixicon")} after syncing."
            )
        }
        val target = File(targetRoot, "remix")
        target.mkdirs()
        val usedNames = HashSet<String>(4096)
        source.walkTopDown()
            .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
            .sortedBy { it.relativeTo(source).invariantSeparatorsPath }
            .forEach { svg ->
                var name = pascal(svg.nameWithoutExtension)
                if (name.firstOrNull()?.isDigit() == true) name = "Remix$name"
                var unique = name
                var index = 2
                while (!usedNames.add(unique)) {
                    unique = "$name${index++}"
                }
                svg.copyTo(File(target, "$unique.svg"), overwrite = true)
            }
    }

    /** `arrow-left-up-line` -> `ArrowLeftUpLine`. */
    private fun pascal(value: String): String =
        value.split('-', '_', ' ')
            .filter { it.isNotEmpty() }
            .joinToString("") { part -> part.replaceFirstChar { it.uppercaseChar() } }

    private fun packageVersion(file: File): String? =
        Regex("\"version\"\\s*:\\s*\"([^\"]+)\"")
            .find(file.takeIf { it.isFile }?.readText().orEmpty())
            ?.groupValues
            ?.get(1)

    private fun installWithBun(
        cacheDir: File,
        packs: List<String>,
        versions: Map<String, String>,
        remix: String?,
    ) {
        val bun = findBun() ?: throw GradleException(
            "'bun' is required to download the icon packages, but it was not found " +
                "on PATH or in the usual install locations. Install bun (https://bun.sh), " +
                "or populate ${File(cacheDir, "node_modules")} manually."
        )
        val specs = packs.map { "@sicons/$it@${versions.getValue(it)}" } +
            listOfNotNull(remix?.let { "remixicon@$it" })
        val command = listOf(bun, "add") + specs
        logger.lifecycle("Downloading icon packages with bun: ${specs.joinToString()}")
        val process = ProcessBuilder(command)
            .directory(cacheDir)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw GradleException(
                "Failed to download icon packages with bun (exit code $exitCode):\n$output"
            )
        }
    }

    /**
     * Resolves bun from PATH and common install locations. Gradle daemons keep
     * the environment of the client that started them, which may lack a user
     * shell PATH.
     */
    private fun findBun(): String? {
        val pathLookup = System.getenv("PATH").orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotEmpty() }
            .map { File(it, "bun") }
            .firstOrNull { it.canExecute() }
        if (pathLookup != null) return pathLookup.absolutePath

        val home = System.getProperty("user.home").orEmpty()
        return listOf(
            "/opt/homebrew/bin/bun",
            "/usr/local/bin/bun",
            "$home/.bun/bin/bun",
            "/usr/bin/bun",
        ).firstOrNull { File(it).canExecute() }
    }
}
