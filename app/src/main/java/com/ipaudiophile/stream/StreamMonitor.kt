package com.ipaudiophile.stream

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat

/** Has no logic: Android only lets an app read other apps' media sessions once a notification listener of its own is enabled. */
class StreamListener : NotificationListenerService()

/** What another music app (a streaming app, for example) is playing right now. */
class ExtTrack(
    val pkg: String,
    val app: String,
    val title: String,
    val artist: String,
    val album: String,
    val art: ImageBitmap?,
    val durMs: Long,
    val playing: Boolean,
)

/**
 * Mirrors the media session of another music app so the wheel can show and control it.
 * Reads only title, artist, album, artwork and playback state, on the device. Nothing is stored or sent.
 */
class StreamMonitor(private val ctx: Context, private val onChange: () -> Unit) {
    private val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listener = ComponentName(ctx, StreamListener::class.java)
    private var controller: MediaController? = null
    private var started = false

    private val cb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = onChange()
        override fun onPlaybackStateChanged(state: PlaybackState?) = onChange()
        override fun onSessionDestroyed() { pick(null); onChange() }
    }

    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { pick(it); onChange() }

    fun hasAccess(): Boolean = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun start() {
        if (started || !hasAccess()) return
        try {
            msm.addOnActiveSessionsChangedListener(sessions, listener)
            started = true
            pick(msm.getActiveSessions(listener))
        } catch (_: SecurityException) {
        }
    }

    fun stop() {
        if (started) try { msm.removeOnActiveSessionsChangedListener(sessions) } catch (_: Exception) {}
        started = false
        controller?.unregisterCallback(cb)
        controller = null
    }

    /** Prefers a session that is playing, then the first one that has a title; ignores this app's own session. */
    private fun pick(list: List<MediaController>?) {
        val others = (list ?: emptyList()).filter { it.packageName != ctx.packageName }
        val best = others.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: others.firstOrNull { it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) != null }
        if (best?.sessionToken == controller?.sessionToken) return
        controller?.unregisterCallback(cb)
        controller = best
        best?.registerCallback(cb)
    }

    fun current(): ExtTrack? {
        val c = controller ?: return null
        val m = c.metadata ?: return null
        val title = m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return null
        val artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val bmp: Bitmap? = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        return ExtTrack(
            pkg = c.packageName,
            app = appLabel(c.packageName),
            title = title,
            artist = artist,
            album = m.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: "",
            art = bmp?.asImageBitmap(),
            durMs = m.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0),
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
        )
    }

    /** Playback position, advanced from the last update the other app reported. */
    fun positionMs(): Long {
        val st = controller?.playbackState ?: return 0
        if (st.state != PlaybackState.STATE_PLAYING) return st.position.coerceAtLeast(0)
        return (st.position + (SystemClock.elapsedRealtime() - st.lastPositionUpdateTime) * st.playbackSpeed).toLong().coerceAtLeast(0)
    }

    private fun appLabel(pkg: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        "Other app"
    }

    /** Asks another app's active media session to search and play [q]. False if that app has no session or we have no access. */
    fun playFromSearch(pkg: String, q: String): Boolean {
        if (!hasAccess()) return false
        val c = try { msm.getActiveSessions(listener) } catch (_: SecurityException) { return false }
        val t = c.firstOrNull { it.packageName == pkg && it.playbackState != null } ?: return false
        t.transportControls.playFromSearch(q, null)
        return true
    }

    fun toggle() { controller?.transportControls?.let { if (controller?.playbackState?.state == PlaybackState.STATE_PLAYING) it.pause() else it.play() } }
    fun next() { controller?.transportControls?.skipToNext() }
    fun prev() { controller?.transportControls?.let { if (positionMs() > 3000) it.seekTo(0) else it.skipToPrevious() } }
    fun seekTo(ms: Long) { controller?.transportControls?.seekTo(ms) }
}
