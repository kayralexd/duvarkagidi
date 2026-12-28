package com.duvarkagidi.canli.desktop

import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SceneRenderer
import org.jetbrains.skia.Surface

/**
 * Skia Surface + Image tabanlı arka plan katman önbelleği.
 * Işık/hava/boyut değişmediğinde drawBack() yeniden çizilmez; GPU blit ile yansıtılır.
 * Retina'da bulanıklaşmaz: w/h SkikoRenderDelegate'den fiziksel piksel olarak gelir.
 */
class DesktopBackCache : SceneRenderer.BackCache {
    private var surface: Surface? = null
    private var cachedImage: org.jetbrains.skia.Image? = null
    private var cachedKey = ""
    private var cachedW = 0
    private var cachedH = 0

    override fun draw(ctx: SceneContext, w: Int, h: Int, key: String, drawFn: () -> Unit) {
        val realCanvas = ctx.canvas
        if (cachedImage != null && key == cachedKey && w == cachedW && h == cachedH) {
            realCanvas.sk.drawImage(cachedImage!!, 0f, 0f, null)
            return
        }
        // Boyut değiştiyse yeni yüzey oluştur
        if (surface == null || w != cachedW || h != cachedH) {
            surface?.close(); cachedImage?.close(); cachedImage = null
            surface = Surface.makeRasterN32Premul(w, h)
        }
        val surf = surface!!
        surf.canvas.clear(0x00000000)                        // şeffaf
        ctx.canvas = android.graphics.Canvas(surf.canvas)   // yönlendir
        drawFn()
        ctx.canvas = realCanvas                              // geri al
        cachedImage?.close()
        cachedImage = surf.makeImageSnapshot()
        cachedKey = key; cachedW = w; cachedH = h
        realCanvas.sk.drawImage(cachedImage!!, 0f, 0f, null)
    }

    override fun invalidate() {
        cachedImage?.close(); cachedImage = null; cachedKey = ""
    }
}
