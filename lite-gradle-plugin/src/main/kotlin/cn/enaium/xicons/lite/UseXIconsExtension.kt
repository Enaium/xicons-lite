package cn.enaium.xicons.lite

/**
 * Selects the runtime frameworks used to generate implementations for
 * `@UseXIcons` annotated objects.
 *
 * One or more frameworks may be selected. Generated extension properties live
 * in `<annotated-object-package>.<framework>`, so multiple frameworks can be
 * used in the same project without overloading the same property signature.
 */
class UseXIconsExtension internal constructor() {

    internal val frameworks: MutableSet<String> = linkedSetOf()

    internal var configured: Boolean = false

    fun compose() {
        frameworks += "compose"
    }

    fun compencil() {
        frameworks += "compencil"
    }

    fun imgui() {
        frameworks += "imgui"
    }

    fun swing() {
        frameworks += "swing"
    }

    fun jfx() {
        frameworks += "jfx"
    }
}
