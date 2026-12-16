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
import java.util.Locale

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

    /**
     * Non-`@sicons` packages to install into the separate bun cache. Each key
     * is the target pack directory and each value is the npm package spec.
     */
    @get:Input
    abstract val extraPackages: MapProperty<String, String>

    /** Receives `<pack>/<icon>.svg` for every requested package. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    /** Local bun cache holding `node_modules`. */
    @get:Internal
    abstract val cacheDir: DirectoryProperty

    /** Separate bun cache for [extraPackages]. */
    @get:Internal
    abstract val extraCacheDir: DirectoryProperty

    private data class ExtraPack(val pack: String, val spec: String) {
        val name: String = spec.substringBeforeLast('@').takeIf { it.isNotEmpty() } ?: spec
        val version: String = spec.substringAfterLast('@')
        val dirName: String = name
    }

    @TaskAction
    fun sync() {
        val packs = packages.get()
        val versions = packageVersions.get()
        val remix = remixVersion.orNull
        val extras = extraPackages.get().map { (pack, spec) -> ExtraPack(pack, spec) }
        if (packs.isEmpty() && remix == null && extras.isEmpty()) return
        val missingVersions = packs.filter { versions[it].isNullOrBlank() }
        if (missingVersions.isNotEmpty()) {
            throw GradleException(
                "Missing pinned @sicons versions for: ${missingVersions.joinToString()}."
            )
        }

        val cacheDir = this.cacheDir.get().asFile
        cacheDir.mkdirs()
        val extraCacheDir = this.extraCacheDir.get().asFile
        extraCacheDir.mkdirs()
        val scopeDir = File(cacheDir, "node_modules/@sicons")
        val installed = packs.all { pack ->
            packageVersion(File(scopeDir, "$pack/package.json")) == versions[pack]
        } && (remix == null ||
            packageVersion(File(cacheDir, "node_modules/remixicon/package.json")) == remix)
        if (!installed) {
            installWithBun(cacheDir, packs, versions, remix)
        }

        val extraInstalled = extras.all { extra ->
            packageVersion(File(extraCacheDir, "node_modules/${extra.dirName}/package.json")) == extra.version
        }
        if (!extraInstalled) {
            installSpecsWithBun(extraCacheDir, extras.map { it.spec })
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
                    while (!usedNames.add(name.lowercase(Locale.ROOT))) {
                        name = "${svg.nameWithoutExtension}${suffix++}"
                    }
                    svg.copyTo(File(target, "$name.svg"), overwrite = true)
                }
        }

        if (remix != null) {
            syncRemixIcons(cacheDir, targetRoot)
        }
        extras.forEach { extra ->
            syncExtraIcons(extra, extraCacheDir, targetRoot)
        }
    }

    private fun syncExtraIcons(extra: ExtraPack, cacheDir: File, targetRoot: File) {
        val packageDir = File(cacheDir, "node_modules/${extra.dirName}")
        if (!packageDir.isDirectory) {
            throw GradleException(
                "Icon package '${extra.spec}' was not found in $packageDir after syncing."
            )
        }
        val target = File(targetRoot, extra.pack)
        target.mkdirs()
        val usedNames = HashSet<String>(4096)

        fun copySvg(svg: File, candidate: String) {
            var name = candidate
            if (name.firstOrNull()?.isDigit() == true) name = "Icon$name"
            var unique = name
            var index = 2
            while (!usedNames.add(unique.lowercase(Locale.ROOT))) {
                unique = "$name${index++}"
            }
            svg.copyTo(File(target, "$unique.svg"), overwrite = true)
        }

        when (extra.pack) {
            "phosphor" -> {
                val assets = File(packageDir, "assets")
                if (!assets.isDirectory) {
                    throw GradleException("Phosphor icon assets not found in $assets.")
                }
                PHOSPHOR_STYLES.forEach { style ->
                    val styleDir = File(assets, style)
                    if (!styleDir.isDirectory) {
                        throw GradleException("Phosphor style directory not found: $styleDir.")
                    }
                    styleDir.listFiles { f -> f.isFile && f.extension.equals("svg", true) }
                        ?.sortedBy { it.name }
                        ?.forEach { svg ->
                            val base = pascal(svg.nameWithoutExtension.removeSuffix("-${style}"))
                            copySvg(svg, base + style.replaceFirstChar { it.uppercaseChar() })
                        }
                }
            }
            "hugeicons" -> {
                val icons = File(packageDir, "icons")
                if (!icons.isDirectory) {
                    throw GradleException("Hugeicons icon directory not found: $icons.")
                }
                icons.listFiles { f -> f.isFile && f.extension.equals("svg", true) }
                    ?.sortedBy { it.name }
                    ?.forEach { svg -> copySvg(svg, pascal(svg.nameWithoutExtension)) }
            }
            "lucide" -> {
                val icons = File(packageDir, "icons")
                if (!icons.isDirectory) {
                    throw GradleException("Lucide icon directory not found: $icons.")
                }
                icons.listFiles { f -> f.isFile && f.extension.equals("svg", true) }
                    ?.sortedBy { it.name }
                    ?.forEach { svg -> copySvg(svg, pascal(svg.nameWithoutExtension)) }
            }
            "heroicons" -> {
                HEROICON_SOURCES.forEach { (path, suffix) ->
                    val dir = File(packageDir, path)
                    if (!dir.isDirectory) {
                        throw GradleException("Heroicons directory not found: $dir.")
                    }
                    dir.listFiles { f -> f.isFile && f.extension.equals("svg", true) }
                        ?.sortedBy { it.name }
                        ?.forEach { svg -> copySvg(svg, pascal(svg.nameWithoutExtension) + suffix) }
                }
            }
            else -> throw GradleException("Unknown extra icon pack '${extra.pack}'.")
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
                while (!usedNames.add(unique.lowercase(Locale.ROOT))) {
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
        val specs = packs.map { "@sicons/$it@${versions.getValue(it)}" } +
            listOfNotNull(remix?.let { "remixicon@$it" })
        installSpecsWithBun(cacheDir, specs)
    }

    private fun installSpecsWithBun(cacheDir: File, specs: List<String>) {
        if (specs.isEmpty()) return
        val bun = findBun() ?: throw GradleException(
            "'bun' is required to download the icon packages, but it was not found " +
                "on PATH or in the usual install locations. Install bun (https://bun.sh), " +
                "or populate ${File(cacheDir, "node_modules")} manually."
        )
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
    private companion object {
        val PHOSPHOR_STYLES = listOf("regular", "fill", "duotone", "thin", "bold", "light")
        val HEROICON_SOURCES = listOf(
            "24/outline" to "Outline",
            "24/solid" to "Solid",
            "20/solid" to "20Solid",
            "16/solid" to "16Solid",
        )
    }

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
