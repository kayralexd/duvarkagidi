// Masaüstü için Android grafik API'sinin Skia (Skiko) üstünde küçük bir karşılığı.
// Ortak sahne kodu (scene/**) yalnızca burada tanımlı üyeleri kullanır.
package android.graphics

import org.jetbrains.skia.ClipMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.GradientStyle
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.PathDirection
import org.jetbrains.skia.PathOp
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect

object Color {
    @JvmStatic fun alpha(c: Int) = c ushr 24
    @JvmStatic fun red(c: Int) = (c shr 16) and 0xFF
    @JvmStatic fun green(c: Int) = (c shr 8) and 0xFF
    @JvmStatic fun blue(c: Int) = c and 0xFF
    @JvmStatic fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
    @JvmStatic fun argb(a: Int, r: Int, g: Int, b: Int) =
        ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
}

class RectF(@JvmField var left: Float = 0f, @JvmField var top: Float = 0f, @JvmField var right: Float = 0f, @JvmField var bottom: Float = 0f) {
    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun centerX() = (left + right) / 2
    fun centerY() = (top + bottom) / 2
    fun width() = right - left
    fun height() = bottom - top
    internal fun sk(): Rect = Rect.makeLTRB(left, top, right, bottom)
}

class Matrix {
    internal var m: Matrix33 = Matrix33.IDENTITY
    fun setScale(sx: Float, sy: Float, px: Float, py: Float) {
        m = Matrix33(sx, 0f, px - sx * px, 0f, sy, py - sy * py, 0f, 0f, 1f)
    }
    fun setScale(sx: Float, sy: Float) { m = Matrix33.makeScale(sx, sy) }
    fun reset() { m = Matrix33.IDENTITY }
}

open class Shader internal constructor(private val factory: (Matrix33?) -> org.jetbrains.skia.Shader) {
    enum class TileMode { CLAMP, REPEAT, MIRROR }

    internal var sk: org.jetbrains.skia.Shader = factory(null)
        private set

    fun setLocalMatrix(matrix: Matrix?) { sk = factory(matrix?.m) }

    internal companion object {
        fun style(t: TileMode, local: Matrix33?) = GradientStyle(
            when (t) { TileMode.CLAMP -> FilterTileMode.CLAMP; TileMode.REPEAT -> FilterTileMode.REPEAT; TileMode.MIRROR -> FilterTileMode.MIRROR },
            false, local
        )
    }
}

class LinearGradient : Shader {
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray, positions: FloatArray?, tile: TileMode) :
        super({ m -> org.jetbrains.skia.Shader.makeLinearGradient(x0, y0, x1, y1, colors.copyOf(), positions?.copyOf(), style(tile, m)) })
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, color0: Int, color1: Int, tile: TileMode) :
        this(x0, y0, x1, y1, intArrayOf(color0, color1), null, tile)
}

class RadialGradient : Shader {
    constructor(cx: Float, cy: Float, r: Float, colors: IntArray, stops: FloatArray?, tile: TileMode) :
        super({ m -> org.jetbrains.skia.Shader.makeRadialGradient(cx, cy, r, colors.copyOf(), stops?.copyOf(), style(tile, m)) })
    constructor(cx: Float, cy: Float, r: Float, center: Int, edge: Int, tile: TileMode) :
        this(cx, cy, r, intArrayOf(center, edge), null, tile)
}

open class Paint(flags: Int = 0) {
    enum class Style { FILL, STROKE, FILL_AND_STROKE }
    enum class Cap { BUTT, ROUND, SQUARE }
    enum class Join { MITER, ROUND, BEVEL }
    enum class Align { LEFT, CENTER, RIGHT }

    internal val sk = org.jetbrains.skia.Paint().apply { isAntiAlias = (flags and ANTI_ALIAS_FLAG) != 0 }

    var style: Style = Style.FILL
        set(v) {
            field = v
            sk.mode = when (v) { Style.FILL -> PaintMode.FILL; Style.STROKE -> PaintMode.STROKE; Style.FILL_AND_STROKE -> PaintMode.STROKE_AND_FILL }
        }
    var color: Int
        get() = sk.color
        set(v) { sk.color = v }
    var alpha: Int
        get() = sk.color ushr 24
        set(v) { sk.color = (sk.color and 0x00FFFFFF) or (v.coerceIn(0, 255) shl 24) }
    var strokeWidth: Float
        get() = sk.strokeWidth
        set(v) { sk.strokeWidth = v }
    var strokeCap: Cap = Cap.BUTT
        set(v) { field = v; sk.strokeCap = when (v) { Cap.BUTT -> PaintStrokeCap.BUTT; Cap.ROUND -> PaintStrokeCap.ROUND; Cap.SQUARE -> PaintStrokeCap.SQUARE } }
    var strokeJoin: Join = Join.MITER
        set(v) { field = v; sk.strokeJoin = when (v) { Join.MITER -> PaintStrokeJoin.MITER; Join.ROUND -> PaintStrokeJoin.ROUND; Join.BEVEL -> PaintStrokeJoin.BEVEL } }
    var shader: Shader? = null
        set(v) { field = v; sk.shader = v?.sk }
    var isAntiAlias: Boolean
        get() = sk.isAntiAlias
        set(v) { sk.isAntiAlias = v }

    // Metin
    var textSize = 12f
    var textAlign = Align.LEFT
    var isFakeBoldText = false

    companion object {
        const val ANTI_ALIAS_FLAG = 1
    }
}

class Path {
    enum class Direction { CW, CCW }
    enum class Op { DIFFERENCE, INTERSECT, UNION, XOR, REVERSE_DIFFERENCE }

    internal var sk = org.jetbrains.skia.Path()
        private set

    private fun d(dir: Direction) = if (dir == Direction.CW) PathDirection.CLOCKWISE else PathDirection.COUNTER_CLOCKWISE

    fun reset() { sk.reset() }
    fun rewind() { sk.rewind() }
    fun isEmpty() = sk.isEmpty
    fun moveTo(x: Float, y: Float) { sk.moveTo(x, y) }
    fun lineTo(x: Float, y: Float) { sk.lineTo(x, y) }
    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) { sk.quadTo(x1, y1, x2, y2) }
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) { sk.cubicTo(x1, y1, x2, y2, x3, y3) }
    fun close() { sk.closePath() }
    fun addRect(l: Float, t: Float, r: Float, b: Float, dir: Direction) { sk.addRect(Rect.makeLTRB(l, t, r, b), d(dir)) }
    fun addRect(rect: RectF, dir: Direction) { sk.addRect(rect.sk(), d(dir)) }
    fun addOval(l: Float, t: Float, r: Float, b: Float, dir: Direction) { sk.addOval(Rect.makeLTRB(l, t, r, b), d(dir)) }
    fun addOval(oval: RectF, dir: Direction) { sk.addOval(oval.sk(), d(dir)) }
    fun addCircle(x: Float, y: Float, r: Float, dir: Direction) { sk.addCircle(x, y, r, d(dir)) }
    fun addRoundRect(l: Float, t: Float, r: Float, b: Float, rx: Float, ry: Float, dir: Direction) {
        sk.addRRect(RRect.makeLTRB(l, t, r, b, rx, ry), d(dir))
    }
    fun arcTo(oval: RectF, startAngle: Float, sweepAngle: Float, forceMoveTo: Boolean) {
        sk.arcTo(oval.sk(), startAngle, sweepAngle, forceMoveTo)
    }
    fun arcTo(oval: RectF, startAngle: Float, sweepAngle: Float) = arcTo(oval, startAngle, sweepAngle, false)
    fun addPath(src: Path) { sk.addPath(src.sk, false) }

    fun op(path1: Path, path2: Path, op: Op): Boolean {
        val o = when (op) {
            Op.DIFFERENCE -> PathOp.DIFFERENCE; Op.INTERSECT -> PathOp.INTERSECT; Op.UNION -> PathOp.UNION
            Op.XOR -> PathOp.XOR; Op.REVERSE_DIFFERENCE -> PathOp.REVERSE_DIFFERENCE
        }
        val r = org.jetbrains.skia.Path.makeCombining(path1.sk, path2.sk, o) ?: return false
        sk = r
        return true
    }
    fun op(path: Path, op: Op) = op(this, path, op)
}

class Canvas(internal val sk: org.jetbrains.skia.Canvas) {
    fun save(): Int = sk.save()
    fun restore() { sk.restore() }
    fun translate(dx: Float, dy: Float) { sk.translate(dx, dy) }
    fun scale(sx: Float, sy: Float) { sk.scale(sx, sy) }
    fun scale(sx: Float, sy: Float, px: Float, py: Float) { sk.translate(px, py); sk.scale(sx, sy); sk.translate(-px, -py) }
    fun rotate(degrees: Float) { sk.rotate(degrees) }
    fun rotate(degrees: Float, px: Float, py: Float) { sk.translate(px, py); sk.rotate(degrees); sk.translate(-px, -py) }
    fun skew(sx: Float, sy: Float) { sk.skew(sx, sy) }
    fun clipRect(l: Float, t: Float, r: Float, b: Float): Boolean {
        sk.clipRect(Rect.makeLTRB(l, t, r, b), ClipMode.INTERSECT, false); return true
    }
    fun drawColor(color: Int) { sk.clear(color) }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, p: Paint) { sk.drawRect(Rect.makeLTRB(l, t, r, b), p.sk) }
    fun drawRect(rect: RectF, p: Paint) { sk.drawRect(rect.sk(), p.sk) }
    fun drawCircle(cx: Float, cy: Float, r: Float, p: Paint) { sk.drawCircle(cx, cy, r, p.sk) }
    fun drawOval(l: Float, t: Float, r: Float, b: Float, p: Paint) { sk.drawOval(Rect.makeLTRB(l, t, r, b), p.sk) }
    fun drawOval(oval: RectF, p: Paint) { sk.drawOval(oval.sk(), p.sk) }
    fun drawPath(path: Path, p: Paint) { sk.drawPath(path.sk, p.sk) }
    fun drawLine(x0: Float, y0: Float, x1: Float, y1: Float, p: Paint) { sk.drawLine(x0, y0, x1, y1, p.sk) }
    fun drawLines(pts: FloatArray, offset: Int, count: Int, p: Paint) {
        var i = offset
        val end = offset + count - 3
        while (i < end) { sk.drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], p.sk); i += 4 }
    }
    fun drawLines(pts: FloatArray, p: Paint) = drawLines(pts, 0, pts.size, p)

    fun drawText(text: String, x: Float, y: Float, p: Paint) {
        val font = fontFor(p.textSize, p.isFakeBoldText)
        val w = font.measureTextWidth(text)
        val dx = when (p.textAlign) { Paint.Align.LEFT -> 0f; Paint.Align.CENTER -> -w / 2; Paint.Align.RIGHT -> -w }
        sk.drawString(text, x + dx, y, font, p.sk)
    }

    private companion object {
        private val typeface by lazy {
            FontMgr.default.matchFamilyStyle("Arial", FontStyle.BOLD)
                ?: FontMgr.default.matchFamilyStyle("DejaVu Sans", FontStyle.BOLD)
                ?: FontMgr.default.matchFamilyStyle(null, FontStyle.BOLD)
        }
        private var lastSize = -1f
        private var lastBold = false
        private var lastFont: Font? = null
        fun fontFor(size: Float, bold: Boolean): Font {
            val f = lastFont
            if (f != null && size == lastSize && bold == lastBold) return f
            val nf = Font(typeface, size).apply { isEmboldened = bold && typeface?.isBold != true }
            lastFont = nf; lastSize = size; lastBold = bold
            return nf
        }
    }
}
