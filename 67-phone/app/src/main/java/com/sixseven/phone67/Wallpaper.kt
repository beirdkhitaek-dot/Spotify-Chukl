package com.sixseven.phone67

import android.graphics.*
import android.graphics.drawable.Drawable

/** 67 wallpaper. style 0 = giant tilted 67 logo + glow, 1 = glow only, 2 = plain. */
class WallpaperDrawable(private val accent: Int, private val style: Int, private val d: Float, private val photo: Bitmap? = null) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rgb = accent and 0x00FFFFFF

    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat()
        p.shader = null; p.style = Paint.Style.FILL; p.color = 0xFF07050A.toInt()
        c.drawRect(bounds, p)
        if (style == 3 && photo != null) {
            val sc = maxOf(w / photo.width, h / photo.height)
            c.drawBitmap(photo, Matrix().apply { postScale(sc, sc); postTranslate((w - photo.width * sc) / 2, (h - photo.height * sc) / 2) }, p)
            p.color = 0x99000000.toInt(); c.drawRect(bounds, p); return
        }
        if (style == 2) return
        p.shader = RadialGradient(w * .5f, h * .26f, w * 1.15f, rgb or 0x59000000, rgb, Shader.TileMode.CLAMP)
        c.drawRect(bounds, p); p.shader = null
        if (style == 1) return
        p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER; p.textSize = w * 1.05f
        val y = h * .5f + p.textSize * .35f
        c.save(); c.rotate(-10f, w / 2, h / 2)
        p.color = rgb or 0x18000000; c.drawText("67", w / 2, y, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f * d; p.color = rgb or 0x70000000
        c.drawText("67", w / 2, y, p)
        c.restore()
    }
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.OPAQUE
}
