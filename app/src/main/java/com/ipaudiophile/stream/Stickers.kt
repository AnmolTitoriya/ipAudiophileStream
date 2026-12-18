package com.ipaudiophile.stream

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One sticker on the device body. src is "icon:<name>" for a built-in one or "img:<file>" for the user's own picture. x, y are the centre as fractions of the body, size is a fraction of its width. */
data class Sticker(val src: String, val x: Float, val y: Float, val size: Float, val color: Long, val rot: Float = 0f)

val BUILTIN_STICKERS: List<Pair<String, ImageVector>> = listOf(
    "Music note" to Icons.Filled.MusicNote, "Headphones" to Icons.Filled.Headphones, "Heart" to Icons.Filled.Favorite,
    "Star" to Icons.Filled.Star, "Bolt" to Icons.Filled.Bolt, "Moon" to Icons.Filled.NightsStay, "Sun" to Icons.Filled.WbSunny,
    "Rocket" to Icons.Filled.RocketLaunch, "Smile" to Icons.Filled.EmojiEmotions, "Paw" to Icons.Filled.Pets,
    "Flame" to Icons.Filled.LocalFireDepartment, "Cloud" to Icons.Filled.Cloud, "Diamond" to Icons.Filled.Diamond,
    "Record" to Icons.Filled.Album, "Piano" to Icons.Filled.Piano, "Mic" to Icons.Filled.Mic,
    "Sound wave" to Icons.Filled.GraphicEq, "Cake" to Icons.Filled.Cake, "Party" to Icons.Filled.Celebration,
)

val STICKER_COLORS: List<Long> = listOf(0xFFFFFFFF, 0xFF111111, 0xFFE5435D, 0xFFF08A2B, 0xFFEDCB74, 0xFF58B45E, 0xFF3F7FD6, 0xFFE56FA9, 0xFF9B7BE0)

private fun icon(name: String): ImageVector? = BUILTIN_STICKERS.firstOrNull { it.first == name }?.second

/** The user's stickers: stored on the phone only (settings plus copies of the chosen pictures in the app's private folder). */
class StickerState(private val ctx: Context, private val prefs: SharedPreferences) {
    val items = mutableStateListOf<Sticker>()
    var sel by mutableIntStateOf(-1)
    private val dir get() = File(ctx.filesDir, "stickers").also { it.mkdirs() }
    private val ui = Handler(Looper.getMainLooper())

    init { load() }

    fun load() {
        items.clear()
        try {
            val a = JSONArray(prefs.getString("stickers", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val src = o.getString("s")
                if (src.startsWith("img:") && !File(dir, src.removePrefix("img:")).exists()) continue
                items += Sticker(src, o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getDouble("z").toFloat(), o.getLong("c"), o.optDouble("r", 0.0).toFloat())
            }
        } catch (_: Exception) {
        }
    }

    private fun save() {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("s", it.src).put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("z", it.size.toDouble()).put("c", it.color).put("r", it.rot.toDouble())) }
        prefs.edit().putString("stickers", a.toString()).apply()
    }

    private fun add(s: Sticker) {
        if (items.size >= 30) return
        items += s
        sel = items.lastIndex
        save()
    }

    /** New stickers start just below the screen, near the middle. */
    fun addBuiltIn(name: String) = add(Sticker("icon:$name", 0.5f, 0.42f, 0.16f, STICKER_COLORS[0]))

    /** Copies a picture the user chose into private storage (shrunk to at most 512 px, transparency kept) and adds it. */
    fun addImage(uri: Uri) {
        Thread {
            try {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
                var s = 1
                while (o.outWidth / (s * 2) >= 512 || o.outHeight / (s * 2) >= 512) s *= 2
                val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return@Thread
                val k = minOf(1f, 512f / maxOf(bmp.width, bmp.height))
                val out = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true) else bmp
                val name = "s${System.currentTimeMillis()}.png"
                File(dir, name).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
                ui.post { add(Sticker("img:$name", 0.5f, 0.42f, 0.22f, STICKER_COLORS[0])) }
            } catch (_: Exception) {
            }
        }.start()
    }

    fun select(i: Int) { sel = i }

    fun place(i: Int, x: Float, y: Float) {
        if (i !in items.indices) return
        items[i] = items[i].copy(x = x, y = y)
    }

    fun commit() = save()

    /** Pinch and twist on the device: resize and rotate by any amount. */
    fun transform(i: Int, zoom: Float, degrees: Float) {
        if (i !in items.indices) return
        val s = items[i]
        items[i] = s.copy(size = (s.size * zoom).coerceIn(0.06f, 0.6f), rot = ((s.rot + degrees) % 360f + 360f) % 360f)
    }

    /** Exact turns from the Stickers screen. */
    fun rotateSel(degrees: Float) {
        val i = sel
        if (i !in items.indices) return
        val s = items[i]
        items[i] = s.copy(rot = ((s.rot + degrees) % 360f + 360f) % 360f)
        save()
    }

    fun resizeSel(factor: Float) {
        val i = sel
        if (i !in items.indices) return
        items[i] = items[i].copy(size = (items[i].size * factor).coerceIn(0.06f, 0.6f))
        save()
    }

    fun recolorSel() {
        val i = sel
        if (i !in items.indices || !items[i].src.startsWith("icon:")) return
        val n = (STICKER_COLORS.indexOf(items[i].color) + 1) % STICKER_COLORS.size
        items[i] = items[i].copy(color = STICKER_COLORS[n])
        save()
    }

    fun removeSel() {
        val i = sel
        if (i !in items.indices) return
        deleteFile(items[i])
        items.removeAt(i)
        sel = -1
        save()
    }

    fun removeAll() {
        items.forEach { deleteFile(it) }
        items.clear()
        sel = -1
        save()
    }

    private fun deleteFile(s: Sticker) {
        if (s.src.startsWith("img:")) File(dir, s.src.removePrefix("img:")).delete()
    }

    fun file(src: String) = File(dir, src.removePrefix("img:"))
}

/**
 * Draws the stickers over the device body (below the screen: a sticker can never sit on it) and, only while the Stickers
 * screen is open, lets the user tap, drag and select them. Everywhere else the layer takes no touches, so the wheel still works.
 */
@Composable
fun StickerLayer(st: StickerState, editing: Boolean, minTop: Dp, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        val density = LocalDensity.current
        val wPx = with(density) { w.toPx() }
        val hPx = with(density) { h.toPx() }
        val minTopPx = with(density) { minTop.toPx() }
        val edit by rememberUpdatedState(editing)
        // save once the screen is left (stickers are also saved on every button press), so a drag or twist is never lost
        DisposableEffect(editing) { onDispose { if (!editing) st.commit() } }
        LaunchedEffect(editing) { while (editing) { delay(1000); st.commit() } }   // and once a second while editing
        st.items.forEachIndexed { i, s ->
            val side = w * s.size
            val sidePx = with(density) { side.toPx() }
            val x = (s.x * wPx - sidePx / 2f)
            val y = (s.y * hPx - sidePx / 2f)
            var m = Modifier.offset { IntOffset(x.toInt(), y.toInt()) }.size(side)
            if (editing) {
                // touch handling sits outside the rotation, so a drag always follows the finger
                m = m.pointerInput(i, st.items.size) {
                    detectTapGestures { st.select(i) }
                }.pointerInput(i, st.items.size) {
                    detectTransformGestures(onGesture = { _, pan, zoom, rotation ->
                        val cur = st.items.getOrNull(i) ?: return@detectTransformGestures
                        st.select(i)
                        st.transform(i, zoom, rotation)
                        val now = st.items.getOrNull(i) ?: return@detectTransformGestures
                        val half = wPx * now.size / 2f
                        val nx = (cur.x * wPx + pan.x).coerceIn(half, (wPx - half).coerceAtLeast(half))
                        val ny = (cur.y * hPx + pan.y).coerceIn(minTopPx + half, (hPx - half).coerceAtLeast(minTopPx + half))
                        st.place(i, nx / wPx, ny / hPx)
                    })
                }
            }
            m = m.graphicsLayer { rotationZ = s.rot }
            if (editing && st.sel == i) m = m.border(2.dp, Color(0xFF3F8FE0), RoundedCornerShape(6.dp))
            if (s.src.startsWith("icon:")) {
                icon(s.src.removePrefix("icon:"))?.let { Icon(it, null, tint = Color(s.color), modifier = m) }
            } else {
                val bmp = rememberStickerBitmap(st, s.src)
                if (bmp != null) Image(bmp, null, m, contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
private fun rememberStickerBitmap(st: StickerState, src: String): ImageBitmap? {
    val v = produceState<ImageBitmap?>(null, src) {
        value = withContext(Dispatchers.IO) { try { BitmapFactory.decodeFile(st.file(src).path)?.asImageBitmap() } catch (_: Exception) { null } }
    }
    return v.value
}
