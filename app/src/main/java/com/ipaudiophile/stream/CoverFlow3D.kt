package com.ipaudiophile.stream

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Album Flow drawn as a tiny 3D scene: every cover is a square in world space, turned about the vertical axis,
 * pushed toward the viewer at the center, and projected with a real perspective camera. The 4 projected corners
 * are mapped onto the artwork with Matrix.setPolyToPoly, so the trapezoids, foreshortening and reflections are exact.
 *
 * World units: the cover edge is 1.0. x right, y down, z toward the viewer. Camera on the z axis at distance EYE.
 */
private const val EYE = 8f            // camera distance (smaller = stronger perspective)
private const val ANGLE = 55f         // degrees every side cover is turned
private const val LIFT = 0.36f        // how far the center cover is pushed toward the viewer
private const val X_FIRST = 0.82f     // first side cover centre (world units from centre)
private const val X_STEP = 0.25f      // spacing of the remaining side covers
private const val CENTER_SCALE = EYE / (EYE - LIFT)
private const val SIDE_H = 0.86f       // side covers are drawn this much shorter than the centre one
private const val BIG = 1.25f         // Album Flow is always the big size
private const val REFLECT = 0.32f     // reflection height (cover units) before it has faded out

private object NoArt

private val noteBitmap: Bitmap by lazy {
    val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(b)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, 256f, 0xFF9DB4C9.toInt(), 0xFF5F7C99.toInt(), Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, 256f, 256f, p)
    p.shader = null
    p.color = 0xF2FFFFFF.toInt()
    // two beamed notes
    c.save(); c.rotate(-20f, 92f, 188f); c.drawOval(62f, 168f, 122f, 212f, p); c.restore()
    c.save(); c.rotate(-20f, 172f, 168f); c.drawOval(142f, 148f, 202f, 192f, p); c.restore()
    c.drawRect(112f, 62f, 124f, 190f, p)
    c.drawRect(192f, 42f, 204f, 170f, p)
    val beam = android.graphics.Path().apply { moveTo(112f, 62f); lineTo(204f, 42f); lineTo(204f, 78f); lineTo(112f, 98f); close() }
    c.drawPath(beam, p)
    b
}

private class CoverGeom(val sx: FloatArray, val sy: FloatArray, val rsy: FloatArray, val z: FloatArray)

@Composable
fun CoverFlow(s: PodState, p: Page, th: ScreenTheme) {
    val albums = p.albums
    if (albums.isEmpty()) {
        Box(Modifier.fillMaxSize().background(th.stage), contentAlignment = Alignment.Center) { Text("No albums", color = th.sub) }
        return
    }
    val ctx = LocalContext.current
    val textColor = if (th.dark) Color.White else Color.Black

    // Position animates with a quick, slightly under-damped spring: fast start, soft landing (like the real thing).
    val pos = remember { Animatable(p.sel.toFloat()) }
    LaunchedEffect(p.sel) { pos.animateTo(p.sel.toFloat(), spring(dampingRatio = 0.72f, stiffness = 520f)) }

    val arts = remember { mutableStateMapOf<String, Any>() }
    LaunchedEffect(p.sel, albums) {
        for (i in max(0, p.sel - 7)..min(albums.size - 1, p.sel + 7)) {
            val cover = albums[i].cover
            if (cover.albumKey !in arts) arts[cover.albumKey] = Art.load(ctx, cover)?.asAndroidBitmap() ?: NoArt
        }
    }

    val m = remember { Matrix() }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val mask = remember { Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) } }
    val src = remember { FloatArray(8) }
    val dst = remember { FloatArray(8) }
    val geom = remember { CoverGeom(FloatArray(4), FloatArray(4), FloatArray(4), FloatArray(4)) }

    Box(Modifier.fillMaxSize().background(th.stage)) {
        Column(Modifier.fillMaxSize()) {
            Canvas(
                Modifier.weight(1f).fillMaxWidth()
                    .pointerInput(albums) {
                        detectTapGestures { o ->
                            // pick the cover whose centre is nearest the tap
                            val cs = min(size.height * 0.54f * BIG, size.width * 0.40f * BIG)
                            val u = cs / CENTER_SCALE
                            var best = p.sel; var bd = Float.MAX_VALUE
                            for (i in max(0, p.sel - 7)..min(albums.size - 1, p.sel + 7)) {
                                val d = i - pos.value
                                val x = size.width / 2f + (if (abs(d) < 1f) d * X_FIRST else (if (d > 0) 1 else -1) * (X_FIRST + (abs(d) - 1f) * X_STEP)) * u
                                if (abs(o.x - x) < bd) { bd = abs(o.x - x); best = i }
                            }
                            if (best == p.sel) s.onSelect() else p.sel = best
                        }
                    }
                    .pointerInput(albums) {
                        var acc = 0f
                        detectHorizontalDragGestures(onDragStart = { acc = 0f }) { _, dx ->
                            acc += dx
                            val step = size.width * 0.07f
                            while (abs(acc) > step) {
                                val dir = if (acc > 0) -1 else 1
                                acc -= -dir * step
                                p.sel = (p.sel + dir).coerceIn(0, albums.size - 1)
                            }
                        }
                    }
            ) {
                val w = size.width; val h = size.height
                val factor = BIG
                val cs = min(h * 0.54f * factor, w * 0.40f * factor)     // on-screen size of the centre cover
                val u = cs / CENTER_SCALE                                // pixels per world unit at z = 0
                val cx0 = w / 2f
                val cy0 = h * 0.06f + cs * 0.5f
                val centre = pos.value
                val lo = max(0, (centre - 8).toInt())
                val hi = min(albums.size - 1, (centre + 8).toInt() + 1)

                // far -> near so the centre cover is painted last
                val order = (lo..hi).sortedByDescending { abs(it - centre) }
                for (i in order) {
                    val d = i - centre
                    val ad = abs(d)
                    val sgn = if (d >= 0) 1f else -1f
                    val c = d.coerceIn(-1f, 1f)
                    val t = abs(c)
                    // the turn happens quickly (ease-out) while the cover is still travelling to its slot
                    val turn = 1f - (1f - t) * (1f - t)
                    val ang = Math.toRadians((sgn * ANGLE * turn).toDouble()).toFloat()
                    val xw = if (ad < 1f) d * X_FIRST else sgn * (X_FIRST + (ad - 1f) * X_STEP)
                    val z0 = (1f - t) * LIFT
                    val ca = cos(ang); val sa = sin(ang)
                    val gh = 1f - t * (1f - SIDE_H)

                    var k = 0
                    // corners in order TL, TR, BR, BL
                    for (corner in 0..3) {
                        val lx = if (corner == 0 || corner == 3) -0.5f else 0.5f
                        val ly = if (corner < 2) -0.5f else 0.5f
                        val wx = xw + lx * ca
                        val wz = z0 - lx * sa
                        val sc = EYE / (EYE - wz)
                        geom.sx[corner] = cx0 + wx * sc * u
                        val wy = ly * gh
                        geom.sy[corner] = cy0 + wy * sc * u
                        geom.z[corner] = sc
                        // mirrored about the cover's own bottom edge (the floor): y' = 2*bottom - y
                        geom.rsy[corner] = cy0 + (gh - wy) * sc * u
                        k++
                    }

                    val key = albums[i].cover.albumKey
                    val bmp = (arts[key] as? Bitmap) ?: noteBitmap
                    val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
                    src[0] = 0f; src[1] = 0f; src[2] = bw; src[3] = 0f; src[4] = bw; src[5] = bh; src[6] = 0f; src[7] = bh

                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        // reflection first (it sits under the cover)
                        for (corner in 0..3) { dst[corner * 2] = geom.sx[corner]; dst[corner * 2 + 1] = geom.rsy[corner] }
                        // the quad is already mirrored in space, so the same source corners give a flipped image
                        m.setPolyToPoly(src, 0, dst, 0, 4)
                        val layer = nc.saveLayer(0f, 0f, w, h, null)
                        nc.drawBitmap(bmp, m, paint)
                        val top = (geom.sy[2] + geom.sy[3]) / 2f
                        mask.shader = LinearGradient(0f, top, 0f, top + REFLECT * cs, 0x80FFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP)
                        nc.drawRect(0f, 0f, w, h, mask)
                        nc.restoreToCount(layer)

                        // the cover itself
                        for (corner in 0..3) { dst[corner * 2] = geom.sx[corner]; dst[corner * 2 + 1] = geom.sy[corner] }
                        m.setPolyToPoly(src, 0, dst, 0, 4)
                        nc.drawBitmap(bmp, m, paint)
                    }
                }
            }

            val a = albums[p.sel.coerceIn(0, albums.size - 1)]
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(a.name, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(a.artist, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        val ov = p.overlay
        if (ov != null) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.18f)))
            Column(Modifier.fillMaxHeight().fillMaxWidth(0.80f).padding(top = 10.dp).align(Alignment.TopCenter).background(th.bg)) {
                Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(th.hiTop, th.hiBottom))).padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Text(ov.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ov.note, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                EntryList(ov, ov.items(), th, playingId = s.cur?.id)
            }
        }
    }
}
