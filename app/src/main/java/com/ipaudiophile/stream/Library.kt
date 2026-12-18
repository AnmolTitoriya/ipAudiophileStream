package com.ipaudiophile.stream

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val track: Int,
    val added: Long,
    val composer: String = "",
    val podcast: Boolean = false,
    val audiobook: Boolean = false,
) {
    val albumKey: String get() = if (albumId > 0) "a$albumId" else "n$album|$artist"

    fun toItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).build()
        )
        .build()
}

class Album(val name: String, val artist: String, val songs: List<Song>) {
    val cover: Song get() = songs.first()
}

object Library {
    fun load(ctx: Context): List<Song> {
        val m = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = mutableListOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.COMPOSER,
        )
        val hasGenre = Build.VERSION.SDK_INT >= 30
        if (hasGenre) proj += MediaStore.Audio.Media.GENRE
        val hasFlags = Build.VERSION.SDK_INT >= 29
        if (hasFlags) { proj += MediaStore.Audio.Media.IS_PODCAST; proj += MediaStore.Audio.Media.IS_AUDIOBOOK }
        val fi = proj.size - 2
        // WhatsApp audio and call recordings are not music: keep them out of the library (matched on the folder name)
        val pathCol = if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA
        val hidden = arrayOf("%whatsapp%", "%call%rec%", "%rec%call%", "call/%", "%/call/%")
        val sel = "${MediaStore.Audio.Media.DURATION} >= 1000 AND " +
            "${MediaStore.Audio.Media.IS_RINGTONE}=0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION}=0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM}=0" +
            hidden.joinToString("") { " AND ($pathCol IS NULL OR LOWER($pathCol) NOT LIKE ?)" }
        val out = ArrayList<Song>()
        try {
            ctx.contentResolver.query(m, proj.toTypedArray(), sel, hidden, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    fun clean(s: String?, fallback: String) =
                        if (s.isNullOrBlank() || s == "<unknown>") fallback else s
                    out += Song(
                        id = id,
                        uri = ContentUris.withAppendedId(m, id),
                        title = clean(c.getString(1), "Unknown"),
                        artist = clean(c.getString(2), "Unknown Artist"),
                        album = clean(c.getString(3), "Unknown Album"),
                        albumId = c.getLong(4),
                        genre = if (hasGenre) clean(c.getString(9), "Unknown Genre") else "Unknown Genre",
                        durationMs = c.getLong(5),
                        track = c.getInt(6) % 1000,
                        added = c.getLong(7),
                        composer = c.getString(8)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "",
                        podcast = hasFlags && c.getInt(fi) != 0,
                        audiobook = hasFlags && c.getInt(fi + 1) != 0,
                    )
                }
            }
        } catch (_: SecurityException) {
        }
        return out
    }
}

object Art {
    private object None
    private val cache = LruCache<String, Any>(40)

    suspend fun load(ctx: Context, song: Song): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = song.albumKey
        cache.get(key)?.let { return@withContext it as? ImageBitmap }
        var bmp: android.graphics.Bitmap? = null
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, song.uri)
                r.embeddedPicture?.let { bytes ->
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                    var s = 1
                    while (o.outWidth / (s * 2) >= 480) s *= 2
                    bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s })
                }
            } finally {
                r.release()
            }
        } catch (_: Exception) {
        }
        if (bmp == null && Build.VERSION.SDK_INT >= 29) {
            try { bmp = ctx.contentResolver.loadThumbnail(song.uri, Size(480, 480), null) } catch (_: Exception) {}
        }
        val img = bmp?.asImageBitmap()
        cache.put(key, img ?: None)
        img
    }
}

@Composable
fun rememberArt(song: Song?): ImageBitmap? {
    val ctx = LocalContext.current
    val st = produceState<ImageBitmap?>(null, song?.albumKey) {
        value = if (song == null) null else Art.load(ctx, song)
    }
    return st.value
}

fun Library.loadPlaylists(ctx: Context): List<Pair<String, List<Long>>> {
    val out = ArrayList<Pair<String, List<Long>>>()
    try {
        val base = MediaStore.Audio.Playlists.EXTERNAL_CONTENT_URI
        ctx.contentResolver.query(base, arrayOf(MediaStore.Audio.Playlists._ID, MediaStore.Audio.Playlists.NAME), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val ids = ArrayList<Long>()
                ctx.contentResolver.query(
                    MediaStore.Audio.Playlists.Members.getContentUri("external", id),
                    arrayOf(MediaStore.Audio.Playlists.Members.AUDIO_ID), null, null, MediaStore.Audio.Playlists.Members.PLAY_ORDER
                )?.use { m -> while (m.moveToNext()) ids += m.getLong(0) }
                out += (c.getString(1) ?: "Playlist") to ids
            }
        }
    } catch (_: Exception) {
    }
    return out
}
