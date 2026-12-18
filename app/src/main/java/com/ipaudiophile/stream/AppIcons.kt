package com.ipaudiophile.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The launcher icon of another music app, read from the installed app itself (nothing is bundled or downloaded).
 * It marks songs that come from Spotify, YouTube Music, Amazon Music and so on; songs on the phone get no icon.
 */
object AppIcons {
    private val cache = HashMap<String, ImageBitmap?>()

    fun load(ctx: Context, pkg: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(pkg) {
            try { ctx.packageManager.getApplicationIcon(pkg).toBitmap(72, 72).asImageBitmap() } catch (_: Exception) { null }
        }
    }
}

@Composable
fun rememberAppIcon(pkg: String?): ImageBitmap? {
    val ctx = LocalContext.current
    val st = produceState<ImageBitmap?>(null, pkg) {
        value = if (pkg == null) null else withContext(Dispatchers.Default) { AppIcons.load(ctx, pkg) }
    }
    return st.value
}
