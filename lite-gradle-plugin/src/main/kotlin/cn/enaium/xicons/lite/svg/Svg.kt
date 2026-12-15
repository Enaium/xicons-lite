/*
 * Copyright (c) 2025 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.xicons.lite.svg

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.regex.Pattern
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * One drawable unit of an SVG icon: a filled and/or stroked path.
 *
 * Commands are toolkit-neutral method-call strings (`moveTo(1.00, 2.00)`);
 * generators prepend the target object.
 */
internal class SvgShape(
    val commands: List<String>,
    val fill: Boolean,
    val stroke: Boolean,
    val strokeWidth: Double,
    val strokeLineCap: String?,
    val strokeLineJoin: String?,
    val evenOdd: Boolean,
    val fillOpacity: Double = 1.0,
    /** Explicit packed ARGB fill color from the SVG, or null to inherit the caller's color. */
    val fillColor: Int? = null,
    /** Explicit packed ARGB stroke color from the SVG, or null to inherit the caller's color. */
    val strokeColor: Int? = null
)

/**
 * Parses an SVG document into drawable shapes. Geometry stays in the original
 * viewBox coordinate space; scaling is applied by the generators.
 *
 * @param floats format numbers as Kotlin `Float` literals instead of Java `double` literals
 */
internal fun parseSvg(content: String, floats: Boolean = false): List<SvgShape> {
    val document = DocumentBuilderFactory.newInstance().apply {
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }.newDocumentBuilder().parse(ByteArrayInputStream(stripDoctype(content).toByteArray()))

    val shapes = mutableListOf<SvgShapeInternal>()
    val defs = HashMap<String, Element>()
    collectIds(document.documentElement, defs)
    walk(document.documentElement, Style(), shapes, floats, defs)
    return shapes.map { it.asPublic }
}

/**
 * Extract the viewBox of an SVG document, e.g. "0 0 1024 1024".
 */
internal fun extractViewBox(svg: String): String? {
    val matcher = Pattern.compile("<svg[^>]*\\sviewBox=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE).matcher(svg)
    return if (matcher.find()) matcher.group(1) else null
}

/**
 * Parses a `viewBox` value into width and height. Missing values fall back to
 * the 24x24 default the generators assume.
 */
internal fun parseViewBox(viewBox: String?): Pair<Double, Double> {
    val parts = viewBox.orEmpty().trim().split(Regex("[,\\s]+")).filter { it.isNotEmpty() }
    val width = parts.getOrNull(2)?.toDoubleOrNull() ?: 24.0
    val height = parts.getOrNull(3)?.toDoubleOrNull() ?: width
    return width to height
}

/**
 * Removes a legacy `<!DOCTYPE ...>` prolog. Some icon packs ship the SVG 1.1
 * DTD reference, which the hardened XML parser rejects. None of those files use
 * DTD entities, so dropping the declaration keeps them parseable.
 */
private fun stripDoctype(content: String): String {
    val start = content.indexOf("<!DOCTYPE")
    if (start < 0) return content
    var inSubset = false
    var end = -1
    for (i in start until content.length) {
        when (content[i]) {
            '[' -> inSubset = true
            ']' -> inSubset = false
            '>' -> if (!inSubset) {
                end = i
                break
            }
        }
    }
    return if (end < 0) content else content.substring(0, start) + content.substring(end + 1)
}

private data class SvgShapeInternal(
    val commands: List<String>,
    val fill: Boolean,
    val stroke: Boolean,
    val strokeWidth: Double,
    val strokeLineCap: String?,
    val strokeLineJoin: String?,
    val evenOdd: Boolean,
    val opacity: Double,
    val fillColor: Int?,
    val strokeColor: Int?
)

private val SvgShapeInternal.asPublic: SvgShape
    get() = SvgShape(
        commands, fill, stroke, strokeWidth, strokeLineCap, strokeLineJoin, evenOdd, opacity,
        fillColor, strokeColor
    )

private class Style(
    var fill: String? = null,
    var fillRule: String? = null,
    var fillOpacity: Double = 1.0,
    var opacity: Double = 1.0,
    var stroke: String? = null,
    var strokeWidth: Double = 1.0,
    var strokeLineCap: String? = null,
    var strokeLineJoin: String? = null,
    var transform: Matrix = Matrix.IDENTITY
) {
    fun effectiveOpacity(): Double = fillOpacity * opacity

    fun child(): Style = Style(
        fill, fillRule, fillOpacity, opacity, stroke, strokeWidth,
        strokeLineCap, strokeLineJoin, transform
    )
}

/** 2D affine matrix, applied as p' = M * p with row-vector layout. */
private class Matrix(
    val a: Double, val b: Double, val c: Double, val d: Double, val e: Double, val f: Double
) {
    fun transform(x: Double, y: Double): DoubleArray =
        doubleArrayOf(a * x + c * y + e, b * x + d * y + f)

    fun isIdentity(): Boolean = a == 1.0 && b == 0.0 && c == 0.0 && d == 1.0 && e == 0.0 && f == 0.0

    /** this * other (apply other first, then this) */
    fun multiply(other: Matrix): Matrix = Matrix(
        a * other.a + c * other.b,
        b * other.a + d * other.b,
        a * other.c + c * other.d,
        b * other.c + d * other.d,
        a * other.e + c * other.f + e,
        b * other.e + d * other.f + f
    )

    companion object {
        val IDENTITY = Matrix(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
    }
}

private fun parseTransform(value: String?): Matrix {
    if (value.isNullOrBlank()) return Matrix.IDENTITY
    var m = Matrix.IDENTITY
    val matcher = Pattern.compile("(\\w+)\\s*\\(([^)]*)\\)").matcher(value)
    while (matcher.find()) {
        val name = matcher.group(1)
        val args = matcher.group(2).split("[,\\s]+".toRegex()).filter { it.isNotBlank() }.map { it.toDouble() }
        val t = when (name) {
            "translate" -> if (args.size > 1) Matrix(1.0, 0.0, 0.0, 1.0, args[0], args[1])
            else Matrix(1.0, 0.0, 0.0, 1.0, args[0], 0.0)

            "scale" -> if (args.size > 1) Matrix(args[0], 0.0, 0.0, args[1], 0.0, 0.0)
            else Matrix(args[0], 0.0, 0.0, args[0], 0.0, 0.0)

            "rotate" -> {
                val rad = Math.toRadians(args[0])
                val cos = cos(rad)
                val sin = sin(rad)
                val rot = Matrix(cos, sin, -sin, cos, 0.0, 0.0)
                if (args.size > 2) {
                    // translate(cx,cy) * rotate * translate(-cx,-cy)
                    Matrix(1.0, 0.0, 0.0, 1.0, args[1], args[2])
                        .multiply(rot)
                        .multiply(Matrix(1.0, 0.0, 0.0, 1.0, -args[1], -args[2]))
                } else {
                    rot
                }
            }

            "skewX" -> Matrix(1.0, 0.0, tan(Math.toRadians(args[0])), 1.0, 0.0, 0.0)
            "skewY" -> Matrix(1.0, tan(Math.toRadians(args[0])), 0.0, 1.0, 0.0, 0.0)
            "matrix" -> Matrix(args[0], args[1], args[2], args[3], args[4], args[5])
            else -> Matrix.IDENTITY
        }
        // element transform applies inside the inherited (parent) transform
        m = m.multiply(t)
    }
    return m
}

private fun walk(
    node: Node,
    style: Style,
    shapes: MutableList<SvgShapeInternal>,
    floats: Boolean,
    defs: Map<String, Element>
) {
    if (node.nodeType != Node.ELEMENT_NODE) return
    val element = node as Element
    when (element.tagName) {
        "g", "svg" -> {
            val child = style.child()
            inherit(element, child)
            for (i in 0 until element.childNodes.length) {
                walk(element.childNodes.item(i), child, shapes, floats, defs)
            }
        }

        // Reusable content is painted where <use> references it.
        "defs", "symbol" -> return

        "use" -> {
            val child = style.child()
            inherit(element, child)
            val href = attr(element, "href") ?: attr(element, "xlink:href") ?: return
            val target = defs[href.removePrefix("#")] ?: return
            val x = attr(element, "x")?.toDoubleOrNull() ?: 0.0
            val y = attr(element, "y")?.toDoubleOrNull() ?: 0.0
            if (x != 0.0 || y != 0.0) {
                child.transform = child.transform.multiply(Matrix(1.0, 0.0, 0.0, 1.0, x, y))
            }
            walk(target, child, shapes, floats, defs)
        }

        "path", "circle", "ellipse", "rect", "line", "polyline", "polygon" -> {
            val child = style.child()
            inherit(element, child)
            val shape = when (element.tagName) {
                "path" -> shapeFromPath(element, child, floats)
                "circle" -> shapeFromCircle(element, child, floats)
                "ellipse" -> shapeFromEllipse(element, child, floats)
                "rect" -> shapeFromRect(element, child, floats)
                "line" -> shapeFromLine(element, child, floats)
                "polyline" -> shapeFromPoly(element, child, close = false, floats)
                else -> shapeFromPoly(element, child, close = true, floats)
            }
            shape?.let { shapes.add(it) }
        }
    }
}

/** Records every element carrying an `id`, so `<use>` can resolve references. */
private fun collectIds(node: Node, defs: MutableMap<String, Element>) {
    if (node.nodeType != Node.ELEMENT_NODE) return
    val element = node as Element
    val id = element.getAttribute("id")
    if (id.isNotEmpty()) defs[id] = element
    for (i in 0 until element.childNodes.length) {
        collectIds(element.childNodes.item(i), defs)
    }
}

private fun inherit(element: Element, style: Style) {
    style.fill = attr(element, "fill") ?: style.fill
    style.fillRule = attr(element, "fill-rule") ?: style.fillRule
    attr(element, "fill-opacity")?.toDoubleOrNull()?.let { style.fillOpacity = it }
    attr(element, "opacity")?.toDoubleOrNull()?.let { style.opacity = it }
    style.stroke = attr(element, "stroke") ?: style.stroke
    attr(element, "stroke-width")?.toDoubleOrNull()?.let { style.strokeWidth = it }
    style.strokeLineCap = attr(element, "stroke-linecap") ?: style.strokeLineCap
    style.strokeLineJoin = attr(element, "stroke-linejoin") ?: style.strokeLineJoin
    style.transform = style.transform.multiply(parseTransform(attr(element, "transform")))
}

private fun attr(element: Element, name: String): String? {
    val v = element.getAttribute(name)
    return v.ifEmpty { null }
}

private fun shapeFromPath(element: Element, style: Style, floats: Boolean): SvgShapeInternal? {
    val d = attr(element, "d") ?: return null
    if (d.isBlank()) return null
    val commands = convertPathData(d, floats, style.transform)
    return SvgShapeInternal(
        commands,
        fillEnabled(style),
        strokeEnabled(style),
        style.strokeWidth,
        style.strokeLineCap,
        style.strokeLineJoin,
        evenOdd(style),
        style.effectiveOpacity(),
        fillColor(style),
        strokeColor(style)
    )
}

private fun shapeFromCircle(element: Element, style: Style, floats: Boolean): SvgShapeInternal? {
    val cx = attr(element, "cx")?.toDoubleOrNull() ?: 0.0
    val cy = attr(element, "cy")?.toDoubleOrNull() ?: 0.0
    val r = attr(element, "r")?.toDoubleOrNull() ?: return null
    return ellipseCommands(cx, cy, r, r, style, floats)
}

private fun shapeFromEllipse(element: Element, style: Style, floats: Boolean): SvgShapeInternal? {
    val cx = attr(element, "cx")?.toDoubleOrNull() ?: 0.0
    val cy = attr(element, "cy")?.toDoubleOrNull() ?: 0.0
    val rx = attr(element, "rx")?.toDoubleOrNull() ?: 0.0
    val ry = attr(element, "ry")?.toDoubleOrNull() ?: 0.0
    return ellipseCommands(cx, cy, rx, ry, style, floats)
}

private fun ellipseCommands(
    cx: Double, cy: Double, rx: Double, ry: Double, style: Style, floats: Boolean
): SvgShapeInternal? {
    if (rx <= 0 || ry <= 0) return null
    val k = 0.5522847498307936 // 4/3 * tan(pi/8)
    fun p(x: Double, y: Double): DoubleArray = style.transform.transform(x, y)
    val r = p(cx + rx, cy)
    val t = p(cx, cy - ry)
    val l = p(cx - rx, cy)
    val b = p(cx, cy + ry)
    val rt = p(cx + rx, cy - ry * k)
    val tr = p(cx + rx * k, cy - ry)
    val tl = p(cx - rx * k, cy - ry)
    val lt = p(cx - rx, cy - ry * k)
    val lb = p(cx - rx, cy + ry * k)
    val bl = p(cx - rx * k, cy + ry)
    val br = p(cx + rx * k, cy + ry)
    val rb = p(cx + rx, cy + ry * k)
    val commands = mutableListOf<String>()
    commands.add(fmtCmd("moveTo", r, floats))
    commands.add(fmtCmd("curveTo", doubleArrayOf(rt[0], rt[1], tr[0], tr[1], t[0], t[1]), floats))
    commands.add(fmtCmd("curveTo", doubleArrayOf(tl[0], tl[1], lt[0], lt[1], l[0], l[1]), floats))
    commands.add(fmtCmd("curveTo", doubleArrayOf(lb[0], lb[1], bl[0], bl[1], b[0], b[1]), floats))
    commands.add(fmtCmd("curveTo", doubleArrayOf(br[0], br[1], rb[0], rb[1], r[0], r[1]), floats))
    commands.add("close()")
    return SvgShapeInternal(
        commands,
        fillEnabled(style),
        strokeEnabled(style),
        style.strokeWidth,
        style.strokeLineCap,
        style.strokeLineJoin,
        evenOdd(style),
        style.effectiveOpacity(),
        fillColor(style),
        strokeColor(style)
    )
}

private fun shapeFromRect(element: Element, style: Style, floats: Boolean): SvgShapeInternal? {
    val x = attr(element, "x")?.toDoubleOrNull() ?: 0.0
    val y = attr(element, "y")?.toDoubleOrNull() ?: 0.0
    val w = attr(element, "width")?.toDoubleOrNull() ?: return null
    val h = attr(element, "height")?.toDoubleOrNull() ?: return null
    if (w <= 0 || h <= 0) return null
    var rx = attr(element, "rx")?.toDoubleOrNull() ?: 0.0
    var ry = attr(element, "ry")?.toDoubleOrNull() ?: 0.0
    fun p(x: Double, y: Double): DoubleArray = style.transform.transform(x, y)
    val commands = mutableListOf<String>()
    if (rx == 0.0 && ry == 0.0) {
        commands.add(fmtCmd("moveTo", p(x, y), floats))
        commands.add(fmtCmd("lineTo", p(x + w, y), floats))
        commands.add(fmtCmd("lineTo", p(x + w, y + h), floats))
        commands.add(fmtCmd("lineTo", p(x, y + h), floats))
        commands.add("close()")
    } else {
        rx = min(rx, w / 2)
        ry = min(ry, h / 2)
        if (rx == 0.0) rx = ry
        if (ry == 0.0) ry = rx
        commands.add(fmtCmd("moveTo", p(x + rx, y), floats))
        commands.add(fmtCmd("lineTo", p(x + w - rx, y), floats))
        commands.add(fmtArc(p(x + w - rx, y), p(x + w, y + ry), rx, ry, 0.0, 1.0, floats))
        commands.add(fmtCmd("lineTo", p(x + w, y + h - ry), floats))
        commands.add(fmtArc(p(x + w, y + h - ry), p(x + w - rx, y + h), rx, ry, 0.0, 1.0, floats))
        commands.add(fmtCmd("lineTo", p(x + rx, y + h), floats))
        commands.add(fmtArc(p(x + rx, y + h), p(x, y + h - ry), rx, ry, 0.0, 1.0, floats))
        commands.add(fmtCmd("lineTo", p(x, y + ry), floats))
        commands.add(fmtArc(p(x, y + ry), p(x + rx, y), rx, ry, 0.0, 1.0, floats))
        commands.add("close()")
    }
    return SvgShapeInternal(
        commands,
        fillEnabled(style),
        strokeEnabled(style),
        style.strokeWidth,
        style.strokeLineCap,
        style.strokeLineJoin,
        evenOdd(style),
        style.effectiveOpacity(),
        fillColor(style),
        strokeColor(style)
    )
}

private fun shapeFromLine(element: Element, style: Style, floats: Boolean): SvgShapeInternal {
    val x1 = attr(element, "x1")?.toDoubleOrNull() ?: 0.0
    val y1 = attr(element, "y1")?.toDoubleOrNull() ?: 0.0
    val x2 = attr(element, "x2")?.toDoubleOrNull() ?: 0.0
    val y2 = attr(element, "y2")?.toDoubleOrNull() ?: 0.0
    val p1 = style.transform.transform(x1, y1)
    val p2 = style.transform.transform(x2, y2)
    val commands = mutableListOf<String>()
    commands.add(fmtCmd("moveTo", p1, floats))
    commands.add(fmtCmd("lineTo", p2, floats))
    return SvgShapeInternal(
        commands,
        fillEnabled(style),
        strokeEnabled(style),
        style.strokeWidth,
        style.strokeLineCap,
        style.strokeLineJoin,
        evenOdd(style),
        style.effectiveOpacity(),
        fillColor(style),
        strokeColor(style)
    )
}

private fun shapeFromPoly(element: Element, style: Style, close: Boolean, floats: Boolean): SvgShapeInternal? {
    val points = attr(element, "points") ?: return null
    val list = points.split("[,\\s]+".toRegex()).filter { it.isNotBlank() }.map { it.toDouble() }
    if (list.size < 4) return null
    val commands = mutableListOf<String>()
    commands.add(fmtCmd("moveTo", style.transform.transform(list[0], list[1]), floats))
    var i = 2
    while (i + 1 < list.size) {
        commands.add(fmtCmd("lineTo", style.transform.transform(list[i], list[i + 1]), floats))
        i += 2
    }
    if (close) commands.add("close()")
    return SvgShapeInternal(
        commands,
        fillEnabled(style),
        strokeEnabled(style),
        style.strokeWidth,
        style.strokeLineCap,
        style.strokeLineJoin,
        evenOdd(style),
        style.effectiveOpacity(),
        fillColor(style),
        strokeColor(style)
    )
}

private fun fillEnabled(style: Style): Boolean {
    val fill = style.fill ?: return true
    return fill != "none"
}

private fun strokeEnabled(style: Style): Boolean {
    val stroke = style.stroke ?: return false
    return stroke != "none"
}

/** Explicit fill color of a style, or null when it inherits the caller's color. */
private fun fillColor(style: Style): Int? = if (fillEnabled(style)) parseColor(style.fill) else null

/** Explicit stroke color of a style, or null when it inherits the caller's color. */
private fun strokeColor(style: Style): Int? = if (strokeEnabled(style)) parseColor(style.stroke) else null

private val NAMED_COLORS = mapOf(
    "white" to 0xFFFFFFFF.toInt(),
    "black" to 0xFF000000.toInt(),
    "silver" to 0xFFC0C0C0.toInt(),
    "gray" to 0xFF808080.toInt(),
    "grey" to 0xFF808080.toInt(),
    "red" to 0xFFFF0000.toInt(),
    "maroon" to 0xFF800000.toInt(),
    "yellow" to 0xFFFFFF00.toInt(),
    "olive" to 0xFF808000.toInt(),
    "lime" to 0xFF00FF00.toInt(),
    "green" to 0xFF008000.toInt(),
    "aqua" to 0xFF00FFFF.toInt(),
    "teal" to 0xFF008080.toInt(),
    "blue" to 0xFF0000FF.toInt(),
    "navy" to 0xFF000080.toInt(),
    "fuchsia" to 0xFFFF00FF.toInt(),
    "magenta" to 0xFFFF00FF.toInt(),
    "purple" to 0xFF800080.toInt()
)

/**
 * Parses an SVG paint value (`#RGB`, `#RRGGBB`, `#RRGGBBAA` or a CSS named
 * color) into packed ARGB. Returns null for `none`, `currentColor`,
 * `transparent` and anything unrecognized (those inherit the caller color).
 */
internal fun parseColor(paint: String?): Int? {
    val v = paint?.trim() ?: return null
    if (v.isEmpty()) return null
    if (v.equals("none", true) || v.equals("currentColor", true) ||
        v.equals("inherit", true) || v.equals("transparent", true)
    ) {
        return null
    }
    if (v.startsWith("#")) {
        val hex = v.substring(1)
        return when (hex.length) {
            3 -> {
                val r = hex[0].digitToIntOrNull(16) ?: return null
                val g = hex[1].digitToIntOrNull(16) ?: return null
                val b = hex[2].digitToIntOrNull(16) ?: return null
                0xFF shl 24 or ((r * 17) shl 16) or ((g * 17) shl 8) or (b * 17)
            }
            6 -> hex.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() }
            8 -> {
                val rgb = hex.substring(0, 6).toLongOrNull(16) ?: return null
                val a = hex.substring(6, 8).toIntOrNull(16) ?: return null
                ((a.toLong() shl 24) or rgb).toInt()
            }
            else -> null
        }
    }
    return NAMED_COLORS[v.lowercase()]
}

private fun evenOdd(style: Style): Boolean = style.fillRule == "evenodd"

private fun fmt(v: Double, floats: Boolean): String {
    return String.format(Locale.US, "%.2f", v).let {
        if (floats) "${it}f" else it
    }
}

private fun fmtCmd(name: String, nums: DoubleArray, floats: Boolean): String {
    val formatted = nums.joinToString(", ") { fmt(it, floats) }
    return "$name($formatted)"
}

private fun fmtArc(
    from: DoubleArray,
    to: DoubleArray,
    rx: Double,
    ry: Double,
    large: Double,
    sweep: Double,
    floats: Boolean
): String {
    return String.format(
        Locale.US,
        "arcTo(%s, %s, %s, %s, %s, %s, %s)",
        fmt(rx, floats),
        fmt(ry, floats),
        fmt(0.0, floats),
        if (large != 0.0) "true" else "false",
        if (sweep != 0.0) "true" else "false",
        fmt(to[0], floats),
        fmt(to[1], floats)
    )
}

private fun convertPathData(d: String, floats: Boolean = false, transform: Matrix = Matrix.IDENTITY): List<String> {
    val cursor = PathCursor(d)
    val lines = mutableListOf<String>()

    var currentX = 0.0
    var currentY = 0.0
    var subStartX = 0.0
    var subStartY = 0.0
    var lastC2X: Double? = null
    var lastC2Y: Double? = null
    var lastQX: Double? = null
    var lastQY: Double? = null
    var prev: Char? = null

    fun emitLineLike(name: String, x: Double, y: Double) {
        val t = transform.transform(x, y)
        lines.add(fmtCmd(name, t, floats))
    }

    fun emitCurve(x1: Double, y1: Double, x2: Double, y2: Double, x: Double, y: Double) {
        val c1 = transform.transform(x1, y1)
        val c2 = transform.transform(x2, y2)
        val p = transform.transform(x, y)
        lines.add(fmtCmd("curveTo", doubleArrayOf(c1[0], c1[1], c2[0], c2[1], p[0], p[1]), floats))
    }

    fun emitQuad(x1: Double, y1: Double, x: Double, y: Double) {
        val c = transform.transform(x1, y1)
        val p = transform.transform(x, y)
        lines.add(fmtCmd("quadTo", doubleArrayOf(c[0], c[1], p[0], p[1]), floats))
    }

    while (cursor.hasMore()) {
        when (val cmd = cursor.nextCommand(prev)) {
            'M', 'm' -> {
                val rel = cmd == 'm'
                var x = cursor.nextNumber()
                var y = cursor.nextNumber()
                if (rel) {
                    x += currentX
                    y += currentY
                }
                val t = transform.transform(x, y)
                lines.add(fmtCmd("moveTo", t, floats))
                subStartX = x
                currentX = subStartX
                subStartY = y
                currentY = subStartY
                prev = 'M'
                lastQY = null
                lastQX = lastQY
                lastC2Y = lastQX
                lastC2X = lastC2Y
                while (cursor.hasNumberAhead()) {
                    x = cursor.nextNumber()
                    y = cursor.nextNumber()
                    if (rel) {
                        x += currentX
                        y += currentY
                    }
                    emitLineLike("lineTo", x, y)
                    currentX = x
                    currentY = y
                    prev = 'L'
                }
            }

            'L', 'l' -> {
                val rel = cmd == 'l'
                while (cursor.hasNumberAhead()) {
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x += currentX
                        y += currentY
                    }
                    emitLineLike("lineTo", x, y)
                    currentX = x
                    currentY = y
                }
                prev = 'L'
                lastQY = null
                lastQX = lastQY
                lastC2Y = lastQX
                lastC2X = lastC2Y
            }

            'H', 'h' -> {
                val rel = cmd == 'h'
                while (cursor.hasNumberAhead()) {
                    var x = cursor.nextNumber()
                    if (rel) x += currentX
                    if (transform.isIdentity()) {
                        lines.add(String.format(Locale.US, "horizontalLineTo(%s)", fmt(x, floats)))
                    } else {
                        emitLineLike("lineTo", x, currentY)
                    }
                    currentX = x
                }
                prev = 'H'
                lastQY = null
                lastQX = lastQY
                lastC2Y = lastQX
                lastC2X = lastC2Y
            }

            'V', 'v' -> {
                val rel = cmd == 'v'
                while (cursor.hasNumberAhead()) {
                    var y = cursor.nextNumber()
                    if (rel) y += currentY
                    if (transform.isIdentity()) {
                        lines.add(String.format(Locale.US, "verticalLineTo(%s)", fmt(y, floats)))
                    } else {
                        emitLineLike("lineTo", currentX, y)
                    }
                    currentY = y
                }
                prev = 'V'
                lastQY = null
                lastQX = lastQY
                lastC2Y = lastQX
                lastC2X = lastC2Y
            }

            'C', 'c' -> {
                val rel = cmd == 'c'
                while (cursor.hasNumberAhead()) {
                    var x1 = cursor.nextNumber()
                    var y1 = cursor.nextNumber()
                    var x2 = cursor.nextNumber()
                    var y2 = cursor.nextNumber()
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x1 += currentX
                        y1 += currentY
                        x2 += currentX
                        y2 += currentY
                        x += currentX
                        y += currentY
                    }
                    emitCurve(x1, y1, x2, y2, x, y)
                    currentX = x
                    currentY = y
                    lastC2X = x2
                    lastC2Y = y2
                    lastQY = null
                    lastQX = lastQY
                }
                prev = 'C'
            }

            'S', 's' -> {
                val rel = cmd == 's'
                while (cursor.hasNumberAhead()) {
                    val x1 =
                        if (prev != null && (prev == 'C' || prev == 'S') && lastC2X != null) 2 * currentX - lastC2X else currentX
                    val y1 =
                        if (prev != null && (prev == 'C' || prev == 'S') && lastC2Y != null) 2 * currentY - lastC2Y else currentY
                    var x2 = cursor.nextNumber()
                    var y2 = cursor.nextNumber()
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x2 += currentX
                        y2 += currentY
                        x += currentX
                        y += currentY
                    }
                    emitCurve(x1, y1, x2, y2, x, y)
                    currentX = x
                    currentY = y
                    lastC2X = x2
                    lastC2Y = y2
                    lastQY = null
                    lastQX = lastQY
                }
                prev = 'S'
            }

            'Q', 'q' -> {
                val rel = cmd == 'q'
                while (cursor.hasNumberAhead()) {
                    var x1 = cursor.nextNumber()
                    var y1 = cursor.nextNumber()
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x1 += currentX
                        y1 += currentY
                        x += currentX
                        y += currentY
                    }
                    emitQuad(x1, y1, x, y)
                    currentX = x
                    currentY = y
                    lastQX = x1
                    lastQY = y1
                    lastC2Y = null
                    lastC2X = lastC2Y
                }
                prev = 'Q'
            }

            'T', 't' -> {
                val rel = cmd == 't'
                while (cursor.hasNumberAhead()) {
                    val x1 =
                        if (prev != null && (prev == 'Q' || prev == 'T') && lastQX != null) 2 * currentX - lastQX else currentX
                    val y1 =
                        if (prev != null && (prev == 'Q' || prev == 'T') && lastQY != null) 2 * currentY - lastQY else currentY
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x += currentX
                        y += currentY
                    }
                    emitQuad(x1, y1, x, y)
                    currentX = x
                    currentY = y
                    lastQX = x1
                    lastQY = y1
                    lastC2Y = null
                    lastC2X = lastC2Y
                }
                prev = 'T'
            }

            'A', 'a' -> {
                val rel = cmd == 'a'
                while (cursor.hasNumberAhead()) {
                    val rx = cursor.nextNumber()
                    val ry = cursor.nextNumber()
                    val rot = cursor.nextNumber()
                    val large = cursor.nextFlag()
                    val sweep = cursor.nextFlag()
                    var x = cursor.nextNumber()
                    var y = cursor.nextNumber()
                    if (rel) {
                        x += currentX
                        y += currentY
                    }
                    val t = transform.transform(x, y)
                    lines.add(
                        String.format(
                            Locale.US,
                            "arcTo(%s, %s, %s, %s, %s, %s, %s)",
                            fmt(rx, floats),
                            fmt(ry, floats),
                            fmt(rot, floats),
                            large != 0,
                            sweep != 0,
                            fmt(t[0], floats),
                            fmt(t[1], floats)
                        )
                    )
                    currentX = x
                    currentY = y
                    lastQY = null
                    lastQX = lastQY
                    lastC2Y = lastQX
                    lastC2X = lastC2Y
                }
                prev = 'A'
            }

            'Z', 'z' -> {
                lines.add("close()")
                currentX = subStartX
                currentY = subStartY
                lastQY = null
                lastQX = lastQY
                lastC2Y = lastQX
                lastC2X = lastC2Y
                prev = 'Z'
            }

            else -> throw IllegalStateException("Unsupported command: $cmd")
        }
    }
    return lines
}

private class PathCursor(private val s: String) {
    private var i = 0

    fun hasMore(): Boolean {
        skipWs()
        return i < s.length
    }

    fun hasNumberAhead(): Boolean {
        skipWs()
        if (i >= s.length) return false
        val c = s[i]
        return c == '+' || c == '-' || c == '.' || Character.isDigit(c)
    }

    fun nextCommand(prev: Char?): Char {
        skipWs()
        check(i < s.length) { "Unexpected end" }
        val c = s[i]
        if (isCommand(c)) {
            i++
            return c
        }
        if (prev != null) return prev
        throw IllegalStateException("Expected command, got: $c")
    }

    fun nextNumber(): Double {
        skipWs()
        val start = i
        var dot = false
        var exp = false
        if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
        while (i < s.length) {
            val c = s[i]
            if (Character.isDigit(c)) {
                i++
                continue
            }
            if (c == '.' && !dot) {
                dot = true
                i++
                continue
            }
            if ((c == 'e' || c == 'E') && !exp) {
                exp = true
                i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                continue
            }
            break
        }
        check(start != i) { "Number expected at $i" }
        return s.substring(start, i).toDouble()
    }

    /**
     * SVG arc flags are the single characters `0`/`1` and may be written
     * without separators (`a1 1 0 001 1`).
     */
    fun nextFlag(): Int {
        skipWs()
        check(i < s.length) { "Flag expected at $i" }
        val c = s[i]
        check(c == '0' || c == '1') { "Flag expected at $i" }
        i++
        return c - '0'
    }

    fun skipWs() {
        while (i < s.length) {
            val c = s[i]
            if (Character.isWhitespace(c) || c == ',') i++
            else break
        }
    }

    fun isCommand(c: Char): Boolean {
        return when (c) {
            'M', 'm', 'L', 'l', 'H', 'h', 'V', 'v', 'C', 'c', 'S', 's', 'Q', 'q', 'T', 't', 'A', 'a', 'Z', 'z' -> true
            else -> false
        }
    }
}
