package com.ipaudiophile.stream

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Surface textures for the device, the wheel and the centre button. Every one is drawn by the app as translucent white and
 * black pixels in a small repeating tile, so it works on any colour and the opacity sliders still control how strong it is.
 * Style 0 is the original grainy metal (see [Metal]); the rest are below.
 */
object Textures {
    val NAMES = listOf("Metallic", "Brushed", "Carbon fiber", "Leather", "Wood grain", "Perforated", "Stripes", "Weave", "Glitter")

    private fun argb(a: Int, white: Boolean) = (a.coerceIn(0, 255) shl 24) or (if (white) 0xFFFFFF else 0x000000)

    private fun tile(w: Int, h: Int, f: (x: Int, y: Int) -> Int): Bitmap {
        val px = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) px[y * w + x] = f(x, y)
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private val cache = HashMap<Int, Brush>()

    /** The repeating-tile brush for a style; paint it with an alpha to set the strength. */
    fun brush(style: Int): Brush = synchronized(cache) {
        cache.getOrPut(style) {
            if (style == 0) Metal.streaks()
            else ShaderBrush(ImageShader(make(style).asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
        }
    }

    private fun make(style: Int): Bitmap = when (style) {
        1 -> brushed()
        2 -> carbon()
        3 -> leather()
        4 -> wood()
        5 -> perforated()
        6 -> stripes()
        7 -> weave()
        else -> glitter()
    }

    /** Fine horizontal brushed-steel lines. */
    private fun brushed(): Bitmap {
        val rnd = Random(3)
        val rows = IntArray(256) { (rnd.nextFloat() * 90).toInt() }
        val white = BooleanArray(256) { rnd.nextBoolean() }
        return tile(256, 256) { x, y ->
            val n = 0.55f + 0.45f * ((x * 7 + y * 13) % 17) / 16f
            argb((rows[y] * n).toInt(), white[y])
        }
    }

    /** Twill carbon-fiber weave: 8 px blocks alternating light and dark, with a diagonal highlight. */
    private fun carbon(): Bitmap = tile(64, 64) { x, y ->
        val bx = x / 8; val by = y / 8
        val lx = x % 8; val ly = y % 8
        val light = (bx + by) % 2 == 0
        val diag = if (light) lx + ly else (7 - lx) + ly    // thread direction differs between blocks
        if (light) argb(30 + diag * 7, true) else argb(70 + diag * 5, false)
    }

    /** Pebbled leather: jittered pebbles, lit from the top left, dark seams between them. */
    private fun leather(): Bitmap {
        val n = 256; val cell = 16
        val rnd = Random(5)
        val cx = FloatArray(16 * 16); val cy = FloatArray(16 * 16)
        for (j in 0 until 16) for (i in 0 until 16) {
            cx[j * 16 + i] = i * cell + cell / 2f + (rnd.nextFloat() - 0.5f) * 6f
            cy[j * 16 + i] = j * cell + cell / 2f + (rnd.nextFloat() - 0.5f) * 6f
        }
        return tile(n, n) { x, y ->
            var best = 1e9f; var second = 1e9f; var bi = 0; var bj = 0
            val gi = x / cell; val gj = y / cell
            for (dj in -1..1) for (di in -1..1) {
                val i = (gi + di + 16) % 16; val j = (gj + dj + 16) % 16
                var px = cx[j * 16 + i]; var py = cy[j * 16 + i]
                if (gi + di < 0) px -= n else if (gi + di >= 16) px += n
                if (gj + dj < 0) py -= n else if (gj + dj >= 16) py += n
                val d = (x - px) * (x - px) + (y - py) * (y - py)
                if (d < best) { second = best; best = d; bi = i; bj = j } else if (d < second) second = d
            }
            val edge = kotlin.math.sqrt(second) - kotlin.math.sqrt(best)       // small near the seam between two pebbles
            if (edge < 2.2f) argb(130, false)
            else {
                val dx = x - cx[bj * 16 + bi]; val dy = y - cy[bj * 16 + bi]
                val lit = (-dx - dy) / 14f                                      // top-left is brighter
                if (lit > 0) argb((lit * 70).toInt(), true) else argb((-lit * 45).toInt(), false)
            }
        }
    }

    /** Wood grain: long wavy vertical lines, tile repeats seamlessly. */
    private fun wood(): Bitmap {
        val n = 256
        val rnd = Random(9)
        val jitter = FloatArray(n) { rnd.nextFloat() }
        return tile(n, n) { x, y ->
            val wob = sin(2 * PI * 2 * y / n).toFloat() * 5f + sin(2 * PI * 5 * y / n).toFloat() * 1.2f
            val v = (sin(2 * PI * 22 * x / n + wob) + 0.6 * sin(2 * PI * 7 * x / n + wob * 0.6)).toFloat() / 1.6f
            val grit = jitter[(x * 31 + y * 17) % n] * 0.25f
            when {
                v > 0.55f -> argb(((v - 0.55f) / 0.45f * 95 + grit * 60).toInt(), false)
                v < -0.6f -> argb(((-v - 0.6f) / 0.4f * 55).toInt(), true)
                else -> argb((grit * 30).toInt(), grit > 0.12f)
            }
        }
    }

    /** Speaker-grille perforation: a grid of small round holes with a light lower rim. */
    private fun perforated(): Bitmap = tile(28, 28) { x, y ->
        val dx = x - 13.5f; val dy = y - 13.5f
        val d = kotlin.math.sqrt(dx * dx + dy * dy)
        when {
            d < 5.2f -> argb(150, false)
            d < 6.6f && dx + dy > 0 -> argb(110, true)       // lit rim, lower right
            d < 6.6f -> argb(70, false)
            else -> 0
        }
    }

    /** Diagonal pinstripes. */
    private fun stripes(): Bitmap = tile(36, 36) { x, y ->
        when ((x + y) % 18) { in 0..3 -> argb(70, true); in 9..12 -> argb(55, false); else -> 0 }
    }

    /** Woven fabric: horizontal and vertical threads passing over and under each other. */
    private fun weave(): Bitmap = tile(24, 24) { x, y ->
        val bx = x / 6; val by = y / 6
        val lx = x % 6; val ly = y % 6
        val horizontalOnTop = (bx + by) % 2 == 0
        if (horizontalOnTop) argb(20 + ly * 12, ly < 3) else argb(20 + lx * 12, lx < 3)
    }

    /** Sparse bright sparkles on a faint grain. */
    private fun glitter(): Bitmap {
        val n = 256
        val rnd = Random(21)
        val px = IntArray(n * n)
        for (i in px.indices) if (rnd.nextFloat() < 0.18f) px[i] = argb(20 + rnd.nextInt(30), rnd.nextBoolean())
        repeat(140) {
            val sx = rnd.nextInt(n); val sy = rnd.nextInt(n); val a = 150 + rnd.nextInt(105)
            fun p(x: Int, y: Int, al: Int) { px[((y + n) % n) * n + (x + n) % n] = argb(al, true) }
            p(sx, sy, a); p(sx + 1, sy, a / 2); p(sx - 1, sy, a / 2); p(sx, sy + 1, a / 2); p(sx, sy - 1, a / 2)
        }
        return Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)
    }
}
