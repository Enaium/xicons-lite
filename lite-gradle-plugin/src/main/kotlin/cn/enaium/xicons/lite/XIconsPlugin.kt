package cn.enaium.xicons.lite

import cn.enaium.xicons.lite.task.GenerateAnnotatedIconsTask
import cn.enaium.xicons.lite.task.GenerateCompencilIconsTask
import cn.enaium.xicons.lite.task.GenerateComposeIconsTask
import cn.enaium.xicons.lite.task.GenerateImguiIconsTask
import cn.enaium.xicons.lite.task.GenerateJavaIconsTask
import cn.enaium.xicons.lite.task.GenerateJfxIconsTask
import cn.enaium.xicons.lite.task.GenerateKotlinIconsTask
import cn.enaium.xicons.lite.task.GeneratePackTask
import cn.enaium.xicons.lite.task.GenerateSwingIconsTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.TaskProvider

/**
 * The single XIcons Lite Gradle plugin. The `xicons` block selects one or
 * more frameworks (`swing`, `jfx`, `compose`, `imgui`) and the libraries to
 * generate for each of them.
 */
class XIconsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.createXIconsExtension()
        val kotlinTarget = KotlinSourceTarget(project)

        extension.onPackConfigured = { pack -> project.registerPack(pack, kotlinTarget) }
        extension.onUseXIconsConfigured = { config ->
            project.registerAnnotatedIcons(config, kotlinTarget)
        }

        project.configureJavaFramework(
            extension.swingConfig, GenerateSwingIconsTask::class.java, jfx = false, outputDirectory = "swing",
            kotlinTarget,
        )
        project.configureJavaFramework(
            extension.jfxConfig, GenerateJfxIconsTask::class.java, jfx = true, outputDirectory = "jfx",
            kotlinTarget,
        )
        project.configureKotlinFramework(
            extension.composeConfig, GenerateComposeIconsTask::class.java, "compose", kotlinTarget
        )
        project.configureKotlinFramework(
            extension.imguiConfig, GenerateImguiIconsTask::class.java, "imgui", kotlinTarget
        )
        project.configureKotlinFramework(
            extension.compencilConfig, GenerateCompencilIconsTask::class.java, "compencil", kotlinTarget
        )

        project.registerAggregateTask(
            "generateXiconsSwing", GenerateSwingIconsTask::class.java,
            "Generates all configured Swing icon libraries."
        )
        project.registerAggregateTask(
            "generateXiconsJfx", GenerateJfxIconsTask::class.java,
            "Generates all configured JavaFX icon libraries."
        )
        project.registerAggregateTask(
            "generateXiconsCompose", GenerateComposeIconsTask::class.java,
            "Generates all configured Compose icon libraries."
        )
        project.registerAggregateTask(
            "generateXiconsImgui", GenerateImguiIconsTask::class.java,
            "Generates all configured ImGui icon libraries."
        )
        project.registerAggregateTask(
            "generateXiconsCompencil", GenerateCompencilIconsTask::class.java,
            "Generates all configured Compencil icon libraries."
        )
        val taskContainer = project.tasks
        taskContainer.register("generateXicons") {
            group = "xicons"
            description = "Generates all configured icon libraries."
            dependsOn(
                taskContainer.withType(GenerateSwingIconsTask::class.java),
                taskContainer.withType(GenerateJfxIconsTask::class.java),
                taskContainer.withType(GenerateComposeIconsTask::class.java),
                taskContainer.withType(GenerateImguiIconsTask::class.java),
                taskContainer.withType(GenerateCompencilIconsTask::class.java),
                taskContainer.withType(GeneratePackTask::class.java),
                taskContainer.withType(GenerateAnnotatedIconsTask::class.java),
            )
        }

        project.validateXIconsExtension(extension, kotlinTarget)
    }

    private fun <T : GenerateJavaIconsTask> Project.configureJavaFramework(
        framework: FrameworkIconsExtension,
        taskType: Class<T>,
        jfx: Boolean,
        outputDirectory: String,
        kotlinTarget: KotlinSourceTarget,
    ) {
        framework.libraries.configureEach {
            val libraryName = name
            val librarySources = sources
            val task = tasks.register(generateTaskName(framework, libraryName), taskType) {
                group = "xicons"
                description = "Generates ${framework.displayName} icons for the '$libraryName' library."
                packageName.set(framework.packageName)
                this.libraryName.set(libraryName)
                this.jfx.set(jfx)
                scaleStrokeWidth.set(!jfx)
                sources.from(librarySources)
                outputDir.set(layout.buildDirectory.dir("generated/xicons/$outputDirectory/$libraryName"))
            }

            kotlinTarget.attachJava(task.flatMap { it.outputDir })

            tasks.configureEach {
                if (name.startsWith("compile")) {
                    dependsOn(task)
                }
            }
        }
    }

    private fun Project.registerAnnotatedIcons(
        config: UseXIconsExtension,
        kotlinTarget: KotlinSourceTarget,
    ) {
        val selected = config.frameworks
        if (selected.isEmpty()) {
            throw GradleException(
                "xicons.useXIcons requires at least one framework (compose, compencil, imgui, swing or jfx)."
            )
        }
        val annotatedTasks = selected.map { frameworkName ->
            val prefix = when (frameworkName) {
                "compose" -> "Compose"
                "compencil" -> "Compencil"
                "imgui" -> "Imgui"
                "swing" -> "Swing"
                "jfx" -> "Jfx"
                else -> frameworkName.replaceFirstChar { it.uppercaseChar() }
            }
            val task = tasks.register("generateXiconsAnnotated$prefix", GenerateAnnotatedIconsTask::class.java) {
                group = "xicons"
                description = "Generates $frameworkName implementations for @UseXIcons annotated objects."
                framework.set(frameworkName)
                outputDir.set(layout.buildDirectory.dir("generated/xicons/annotated/$frameworkName"))
            }
            val generatedSources = task.flatMap { it.outputDir.dir("kotlin") }
            val jvmOnly = frameworkName == "swing" || frameworkName == "jfx"
            if (jvmOnly) {
                kotlinTarget.attachJvm(generatedSources)
            } else {
                kotlinTarget.attach(generatedSources)
            }
            tasks.configureEach {
                if (name.startsWith("compile") || name.contains("SourcesJar", ignoreCase = true)) {
                    dependsOn(task)
                }
            }
            task
        }
        tasks.register("generateXiconsAnnotated") {
            group = "xicons"
            description = "Generates all configured @UseXIcons framework implementations."
            dependsOn(annotatedTasks)
        }
        afterEvaluate {
            val buildDir = layout.buildDirectory.get().asFile.canonicalFile
            val dirs = kotlinTarget.sourceSetSourceDirs().filter { dir ->
                !dir.canonicalFile.startsWith(buildDir)
            }
            annotatedTasks.forEach { task -> task.configure { kotlinSources.from(dirs) } }
        }
        gradle.projectsEvaluated {
            wireCatalogInputs(annotatedTasks)
        }
    }

    /**
     * Connects compile-only pack dependencies to every annotated icon task:
     * project dependencies contribute their pack task/catalog directly, and
     * published `cn.enaium.xicons:lite-icons-*` dependencies resolve their
     * `catalog` zip classifier.
     */
    private fun Project.wireCatalogInputs(tasks: List<TaskProvider<GenerateAnnotatedIconsTask>>) {
        val compileOnlyConfigurations = configurations.filter {
            it.name == "compileOnly" || it.name.endsWith("CompileOnly")
        }
        val seenProjectTargets = mutableSetOf<String>()
        val seenExternal = mutableSetOf<String>()
        for (configuration in compileOnlyConfigurations) {
            for (dependency in configuration.dependencies) {
                when (dependency) {
                    is ProjectDependency -> {
                        val target = rootProject.findProject(dependency.path) ?: continue
                        // Avoid cross-project extension type checks: plugin classes can
                        // be loaded in separate classloaders in composite builds. The
                        // pack task name and its catalog output are the stable contract.
                        val packTask = target.tasks.findByName("generateXiconsPack") ?: continue
                        val catalog = packTask.outputs.files.files.firstOrNull {
                            it.isFile || it.extension.equals("zip", ignoreCase = true)
                        } ?: continue
                        if (!seenProjectTargets.add(target.path)) continue
                        tasks.forEach { task ->
                            task.configure {
                                catalogZips.from(catalog)
                                dependsOn(packTask)
                            }
                        }
                    }
                    is ExternalModuleDependency -> {
                        if (dependency.group != "cn.enaium.xicons" ||
                            !dependency.name.startsWith("lite-icons")
                        ) {
                            continue
                        }
                        val version = dependency.version
                        if (version.isNullOrBlank()) {
                            throw GradleException(
                                "xicons compileOnly icon pack '${dependency.name}' has no version; " +
                                    "the catalog classifier cannot be resolved without one."
                            )
                        }
                        val key = "${dependency.group}:${dependency.name}:$version"
                        if (!seenExternal.add(key)) continue
                        val notation = "$key:catalog@zip"
                        val detached = configurations.detachedConfiguration(
                            dependencies.create(notation)
                        ).apply {
                            isTransitive = false
                        }
                        // Do not resolve during configuration: Gradle 9 forbids
                        // configuration resolution outside a locked context.
                        // Adding the configuration as a task input resolves it
                        // lazily when the task inputs are snapshotted.
                        tasks.forEach { task ->
                            task.configure { catalogZips.from(detached) }
                        }
                    }
                }
            }
        }
    }

    private fun Project.registerPack(pack: PackExtension, kotlinTarget: KotlinSourceTarget) {
        val task = tasks.register("generateXiconsPack", GeneratePackTask::class.java) {
            group = "xicons"
            description = "Generates the XIcons pack interfaces and catalog."
            sources.from(pack.sources)
            packageName.set(pack.packageName)
            catalogId.set(project.name)
            version.set(project.version.toString())
            interfaceDir.set(layout.buildDirectory.dir("generated/xicons/pack/kotlin"))
            catalogZip.set(
                layout.buildDirectory.file("xicons/${project.name}-${project.version}-catalog.zip")
            )
        }
        pack.task = task
        pack.catalogFile = task.flatMap { it.catalogZip }
        kotlinTarget.attach(task.flatMap { it.interfaceDir })
        tasks.configureEach {
            if (name.startsWith("compile") || name.contains("SourcesJar", ignoreCase = true)) {
                dependsOn(task)
            }
        }
        pluginManager.withPlugin("maven-publish") {
            extensions.getByType(PublishingExtension::class.java).publications
                .withType(MavenPublication::class.java).configureEach {
                    if (name == "kotlinMultiplatform" || name == "maven") {
                        artifact(task.flatMap { it.catalogZip }) {
                            classifier = "catalog"
                            builtBy(task)
                        }
                    }
                }
        }
    }

    private fun <T : GenerateKotlinIconsTask> Project.configureKotlinFramework(
        framework: FrameworkIconsExtension,
        taskType: Class<T>,
        outputDirectory: String,
        kotlinTarget: KotlinSourceTarget,
    ) {
        framework.libraries.configureEach {
            val libraryName = name
            val librarySources = sources
            val task = tasks.register(generateTaskName(framework, libraryName), taskType) {
                group = "xicons"
                description = "Generates ${framework.displayName} icons for the '$libraryName' library."
                packageName.set(framework.packageName)
                this.libraryName.set(libraryName)
                sources.from(librarySources)
                outputDir.set(layout.buildDirectory.dir("generated/xicons/$outputDirectory/$libraryName"))
            }

            kotlinTarget.attach(task.flatMap { it.outputDir })

            tasks.configureEach {
                if (name.startsWith("compile")) {
                    dependsOn(task)
                }
            }
        }
    }
}
