package cn.enaium.xicons

import kotlin.reflect.KClass

/**
 * Declares the compile-only icon interfaces that should be generated for the
 * annotated object.
 *
 * ```kotlin
 * @UseXIcons(SearchOutlined::class, HomeFilled::class)
 * object AppIcons
 * ```
 *
 * The annotation is source-retained; generated code never references the
 * compile-only interfaces at runtime.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
public annotation class UseXIcons(vararg val icons: KClass<*>)
