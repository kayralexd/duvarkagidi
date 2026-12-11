package com.duvarkagidi.canli.desktop

import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Path
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Shader
import org.jetbrains.skia.Surface
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File

/** Uygulama ikonu: alacakaranlık gökyüzü, güneş, karlı dağ, suda ışık izi (Android ikonuyla aynı). */
object IconArt {
    fun png(size: Int): ByteArray {
        val surface = Surface.makeRasterN32Premul(size, size)
        val c = surface.canvas
        val s = size / 108f
        c.scale(s, s)
        val clip = RRect.makeLTRB(4f, 4f, 104f, 104f, 22f)
        c.clipRRect(clip, org.jetbrains.skia.ClipMode.INTERSECT, true)
        val p = Paint().apply { isAntiAlias = true }
        p.shader = Shader.makeLinearGradient(0f, 0f, 0f, 68f, intArrayOf(0xFF22407A.toInt(), 0xFF7A6FA8.toInt(), 0xFFF4A866.toInt()), floatArrayOf(0f, 0.5f, 1f))
        c.drawRect(Rect.makeLTRB(0f, 0f, 108f, 68f), p)
        p.shader = Shader.makeLinearGradient(0f, 68f, 0f, 108f, intArrayOf(0xFFB9839A.toInt(), 0xFF20406E.toInt()), null)
        c.drawRect(Rect.makeLTRB(0f, 68f, 108f, 108f), p)
        p.shader = null
        p.color = 0x55FFE3A8; c.drawCircle(54f, 56f, 17f, p)
        p.color = 0xFFFFD98A.toInt(); c.drawCircle(54f, 56f, 11f, p)
        p.color = 0xFF3B4A6B.toInt(); c.drawPath(poly(20f, 68f, 38f, 44f, 46f, 53f, 58f, 38f, 76f, 60f, 82f, 54f, 90f, 68f), p)
        p.color = 0xFFEFF3FA.toInt(); c.drawPath(poly(58f, 38f, 52.5f, 45.3f, 56f, 44f, 58f, 46f, 61f, 43.5f, 63.5f, 45.2f), p)
        p.color = 0xFF2A3550.toInt(); c.drawPath(poly(18f, 68f, 30f, 60f, 40f, 64f, 52f, 58f, 66f, 66f, 78f, 62f, 90f, 68f), p)
        p.color = 0xCCFFD98A.toInt()
        c.drawRect(Rect.makeLTRB(46f, 71f, 62f, 73f), p)
        c.drawRect(Rect.makeLTRB(48f, 76f, 60f, 78f), p)
        c.drawRect(Rect.makeLTRB(50f, 81f, 58f, 83f), p)
        val img = surface.makeImageSnapshot()
        val bytes = img.encodeToData(EncodedImageFormat.PNG)!!.bytes
        img.close(); surface.close()
        return bytes
    }

    private fun poly(vararg xy: Float): Path {
        val path = Path()
        path.moveTo(xy[0], xy[1])
        var i = 2
        while (i < xy.size) { path.lineTo(xy[i], xy[i + 1]); i += 2 }
        path.closePath()
        return path
    }

    /** PNG içeren .ico (Windows Vista ve sonrası). */
    fun ico(): ByteArray {
        val png = png(256)
        val out = ByteArrayOutputStream()
        fun le16(v: Int) { out.write(v and 0xFF); out.write((v shr 8) and 0xFF) }
        fun le32(v: Int) { le16(v and 0xFFFF); le16((v shr 16) and 0xFFFF) }
        le16(0); le16(1); le16(1)
        out.write(0); out.write(0); out.write(0); out.write(0)
        le16(1); le16(32); le32(png.size); le32(22)
        out.write(png)
        return out.toByteArray()
    }

    /** macOS .icns (512 ve 1024 piksel PNG). */
    fun icns(): ByteArray {
        val entries = listOf("ic09" to png(512), "ic10" to png(1024))
        val body = ByteArrayOutputStream()
        val d = DataOutputStream(body)
        for ((type, data) in entries) { d.writeBytes(type); d.writeInt(data.size + 8); d.write(data) }
        val out = ByteArrayOutputStream()
        val o = DataOutputStream(out)
        o.writeBytes("icns"); o.writeInt(body.size() + 8); o.write(body.toByteArray())
        return out.toByteArray()
    }
}

/** Paketleme için ikon dosyalarını üretir: IconGenKt <klasör> */
fun main(args: Array<String>) {
    val dir = File(args.firstOrNull() ?: "build/icons")
    dir.mkdirs()
    File(dir, "icon.png").writeBytes(IconArt.png(512))
    File(dir, "icon.ico").writeBytes(IconArt.ico())
    File(dir, "icon.icns").writeBytes(IconArt.icns())
    println("İkonlar yazıldı: ${dir.absolutePath}")
}
