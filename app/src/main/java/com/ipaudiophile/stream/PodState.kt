package com.ipaudiophile.stream

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors

enum class Kind { LIST, COVERFLOW, NOWPLAYING, SEARCH, TEXT, COLOR, SLIDER }
enum class Pane { NONE, AUTO }

class Entry(
    val label: String,
    val right: String = "",
    val sub: String? = null,
    val arrow: Boolean = false,
    val dot: Color? = null,
    val shape: Int = 0,   // with dot: 1 device body, 2 wheel ring, 3 centre button, 4 button text
    val icon: ImageVector? = null,
    val note: String = "",
    val paneTitle: String? = null,
    val thumb: Song? = null,
    val noteThumb: Boolean = false,
    val songId: Long = -1L,
    val logo: Boolean = false,
    val appPkg: String? = null,
    val onSelect: () -> Unit = {},
)

class Page(
    val title: String,
    val kind: Kind = Kind.LIST,
    val pane: Pane = Pane.NONE,
    val albums: List<Album> = emptyList(),
    val target: Int = 0,
    val mode: Int = 0,
    val link: String? = null,
    val links: List<Pair<String, String>> = emptyList(),
    val lines: List<Pair<String, String>> = emptyList(),
    val note: String = "",
    val dividers: Boolean = false,   // thin line under every row, not just rows that carry a value
    val items: () -> List<Entry> = { emptyList() },
) {
    var sel by mutableIntStateOf(0)
    val hsv = mutableStateListOf(0f, 1f, 1f)
    var overlay by mutableStateOf<Page?>(null)
    var sel2 by mutableIntStateOf(0)
    var inResults by mutableStateOf(false)
}

val LETTERS = ('A'..'Z').map { it.toString() } + ('0'..'9').map { it.toString() } + listOf(" ", "⌫", "↵")

const val STICKER_PAGE = 7
const val T_BODY = 0
const val T_WHEEL = 1
const val T_CENTER = 2
const val T_TEXT = 3
val WHEEL_SIZES = listOf("Small" to 0.62f, "Medium" to 0.74f, "Large" to 0.84f, "Extra Large" to 0.94f)

fun darken(c: Color, f: Float) = Color(c.red * f, c.green * f, c.blue * f, c.alpha)

/** One screen of the first-run guide. hl: which part of the wheel pulses (0 none, 1 ring, 2 centre + MENU, 3 sides + bottom, 4 centre). */
class GuideStep(val title: String, val body: String, val hl: Int)

val GUIDE = listOf(
    GuideStep("Welcome", "ipAudiophile Stream plays the music on your phone with a touch wheel. This short guide shows you how it works.\n\nYou will be asked to allow access to your music after it.", 0),
    GuideStep("Scroll", "Slide your finger around the wheel.\nClockwise moves down, anticlockwise moves up.", 1),
    GuideStep("Select and Back", "Press the center button to select.\nTap MENU to go back.\nHold MENU to jump to the main menu.", 2),
    GuideStep("Play and Skip", "Tap the bottom to play or pause.\nTap right or left for the next or previous song, and hold them to fast-forward or rewind.\nIn Album Flow they move between albums.", 3),
    GuideStep("Now Playing", "Turn the wheel to change the volume.\nPress the center button to switch between the seek bar, shuffle and star rating. It goes back to the progress bar after 3 seconds.", 4),
    GuideStep("Other music apps", "To control Spotify, YouTube Music or other music apps from the wheel, open Streaming Apps on the main menu and turn on Streaming Mode.\n\nAndroid will ask you to allow notification access for ipAudiophile Stream. It is only used to see which song another app is playing. It never reads your messages.", 0),
    GuideStep("Search and Play", "In Streaming Apps, choose Search and Play, type a song or artist with the wheel, then pick the app that should play it.\n\nThe song shows on Now Playing with that app's logo, and the wheel controls it.", 0),
    GuideStep("Make it yours", "Open Settings to change colors, textures, stickers, shadows, wheel size and sounds.\n\nYou can read this guide again any time in Settings > How to Use.", 0),
)

class Preset(val name: String, val body: Color, val wheel: Color, val center: Color, val text: Color)

val PRESETS = listOf(
    Preset("Black", Color(0xFF3A3A3F), Color(0xFF151517), Color(0xFF55555B), Color.White),
    Preset("Silver", Color(0xFFD9DCE1), Color(0xFFEDEEF1), Color(0xFFF2F3F5), Color(0xFF55585E)),
    Preset("Red", Color(0xFFC2364F), Color(0xFF0A0A0A), Color(0xFFE5435D), Color.White),
    Preset("Orange", Color(0xFFF08A2B), Color(0xFF0A0A0A), Color(0xFFFFA24A), Color.White),
    Preset("Gold", Color(0xFFD8B45A), Color(0xFF0A0A0A), Color(0xFFEDCB74), Color.White),
    Preset("Green", Color(0xFF58B45E), Color(0xFF0A0A0A), Color(0xFF74CB7A), Color.White),
    Preset("Blue", Color(0xFF3F7FD6), Color(0xFF0A0A0A), Color(0xFF5E9BEB), Color.White),
    Preset("Pink", Color(0xFFE56FA9), Color(0xFF0A0A0A), Color(0xFFF58CBF), Color.White),
)

class PodState(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app
    private val prefs = ctx.getSharedPreferences("ip", Context.MODE_PRIVATE)
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    // one-time migration: colours saved by older test builds would hide the new #4F0A1D default
    init {
        if (prefs.getInt("defaultsV", 0) < 2) prefs.edit().remove("cBody").remove("cCenter").putInt("defaultsV", 2).apply()
    }

    // stickers: edited only from Settings > Stickers
    val stickers = StickerState(app, prefs)
    var pickImage: () -> Unit = {}
    val editingStickers: Boolean get() = guideStep < 0 && stack.isNotEmpty() && page.mode == STICKER_PAGE && page.overlay == null

    // library
    var songs by mutableStateOf(emptyList<Song>())
    private var byId = emptyMap<Long, Song>()
    var hasPermission by mutableStateOf(false)
    var requestPermission: () -> Unit = {}

    // first-run guide: -1 = hidden, otherwise the index into GUIDE
    var guideStep by mutableIntStateOf(if (prefs.getBoolean("guideSeen", false)) -1 else 0)
    fun startGuide() { guideStep = 0 }
    fun guideNext() { if (guideStep >= GUIDE.lastIndex) endGuide() else guideStep++ }
    fun guidePrev() { if (guideStep > 0) guideStep-- }
    fun endGuide() {
        guideStep = -1
        prefs.edit().putBoolean("guideSeen", true).apply()
        if (!hasPermission) requestPermission()   // ask for the music permission only after the explanation
    }

    // settings
    var dark by mutableStateOf(prefs.getBoolean("dark", false))
    var bodyC by mutableStateOf(Color(prefs.getInt("cBody", 0xFF4F0A1D.toInt())))
    var wheelC by mutableStateOf(Color(prefs.getInt("cWheel", PRESETS[2].wheel.toArgb())))
    var centerC by mutableStateOf(Color(prefs.getInt("cCenter", 0xFF4F0A1D.toInt())))
    var textC by mutableStateOf(Color(prefs.getInt("cText", PRESETS[2].text.toArgb())))
    var wheelSize by mutableIntStateOf(prefs.getInt("wsize", 2))
    var sens by mutableIntStateOf(prefs.getInt("sens", 1)) // 0 low, 1 medium, 2 high
    var sounds by mutableStateOf(prefs.getBoolean("sounds", true))
    var vibrate by mutableStateOf(prefs.getBoolean("vibrate", true))
    var shuffleMode by mutableIntStateOf(prefs.getInt("shuffle", 0)) // 0 off, 1 songs, 2 albums
    var coverBig by mutableStateOf(prefs.getBoolean("coverBig", false))
    var touchScreen by mutableStateOf(prefs.getBoolean("touch", true))
    var systemVolume by mutableStateOf(prefs.getBoolean("sysVol", false))
    var split by mutableStateOf(true)
    var immersive by mutableStateOf(false)
    val ratings = mutableStateMapOf<Long, Int>()
    // metallic texture opacity and shadow strength for [device, wheel, center button]
    var texStyle by mutableIntStateOf(prefs.getInt("texStyle", 0))   // index into Textures.NAMES
    val texture = mutableStateListOf(prefs.getFloat("tex0", 0f), prefs.getFloat("tex1", 0f), prefs.getFloat("tex2", 0f))
    val shadow = mutableStateListOf(prefs.getFloat("sh0", 0f), prefs.getFloat("sh1", 0.5f), prefs.getFloat("sh2", 0.35f))

    fun setFx(mode: Int, target: Int, v: Float) {
        val c = v.coerceIn(0f, 1f)
        if (mode == 0) { texture[target] = c; prefs.edit().putFloat("tex$target", c).apply() }
        else { shadow[target] = c; prefs.edit().putFloat("sh$target", c).apply() }
    }
    fun getFx(mode: Int, target: Int) = if (mode == 0) texture[target] else shadow[target]

    // playback mirror
    private var controller: MediaController? = null
    private var pending = mutableListOf<(MediaController) -> Unit>()
    var isPlaying by mutableStateOf(false)
    var cur by mutableStateOf<Song?>(null)
    var queueIndex by mutableIntStateOf(0)
    var queueSize by mutableIntStateOf(0)
    var posMs by mutableLongStateOf(0)
    var durMs by mutableLongStateOf(0)
    var shuffleOn by mutableStateOf(false)
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
    var volume by mutableStateOf(1f)
    var npMode by mutableIntStateOf(0) // 0 progress+volume, 1 scrubber, 2 shuffle slider, 3 rating
    var volShownAt by mutableLongStateOf(0)
    var npTouched by mutableLongStateOf(0)   // last wheel/centre input on Now Playing (for the auto-return)
    var holdSeek by mutableIntStateOf(0)     // +1 / -1 while the next / previous side of the wheel is held
    var now by mutableLongStateOf(System.currentTimeMillis())
    var battery by mutableIntStateOf(100)

    // streaming mode: mirror and control another music app's session
    var streamMode by mutableStateOf(prefs.getBoolean("stream", false))
    private var extTrack by mutableStateOf<ExtTrack?>(null)
    private val monitor: StreamMonitor = StreamMonitor(ctx) { extTrack = if (streamMode) monitor.current() else null }
    /** The other app's track, shown on Now Playing only while this app is not playing its own music. */
    val extShown: ExtTrack? get() = if (streamMode && !isPlaying) extTrack else null
    private val streaming get() = extShown != null

    fun toggleStream() {
        streamMode = !streamMode
        save("stream", streamMode)
        if (streamMode && !monitor.hasAccess()) push(accessPage())   // explain first; Android's own screen opens only after "Continue"
        refreshStream()
    }

    private fun accessPage() = Page("Allow access", pane = Pane.AUTO) {
        listOf(
            Entry("Why this is needed", icon = Icons.Filled.Cast, paneTitle = "",
                note = "Lets ipAudiophile Stream see which song another music app is playing, so it can show it and send play, pause and skip. It never reads your messages or notifications, and nothing leaves your phone."),
            Entry("Continue", icon = Icons.Filled.Cast, paneTitle = "", note = "Opens Android's notification access screen. Switch ipAudiophile Stream on there.") { openAccessSettings(); back() },
            Entry("Not now", icon = Icons.Filled.Cast, paneTitle = "", note = "Streaming Mode stays off.") { streamMode = false; save("stream", false); back() },
        )
    }

    private fun openAccessSettings() {
        try {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    /** Starts or stops the monitor to match the setting and the access the user has granted. Call when the app comes to the front. */
    fun refreshStream() {
        sApps = StreamApps.list(ctx)
        if (streamMode && monitor.hasAccess()) { monitor.start(); extTrack = monitor.current() }
        else { monitor.stop(); extTrack = null }
    }

    // streaming apps: the music apps on this phone, to open them and let the wheel take over
    private var sApps by mutableStateOf<List<StreamApp>>(emptyList())

    private fun streamingAppsPage() = Page("Streaming Apps") {
        buildList {
            add(Entry("Streaming Mode", if (!streamMode) "Off" else if (monitor.hasAccess()) "On" else "Allow access") { toggleStream() })
            add(Entry("Search and Play", arrow = true) { query = ""; push(streamSearchPage()) })
            sApps.forEach { a -> add(Entry(a.label, appPkg = a.pkg) { openStreamApp(a) }) }
            if (sApps.isEmpty()) add(Entry("No music apps found"))
        }
    }

    /** Type a song or artist with the wheel, then pick which music app should play it. */
    private fun streamSearchPage() = Page("Search and Play", Kind.SEARCH) {
        val q = query.trim()
        if (q.isEmpty()) emptyList() else buildList {
            sApps.forEach { a -> add(Entry(a.label, sub = "\"$q\"", appPkg = a.pkg) { playFromSearch(a, q) }) }
        }
    }

    /** Pauses this app's own music, makes sure the wheel is watching the other app, and shows Now Playing. */
    private fun beforeStream() {
        withController { it.pause() }
        if (!streamMode) toggleStream()
        openNowPlaying()
    }

    private fun playFromSearch(a: StreamApp, q: String, prepare: Boolean = true) {
        if (prepare) beforeStream()
        if (monitor.playFromSearch(a.pkg, q)) return   // the app is running: its own session takes the command, no screen change
        try {
            ctx.startActivity(
                Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).setPackage(a.pkg)
                    .putExtra(android.app.SearchManager.QUERY, q)
                    .putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {   // the app has no search entry: just open it
            ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** Turns Streaming Mode on if needed, then opens the app so a song can be started there. */
    private fun openStreamApp(a: StreamApp) {
        if (!streamMode) {
            toggleStream()
            if (!monitor.hasAccess()) return   // the access screen is open now; pick the app again afterwards
        }
        ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    // navigation
    val stack = mutableStateListOf<Page>()
    var query by mutableStateOf("")
    val page: Page get() = stack.last()
    private val active: Page get() = page.overlay ?: page

    init {
        stack += menuPage()
        for ((k, v) in prefs.all) if (k.startsWith("r") && v is Int) k.drop(1).toLongOrNull()?.let { ratings[it] = v }
    }

    // ---------- permission / library ----------
    fun neededPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun refreshLibrary() {
        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        hasPermission = ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            songs = Library.load(ctx)
            byId = songs.associateBy { it.id }
        }
        if (controller != null) sync()
    }

    // ---------- controller ----------
    fun connect() {
        if (controller != null) return
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).buildAsync()
        f.addListener({
            val c = try { f.get() } catch (_: Exception) { return@addListener }
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = sync()
            })
            pending.forEach { it(c) }
            pending.clear()
            sync()
        }, MoreExecutors.directExecutor())
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else { pending += block; connect() }
    }

    fun sync() {
        val c = controller ?: return
        isPlaying = c.isPlaying
        cur = c.currentMediaItem?.mediaId?.toLongOrNull()?.let { byId[it] }
        queueIndex = c.currentMediaItemIndex
        queueSize = c.mediaItemCount
        durMs = c.duration.coerceAtLeast(0)
        posMs = c.currentPosition.coerceAtLeast(0)
        shuffleOn = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        volume = if (systemVolume) systemVol() else c.volume
    }

    private fun systemVol(): Float =
        audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    fun tick() {
        now = System.currentTimeMillis()
        controller?.let { posMs = it.currentPosition.coerceAtLeast(0); durMs = it.duration.coerceAtLeast(0) }
        if (streaming) { posMs = monitor.positionMs(); durMs = extShown?.durMs ?: 0; volume = systemVol() }
        else if (systemVolume) volume = systemVol()
        if (page.kind == Kind.NOWPLAYING && npMode != 0 && now - npTouched > 3000) npMode = 0
        val b = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (b != null) {
            val l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1); val s = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (l >= 0) battery = l * 100 / s
        }
    }

    fun release() { controller?.release(); controller = null; monitor.stop() }

    // ---------- playback actions ----------
    /** Plays [list] from [index], honoring the Shuffle setting (Off / Songs / Albums). */
    fun playQueue(list: List<Song>, index: Int, forceShuffle: Boolean = false) {
        if (list.isEmpty()) return
        var q = list
        var start = index.coerceIn(0, list.size - 1)
        val mode = if (forceShuffle && shuffleMode == 0) 1 else shuffleMode
        if (mode == 2) {
            val first = list[start].albumKey
            val groups = list.groupBy { it.albumKey }.toMutableMap()
            val head = groups.remove(first)!!
            q = head + groups.values.shuffled().flatten()
            start = head.indexOf(list[start])
        }
        withController { c ->
            c.shuffleModeEnabled = mode == 1
            c.setMediaItems(q.map { it.toItem() }, start, 0L)
            c.prepare(); c.play()
        }
        openNowPlaying()
    }

    fun shuffleAll() { if (songs.isNotEmpty()) playQueue(songs, songs.indices.random(), true) }

    fun togglePlay() { if (guideStep < 0) { if (streaming) monitor.toggle() else toggleNow() } }

    private fun toggleNow() = withController { c ->
        if (c.mediaItemCount == 0) {
            if (songs.isNotEmpty()) { c.setMediaItems(songs.map { it.toItem() }, 0, 0L); c.prepare(); c.play() }
        } else if (c.isPlaying) c.pause() else c.play()
    }

    fun seekBy(ms: Long) { if (guideStep >= 0) return; if (!coverStep(if (ms > 0) 1 else -1)) seekTrack(ms) }

    private fun seekTrack(ms: Long) {
        if (streaming) monitor.seekTo((monitor.positionMs() + ms).coerceIn(0, (extShown?.durMs ?: 0).coerceAtLeast(0))) else seekLocal(ms)
    }

    private fun seekLocal(ms: Long) = withController { c ->
        c.seekTo((c.currentPosition + ms).coerceIn(0, c.duration.coerceAtLeast(0)))
    }

    /** Long-press MENU: straight back to the main menu from anywhere. */
    fun goHome() {
        if (guideStep >= 0) { endGuide(); return }
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        stack.last().overlay = null
        npMode = 0
    }

    /** In Album Flow (list closed) the wheel's next / previous buttons move to the next / previous cover instead of changing track. */
    private fun coverStep(d: Int): Boolean {
        val p = page
        if (p.kind != Kind.COVERFLOW || p.overlay != null) return false
        p.sel = (p.sel + d).coerceIn(0, (p.albums.size - 1).coerceAtLeast(0))
        return true
    }

    fun next() { if (guideStep >= 0) { guideNext(); return }; if (!coverStep(1)) { if (streaming) monitor.next() else withController { it.seekToNextMediaItem() } } }
    fun prev() { if (guideStep >= 0) { guidePrev(); return }; if (!coverStep(-1)) { if (streaming) monitor.prev() else withController { c -> if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem() } } }

    fun cycleRepeat() = withController { c ->
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun chooseShuffle(v: Int) {
        npTouched = System.currentTimeMillis()
        shuffleMode = v.coerceIn(0, 2)
        prefs.edit().putInt("shuffle", shuffleMode).apply()
        withController { it.shuffleModeEnabled = shuffleMode == 1 }
    }

    fun cycleShuffle() {
        shuffleMode = (shuffleMode + 1) % 3
        prefs.edit().putInt("shuffle", shuffleMode).apply()
        withController { it.shuffleModeEnabled = shuffleMode == 1 }
    }

    fun rate(song: Song, stars: Int) {
        ratings[song.id] = stars
        prefs.edit().putInt("r${song.id}", stars).apply()
    }

    private fun changeVolume(d: Int) {
        if (systemVolume || streaming) {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val v = (audio.getStreamVolume(AudioManager.STREAM_MUSIC) + d).coerceIn(0, max)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
            volume = v.toFloat() / max
            volShownAt = System.currentTimeMillis()
        } else withController { c ->
            c.volume = (c.volume + d * 0.04f).coerceIn(0f, 1f); volume = c.volume; volShownAt = System.currentTimeMillis()
        }
    }

    // ---------- colors ----------
    fun getColor(t: Int) = when (t) { T_BODY -> bodyC; T_WHEEL -> wheelC; T_CENTER -> centerC; else -> textC }

    fun setColor(t: Int, c: Color) {
        val key = when (t) { T_BODY -> "cBody"; T_WHEEL -> "cWheel"; T_CENTER -> "cCenter"; else -> "cText" }
        when (t) { T_BODY -> bodyC = c; T_WHEEL -> wheelC = c; T_CENTER -> centerC = c; else -> textC = c }
        prefs.edit().putInt(key, c.toArgb()).apply()
    }

    fun copyDeviceToCenter() = setColor(T_CENTER, bodyC)

    fun applyPreset(p: Preset) { setColor(T_BODY, p.body); setColor(T_WHEEL, p.wheel); setColor(T_CENTER, p.center); setColor(T_TEXT, p.text) }

    fun applyHsv(p: Page) = setColor(p.target, Color.hsv(p.hsv[0], p.hsv[1], p.hsv[2]))

    private fun colorPickerPage(title: String, target: Int): Page {
        val p = Page(title, Kind.COLOR, target = target)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(getColor(target).toArgb(), hsv)
        p.hsv[0] = hsv[0]; p.hsv[1] = hsv[1]; p.hsv[2] = hsv[2]
        return p
    }

    private fun resetSettings() {
        val keep = prefs.all.filterKeys { it.startsWith("r") && it.drop(1).toLongOrNull() != null }
        val seen = prefs.getBoolean("guideSeen", false)
        val e = prefs.edit().clear()
        e.putBoolean("guideSeen", seen)
        keep.forEach { (k, v) -> if (v is Int) e.putInt(k, v) }
        e.apply()
        dark = false; wheelSize = 2; sens = 1; sounds = true; vibrate = true; shuffleMode = 0
        coverBig = false; touchScreen = true; systemVolume = false; split = true; immersive = false
        applyPreset(PRESETS[2])
        setColor(T_BODY, Color(0xFF4F0A1D)); setColor(T_CENTER, Color(0xFF4F0A1D))
        for (t in 0..2) { texture[t] = 0f }
        texStyle = 0
        shadow[0] = 0f; shadow[1] = 0.5f; shadow[2] = 0.35f
        withController { it.shuffleModeEnabled = false; it.repeatMode = Player.REPEAT_MODE_OFF }
        stickers.removeAll()
    }

    // ---------- navigation ----------
    fun push(p: Page) { stack += p }
    fun back(): Boolean {
        if (guideStep >= 0) { endGuide(); return true }
        if (page.overlay != null) { page.overlay = null; return true }
        if (page.kind == Kind.SEARCH && page.inResults) { page.inResults = false; return true }
        if (stack.size > 1) { stack.removeAt(stack.lastIndex); npMode = 0; return true }
        return false
    }
    private fun openNowPlaying() {
        if (stack.last().kind != Kind.NOWPLAYING) push(Page("Now Playing", Kind.NOWPLAYING))
    }

    fun onMenu() { if (guideStep >= 0) { if (guideStep > 0) guidePrev() else endGuide() } else back() }

    fun onSelect() {
        if (guideStep >= 0) { guideNext(); return }
        val p = active
        when (p.kind) {
            Kind.SEARCH -> if (p.inResults) p.items().getOrNull(p.sel)?.onSelect?.invoke() else {
                when (val l = LETTERS[p.sel2]) {
                    "⌫" -> query = query.dropLast(1)
                    "↵" -> if (p.items().isNotEmpty()) { p.inResults = true; p.sel = 0 }
                    else -> query += l.lowercase()
                }
                p.sel = 0
            }
            Kind.LIST -> p.items().getOrNull(p.sel)?.onSelect?.invoke()
            Kind.COVERFLOW -> p.albums.getOrNull(p.sel)?.let { openAlbumOverlay(p, it) }
            Kind.NOWPLAYING -> { npMode = (npMode + 1) % (if (streaming) 2 else 4); npTouched = System.currentTimeMillis() }
            Kind.COLOR -> p.sel = (p.sel + 1) % 3
            Kind.TEXT -> p.link?.let { openLink(it) }
            Kind.SLIDER -> {}
        }
    }

    fun openLink(url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun sorted(l: List<Song>) = l.sortedWith(compareBy({ it.track }, { it.title }))

    private fun openAlbumOverlay(cf: Page, a: Album) {
        val list = sorted(a.songs)
        cf.overlay = Page(a.name, note = a.artist) {
            list.mapIndexed { i, s -> Entry(s.title, fmt(s.durationMs), songId = s.id) { playQueue(list, i) } }
        }
    }

    fun onScroll(d: Int) {
        if (guideStep >= 0) return
        val p = active
        when (p.kind) {
            Kind.SEARCH -> if (p.inResults) p.sel = (p.sel + d).coerceIn(0, (p.items().size - 1).coerceAtLeast(0))
                else p.sel2 = (p.sel2 + d).coerceIn(0, LETTERS.lastIndex)
            Kind.LIST -> p.sel = (p.sel + d).coerceIn(0, (p.items().size - 1).coerceAtLeast(0))
            Kind.COVERFLOW -> p.sel = (p.sel + d).coerceIn(0, (p.albums.size - 1).coerceAtLeast(0))
            Kind.NOWPLAYING -> { npTouched = System.currentTimeMillis(); when (npMode) {
                0 -> changeVolume(d)
                1 -> if (streaming) { seekTrack(d * 4000L); tick() } else withController { c -> c.seekTo((c.currentPosition + d * 4000L).coerceIn(0, c.duration.coerceAtLeast(0))); tick() }
                2 -> chooseShuffle((shuffleMode + d).coerceIn(0, 2))
                else -> cur?.let { s -> rate(s, ((ratings[s.id] ?: 0) + d).coerceIn(0, 5)) }
            } }
            Kind.COLOR -> {
                val step = if (p.sel == 0) 6f else 0.04f
                p.hsv[p.sel] = if (p.sel == 0) ((p.hsv[0] + d * step) % 360f + 360f) % 360f else (p.hsv[p.sel] + d * step).coerceIn(0f, 1f)
                applyHsv(p)
            }
            Kind.SLIDER -> setFx(p.mode, p.target, getFx(p.mode, p.target) + d * 0.05f)
            Kind.TEXT -> p.sel = (p.sel + d).coerceIn(0, 8)   // scrolls long text pages (About)
        }
    }

    // ---------- pages ----------
    private fun songsPage(title: String, list: List<Song>) = Page(title) {
        list.mapIndexed { i, s -> Entry(s.title, sub = s.artist, songId = s.id) { playQueue(list, i) } }
    }

    private fun albumsOf(list: List<Song>): List<Album> =
        list.groupBy { it.albumKey }.values
            .map { g -> Album(g.first().album, g.map { it.artist }.distinct().take(3).joinToString("; "), g) }
            .sortedBy { it.name.lowercase() }

    private fun menuPage() = Page("ipAudiophile Stream", pane = Pane.AUTO) {
        buildList {
            if (!hasPermission) add(Entry("Allow audio access") { requestPermission() })
            add(Entry("Music", arrow = true) { push(musicPage()) })
            add(Entry("Podcasts", arrow = true) {
                val l = songs.filter { it.podcast }
                push(if (l.isEmpty()) emptyPage("Podcasts", "No Podcasts") else songsPage("Podcasts", l))
            })
            add(Entry("Streaming Apps", arrow = true) { push(streamingAppsPage()) })
            add(Entry("Settings", arrow = true, icon = Icons.Filled.PhoneAndroid, logo = true, paneTitle = "ipAudiophile Stream", note = "${songs.size} Songs") { push(settingsPage()) })
            add(Entry("Shuffle Songs") { shuffleAll() })
            add(Entry("Now Playing") { openNowPlaying() })
        }
    }

    private fun emptyPage(title: String, msg: String) = Page(title, pane = Pane.AUTO) {
        listOf(Entry(title, icon = Icons.Filled.MusicNote, note = msg, paneTitle = ""))
    }

    private fun musicPage() = Page("Music", pane = Pane.AUTO) {
        val comps = albumsOf(songs).filter { a -> a.songs.map { it.artist }.distinct().size >= 3 }
        val composers = songs.filter { it.composer.isNotEmpty() }.groupBy { it.composer }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
        val books = songs.filter { it.audiobook }
        listOf(
            Entry("Album Flow", arrow = true) { push(Page("Album Flow", Kind.COVERFLOW, albums = albumsOf(songs))) },
            Entry("Playlists", arrow = true) { push(playlistsPage()) },
            Entry("Artists", arrow = true) {
                val g = songs.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
                push(Page("Artists", pane = Pane.AUTO) { g.map { (a, l) -> Entry(a, arrow = true, thumb = l.first()) { push(songsPage(a, l)) } } })
            },
            Entry("Albums", arrow = true) {
                val al = albumsOf(songs)
                push(Page("Albums") {
                    listOf(Entry("All Songs", sub = "${songs.size} Songs", arrow = true, noteThumb = true) { push(songsPage("Songs", songs)) }) +
                        al.map { a -> Entry(a.name, sub = a.artist, arrow = true, thumb = a.cover) { push(songsPage(a.name, sorted(a.songs))) } }
                })
            },
            if (comps.isEmpty()) Entry("Compilations", arrow = true, icon = Icons.Filled.MusicNote, note = "No Compilations", paneTitle = "") { push(emptyPage("Compilations", "No Compilations")) }
            else Entry("Compilations", arrow = true) {
                push(Page("Compilations") { comps.map { a -> Entry(a.name, sub = a.artist, arrow = true, thumb = a.cover) { push(songsPage(a.name, sorted(a.songs))) } } })
            },
            Entry("Songs", arrow = true) { push(songsPage("Songs", songs)) },
            Entry("Genres", arrow = true) {
                val g = songs.groupBy { it.genre }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
                push(Page("Genres") { g.map { (n, l) -> Entry(n, arrow = true, thumb = l.first()) { push(songsPage(n, l)) } } })
            },
            if (composers.isEmpty()) Entry("Composers", arrow = true, icon = Icons.Filled.MusicNote, note = "No Composers", paneTitle = "") { push(emptyPage("Composers", "No Composers")) }
            else Entry("Composers", arrow = true) {
                push(Page("Composers") { composers.map { (n, l) -> Entry(n, arrow = true) { push(songsPage(n, l)) } } })
            },
            if (books.isEmpty()) Entry("Audiobooks", arrow = true, icon = Icons.Filled.MusicNote, note = "No Audiobooks", paneTitle = "") { push(emptyPage("Audiobooks", "No Audiobooks")) }
            else Entry("Audiobooks", arrow = true) { push(songsPage("Audiobooks", books)) },
            Entry("Search", arrow = true) { query = ""; push(searchPage()) },
        )
    }

    private fun playlistsPage(): Page {
        val lists = Library.loadPlaylists(ctx).mapNotNull { (name, ids) ->
            val l = ids.mapNotNull { byId[it] }
            if (l.isEmpty()) null else name to l
        }
        return Page("Playlists") {
            if (lists.isEmpty()) listOf(Entry("No playlists"))
            else lists.map { (n, l) -> Entry(n, "${l.size}", arrow = true) { push(songsPage(n, l)) } }
        }
    }

    private fun searchPage() = Page("Search", Kind.SEARCH) {
        val q = query.trim().lowercase()
        val res = if (q.isEmpty()) emptyList()
        else songs.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q) }
        res.mapIndexed { i, s -> Entry(s.title, sub = s.artist, songId = s.id) { playQueue(res, i) } }
    }

    private fun onOff(b: Boolean) = if (b) "On" else "Off"
    private fun save(k: String, v: Boolean) = prefs.edit().putBoolean(k, v).apply()

    private fun settingsPage() = Page("Settings", pane = Pane.AUTO, dividers = true) {
        listOf(
            Entry("About", arrow = true, icon = Icons.Filled.Info, note = "${songs.size} Songs") { push(aboutPage()) },
            Entry("Open-source Licences", arrow = true, icon = Icons.Filled.Info) { push(licencesPage()) },
            Entry("Shuffle", listOf("Off", "Songs", "Albums")[shuffleMode], icon = Icons.Filled.Shuffle, note = "${songs.size} Songs") { cycleShuffle() },
            Entry("Repeat", when (repeatMode) { Player.REPEAT_MODE_ALL -> "All"; Player.REPEAT_MODE_ONE -> "One"; else -> "Off" }, icon = Icons.Filled.Repeat) { cycleRepeat() },
            Entry("Theme", if (dark) "Dark" else "Light", icon = Icons.Filled.DarkMode) { dark = !dark; save("dark", dark) },
            Entry("Device Color", arrow = true, dot = bodyC, shape = 1, icon = Icons.Filled.Palette) { push(colorPickerPage("Device Color", T_BODY)) },
            Entry("Wheel Color", arrow = true, dot = wheelC, shape = 2, icon = Icons.Filled.Circle) { push(colorPickerPage("Wheel Color", T_WHEEL)) },
            Entry("Center Button Color", arrow = true, dot = centerC, shape = 3, icon = Icons.Filled.Circle) { push(colorPickerPage("Center Button", T_CENTER)) },
            Entry("Button Text Color", arrow = true, dot = textC, shape = 4, icon = Icons.Filled.Palette) { push(colorPickerPage("Button Text", T_TEXT)) },
            Entry("Color Presets", arrow = true, icon = Icons.Filled.Palette) { push(presetPage()) },
            Entry("Texture", arrow = true, icon = Icons.Filled.Texture, note = "Metallic look") { push(fxPage(0)) },
            Entry("Shadow", arrow = true, icon = Icons.Filled.BlurOn, note = "Device and buttons") { push(fxPage(1)) },
            Entry("Stickers", arrow = true, icon = Icons.Filled.EmojiEmotions, note = "Decorate the device") { push(stickersPage()) },
            Entry("Wheel Size", WHEEL_SIZES[wheelSize].first, icon = Icons.Filled.Album) {
                wheelSize = (wheelSize + 1) % WHEEL_SIZES.size; prefs.edit().putInt("wsize", wheelSize).apply()
            },
            Entry("Wheel Sensitivity", listOf("Low", "Medium", "High")[sens], icon = Icons.Filled.Tune) {
                sens = (sens + 1) % 3; prefs.edit().putInt("sens", sens).apply()
            },
            Entry("Touch Screen Enabled", onOff(touchScreen), icon = Icons.Filled.TouchApp) { touchScreen = !touchScreen; save("touch", touchScreen) },
            Entry("Vibrate", onOff(vibrate), icon = Icons.Filled.Vibration) { vibrate = !vibrate; save("vibrate", vibrate) },
            Entry("Wheel Sounds", onOff(sounds), icon = Icons.Filled.MusicNote) { sounds = !sounds; save("sounds", sounds) },
            Entry("Streaming Mode", if (!streamMode) "Off" else if (monitor.hasAccess()) "On" else "Allow access", icon = Icons.Filled.Cast,
                note = "Show and control music from other apps") { toggleStream() },
            Entry("Volume Mode", if (systemVolume) "System" else "App", icon = Icons.Filled.VolumeUp) { systemVolume = !systemVolume; save("sysVol", systemVolume); sync() },
            Entry("How to Use", arrow = true, icon = Icons.Filled.School, note = "Quick guide") { startGuide() },
            Entry("Library Settings", arrow = true, icon = Icons.Filled.Refresh) { push(libraryPage()) },
            Entry("Reset Settings", icon = Icons.Filled.RestartAlt) { resetSettings() },
        )
    }

    /** The only place stickers can be added, moved or removed. Dragging works on the device body while this screen is open. */
    private fun stickersPage() = Page("Stickers", pane = Pane.AUTO, mode = STICKER_PAGE, dividers = true) {
        listOf(
            Entry("Move stickers", icon = Icons.Filled.EmojiEmotions, paneTitle = "", note = "Tap a sticker on the device, then drag it. Pinch to resize, twist two fingers to rotate. Stickers cannot go on the screen."),
            Entry("Add image from phone", icon = Icons.Filled.AddPhotoAlternate, paneTitle = "", note = "Pick a PNG or any picture from your phone") { pickImage() },
            Entry("Add sticker", arrow = true, icon = Icons.Filled.EmojiEmotions, paneTitle = "", note = "Built-in stickers") { push(builtInStickersPage()) },
            Entry("Bigger", icon = Icons.Filled.Add, paneTitle = "", note = "Make the selected sticker bigger") { stickers.resizeSel(1.15f) },
            Entry("Smaller", icon = Icons.Filled.Remove, paneTitle = "", note = "Make the selected sticker smaller") { stickers.resizeSel(0.87f) },
            Entry("Rotate left", icon = Icons.Filled.RotateLeft, paneTitle = "", note = "Turn the selected sticker 15 degrees left") { stickers.rotateSel(-15f) },
            Entry("Rotate right", icon = Icons.Filled.RotateRight, paneTitle = "", note = "Turn the selected sticker 15 degrees right") { stickers.rotateSel(15f) },
            Entry("Color", icon = Icons.Filled.Palette, paneTitle = "", note = "Change the color of the selected built-in sticker") { stickers.recolorSel() },
            Entry("Remove selected", icon = Icons.Filled.Delete, paneTitle = "", note = "Delete the selected sticker") { stickers.removeSel() },
            Entry("Remove all", icon = Icons.Filled.DeleteSweep, paneTitle = "", note = "Delete every sticker") { stickers.removeAll() },
        )
    }

    private fun builtInStickersPage() = Page("Add sticker") {
        BUILTIN_STICKERS.map { (name, _) -> Entry(name) { stickers.addBuiltIn(name); back() } }
    }

    private fun libraryPage() = Page("Library Settings", pane = Pane.AUTO) {
        listOf(Entry("Refresh Library", icon = Icons.Filled.Refresh, note = "${songs.size} Songs") { refreshLibrary() })
    }

    private fun licencesPage() = Page("Open-source Licences", Kind.TEXT, lines = listOf(
        "Jetpack Compose" to "Apache 2.0",
        "Material 3 and icons" to "Apache 2.0",
        "AndroidX Media3" to "Apache 2.0",
        "AndroidX Core, Activity" to "Apache 2.0",
        "Kotlin and coroutines" to "Apache 2.0",
        "Arimo font" to "Apache 2.0",
    ), note = "Apache License 2.0: apache.org/licenses/LICENSE-2.0")

    private fun aboutPage() = Page("About", Kind.TEXT, lines = listOf(
        "Songs" to "${songs.size}",
        "Artists" to "${songs.map { it.artist }.distinct().size}",
        "Albums" to "${songs.map { it.albumKey }.distinct().size}",
        "Version" to "1.1.0",
        "Developed by" to "Anmol Titoriya",
        "UX/UI by" to "Shivangi Rawat",
    ), links = listOf(
        "Send feedback or ideas" to "mailto:support@ipaudiophile.in?subject=ipAudiophile%20Stream%20feedback",
        "Buy me a coffee (optional)" to "https://buymeacoffee.com/anmoltitoriya",
        "Privacy policy" to "https://ipaudiophile.in/stream/privacy",
        "Terms of use" to "https://ipaudiophile.in/stream/terms",
    ), note = "ipAudiophile Stream")

    private fun pct(v: Float) = "${(v * 100).toInt()}%"

    private fun fxPage(mode: Int): Page {
        val name = if (mode == 0) "Texture" else "Shadow"
        val parts = listOf("Device", "Button", "Center Button")
        return Page(name, pane = Pane.AUTO) {
            val rows = parts.mapIndexed { t, label ->
                Entry(label, pct(getFx(mode, t)), arrow = true, icon = if (mode == 0) Icons.Filled.Texture else Icons.Filled.BlurOn,
                    note = "$label $name ${pct(getFx(mode, t))}") { push(Page("$label $name", Kind.SLIDER, target = t, mode = mode)) }
            }
            if (mode != 0) rows
            else listOf(Entry("Style", Textures.NAMES[texStyle], icon = Icons.Filled.Texture, note = "Tap to change the texture style") { nextTexture() }) + rows
        }
    }

    /** Cycles the texture style. If every texture is still switched off, turns them on so the change is visible. */
    private fun nextTexture() {
        texStyle = (texStyle + 1) % Textures.NAMES.size
        prefs.edit().putInt("texStyle", texStyle).apply()
        if (texture.all { it == 0f }) for (t in 0..2) setFx(0, t, 0.6f)
    }

    private fun presetPage() = Page("Color Presets", pane = Pane.AUTO) {
        PRESETS.map { p -> Entry(p.name, dot = p.body, icon = Icons.Filled.Palette) { applyPreset(p); back() } }
    }
}
