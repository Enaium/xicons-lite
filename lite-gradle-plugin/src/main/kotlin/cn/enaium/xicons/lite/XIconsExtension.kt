package cn.enaium.xicons.lite

import org.gradle.api.Action
import org.gradle.api.Named
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject

/**
 * Single configuration block for every XIcons Lite generator.
 *
 * Each framework block is optional. A framework is generated only when its
 * block is configured with at least one library.
 */
abstract class XIconsExtension @Inject constructor(objects: ObjectFactory) {

    internal val swingConfig = FrameworkIconsExtension(
        objects, id = "swing", taskPrefix = "Swing", displayName = "Swing",
        defaultPackage = "cn.enaium.xicons.swing.icons",
    )
    internal val jfxConfig = FrameworkIconsExtension(
        objects, id = "jfx", taskPrefix = "Jfx", displayName = "JavaFX",
        defaultPackage = "cn.enaium.xicons.jfx.icons",
    )
    internal val composeConfig = FrameworkIconsExtension(
        objects, id = "compose", taskPrefix = "Compose", displayName = "Compose",
        defaultPackage = "cn.enaium.xicons.compose.icons",
    )
    internal val imguiConfig = FrameworkIconsExtension(
        objects, id = "imgui", taskPrefix = "Imgui", displayName = "ImGui",
        defaultPackage = "cn.enaium.xicons.imgui.icons",
    )
    internal val compencilConfig = FrameworkIconsExtension(
        objects, id = "compencil", taskPrefix = "Compencil", displayName = "Compencil",
        defaultPackage = "cn.enaium.xicons.compencil.icons",
    )

    fun swing(action: Action<FrameworkIconsExtension>) = configure(swingConfig, action)

    fun jfx(action: Action<FrameworkIconsExtension>) = configure(jfxConfig, action)

    fun compose(action: Action<FrameworkIconsExtension>) = configure(composeConfig, action)

    fun imgui(action: Action<FrameworkIconsExtension>) = configure(imguiConfig, action)

    fun compencil(action: Action<FrameworkIconsExtension>) = configure(compencilConfig, action)

    internal val packConfig = PackExtension(objects)

    internal var onPackConfigured: ((PackExtension) -> Unit)? = null

    /** Configures a compile-only icon resource pack. */
    fun pack(action: Action<PackExtension>) {
        if (packConfig.configured) {
            throw org.gradle.api.GradleException("xicons.pack can only be configured once.")
        }
        packConfig.configured = true
        action.execute(packConfig)
        onPackConfigured?.invoke(packConfig)
    }

    internal val useXIconsConfig = UseXIconsExtension()

    internal var onUseXIconsConfigured: ((UseXIconsExtension) -> Unit)? = null

    /** Selects the framework for `@UseXIcons` annotation generation. */
    fun useXIcons(action: Action<UseXIconsExtension>) {
        if (useXIconsConfig.configured) {
            throw org.gradle.api.GradleException("xicons.useXIcons can only be configured once.")
        }
        useXIconsConfig.configured = true
        action.execute(useXIconsConfig)
        onUseXIconsConfigured?.invoke(useXIconsConfig)
    }

    private fun configure(framework: FrameworkIconsExtension, action: Action<FrameworkIconsExtension>) {
        framework.configured = true
        action.execute(framework)
    }
}

/** Configuration of one framework inside the `xicons` block. */
class FrameworkIconsExtension internal constructor(
    objects: ObjectFactory,
    val id: String,
    val taskPrefix: String,
    val displayName: String,
    defaultPackage: String,
) {
    /** Base package of the generated sources for this framework. */
    val packageName: Property<String> = objects.property(String::class.java).convention(defaultPackage)

    /** Icon libraries to generate, keyed by the library (and sub-package) name. */
    val libraries: NamedDomainObjectContainer<IconLibrary> =
        objects.domainObjectContainer(IconLibrary::class.java) { name ->
            objects.newInstance(IconLibrary::class.java, name)
        }

    internal var configured: Boolean = false
}

/**
 * One icon library. The container name is used as the generated sub-package and
 * as the prefix of the Compose collection object.
 */
abstract class IconLibrary @Inject constructor(private val name: String) : Named {

    override fun getName(): String = name

    /** SVG files or directories containing SVG files. */
    abstract val sources: ConfigurableFileCollection

    /**
     * Adds SVG files or directories. A directory is scanned recursively, so
     * sub-directories of an icon pack can be passed directly.
     */
    fun from(vararg paths: Any) {
        sources.from(*paths)
    }

    fun from(paths: Iterable<*>) {
        sources.from(paths)
    }
}
