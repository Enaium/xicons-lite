package cn.enaium.xicons.lite.annotation

import cn.enaium.xicons.lite.generator.ParsedIcon

internal data class AnnotatedIcon(
    val propertyName: String,
    val interfaceFqn: String,
    val icon: ParsedIcon,
)

internal data class AnnotatedObject(
    /** Package containing the annotated object (the extension receiver). */
    val packageName: String,
    /** Package receiving the generated extension properties, `<packageName>.<framework>`. */
    val generatedPackageName: String,
    val objectName: String,
    val sourceFile: String,
    val icons: List<AnnotatedIcon>,
)
