package com.ipaudiophile.stream

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

/** Procedural grainy-metal texture (sand-blasted / anodised aluminium): fine random grain plus a few bright sparkles,
 *  drawn as translucent white/black so it works on any colour. */
object Metal {
    private val bitmap by lazy {
        val w = 512; val h = 512
        val cell = 2                       // grain size in pixels
        val px = IntArray(w * h)
        val rnd = Random(11)
        for (cy in 0 until h / cell) {
            for (cx in 0 until w / cell) {
                // average of three samples -> soft, bell-shaped grain instead of harsh static
                val v = (rnd.nextFloat() + rnd.nextFloat() + rnd.nextFloat()) / 3f
                var a = (kotlin.math.abs(v - 0.5f) * 2f * 230f).toInt().coerceIn(0, 255)
                var white = v > 0.5f
                if (rnd.nextFloat() < 0.025f) { white = true; a = 170 + rnd.nextInt(80) }   // sparkle
                val argb = if (white) (a shl 24) or 0xFFFFFF else (a shl 24)
                for (dy in 0 until cell) for (dx in 0 until cell) px[(cy * cell + dy) * w + cx * cell + dx] = argb
            }
        }
        Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** Grain layer; apply with draw*(brush, alpha = opacity). */
    fun streaks(): Brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))

    private val bands = listOf(
        Color(0x4DFFFFFF), Color(0x00FFFFFF), Color(0x33000000), Color(0x00000000),
        Color(0x4DFFFFFF), Color(0x00FFFFFF), Color(0x33000000), Color(0x00000000), Color(0x4DFFFFFF),
    )

    /** Anodised-aluminium sheen for round parts (wheel, centre button). */
    fun sweep(center: Offset): Brush = Brush.sweepGradient(bands, center)

    /** Soft diagonal sheen for the flat device body. */
    fun diagonal(w: Float, h: Float): Brush = Brush.linearGradient(
        listOf(Color(0x66FFFFFF), Color(0x00FFFFFF), Color(0x40000000), Color(0x00000000), Color(0x59FFFFFF), Color(0x00FFFFFF), Color(0x40000000)),
        Offset.Zero, Offset(w, h)
    )
}
