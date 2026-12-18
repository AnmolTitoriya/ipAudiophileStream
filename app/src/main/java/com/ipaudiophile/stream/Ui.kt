package com.ipaudiophile.stream

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

val PodFont = FontFamily(
    Font(R.font.arimo_regular, FontWeight.Normal),
    Font(R.font.arimo_medium, FontWeight.Medium),
    Font(R.font.arimo_bold, FontWeight.Bold),
)

class ScreenTheme(val dark: Boolean) {
    val bg = if (dark) Color(0xFF14171C) else Color.White
    val text = if (dark) Color(0xFFF2F4F7) else Color(0xFF111111)
    val sub = if (dark) Color(0xFF9AA3B0) else Color(0xFF5B5B60)
    val barTop = if (dark) Color(0xFF3B3F46) else Color(0xFFF1F1F1)
    val barBottom = if (dark) Color(0xFF1B1D21) else Color(0xFFB2B2B2)
    val barText = if (dark) Color.White else Color.Black
    val hiTop = Color(0xFF3FADE9)
    val hiBottom = Color(0xFF1B84D4)
    val track = if (dark) Color(0xFF2A2E35) else Color(0xFFE3E5E8)
    val pane = Brush.verticalGradient(listOf(Color(0xFF8E959F), Color(0xFF4C535C)))

    // Album Flow stage: white wall fading into a glossy blue-grey floor (as on the real device)
    val stage = if (dark) Brush.verticalGradient(0f to Color(0xFF0B0D10), 0.55f to Color(0xFF14181D), 1f to Color(0xFF2A3440))
    else Brush.verticalGradient(0f to Color.White, 0.50f to Color(0xFFF4F7FA), 0.68f to Color(0xFFDCE6EE), 1f to Color(0xFFB6C8D6))
}

/** Metallic texture and edge shadow of the device body (both user-adjustable, both off/low by default). */
private fun Modifier.deviceFx(s: PodState): Modifier = drawBehind {
    val tex = s.texture[0]
    val sh = s.shadow[0]
    if (tex > 0f) {
        drawRect(Textures.brush(s.texStyle), alpha = tex)
        if (s.texStyle == 0) drawRect(Metal.diagonal(size.width, size.height), alpha = tex)
    }
    if (sh > 0f) {
        drawRect(
            Brush.radialGradient(
                0f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f * sh),
                center = center, radius = max(size.width, size.height) * 0.75f
            )
        )
    }
}

@Composable
fun PodApp(s: PodState) {
    val view = LocalView.current
    LaunchedEffect(Unit) { while (true) { s.tick(); delay(400) } }
    // hold the right / left side of the wheel: fast-forward / rewind, speeding up the longer it is held
    LaunchedEffect(s.holdSeek) {
        if (s.holdSeek != 0) {
            var n = 0
            while (true) {
                s.seekBy(s.holdSeek * (if (n > 20) 15000L else if (n > 8) 8000L else 3000L))
                delay(180); n++
            }
        }
    }
    LaunchedEffect(s.immersive) {
        val w = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(w, view)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (s.immersive) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
    }
    // the device body is phone-shaped: on a wide display (tablet, landscape, desktop windows) it stays a centred column
    // instead of stretching, which would push the wheel off the bottom. Phones are narrower than the cap, so nothing changes there.
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(s.bodyC, darken(s.bodyC, 0.55f))))
            .deviceFx(s),
        contentAlignment = Alignment.TopCenter
    ) {
        val deviceW = minOf(maxWidth, maxHeight * 0.62f)
        BoxWithConstraints(
            Modifier.fillMaxHeight().width(deviceW)
                .statusBarsPadding().navigationBarsPadding().padding(start = 19.dp, end = 19.dp, top = 2.dp, bottom = 12.dp)
        ) {
            val screenH = maxWidth / 1.315f
            val wheel = minOf(maxWidth * WHEEL_SIZES[s.wheelSize].second, maxHeight - screenH - 24.dp).coerceAtLeast(140.dp)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                PodScreen(s, Modifier.fillMaxWidth().height(screenH))
                Spacer(Modifier.weight(1f))
                ClickWheel(s, Modifier.size(wheel))
                Spacer(Modifier.weight(0.57f))
            }
        }
        // stickers: drawn last, so they sit on top of the device, its texture and shadow, the wheel and the buttons (never on the screen)
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val screenBottom = topInset + 2.dp + (deviceW - 38.dp) / 1.315f + 6.dp
        StickerLayer(s.stickers, s.editingStickers, screenBottom, Modifier.align(Alignment.TopCenter).fillMaxHeight().width(deviceW))
    }
}

/** Measured from the reference at 20 fps: the new image pushes the old one out, fastest at the start and slowing
 *  to a stop in ~0.45 s (about 22% done after 50 ms, 56% after 150 ms, 83% after 300 ms) - a quadratic ease-out. */
private val PodEase = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private class PageKey(val page: Page, val depth: Int)

@Composable
fun PodScreen(s: PodState, modifier: Modifier) {
    val th = ScreenTheme(s.dark)
    val p = s.page
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .padding(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(th.bg)
    ) {
        ProvideTextStyle(TextStyle(fontFamily = PodFont)) {
            // Opening or leaving a page dissolves the whole screen (header and all) into the next one.
            AnimatedContent(
                targetState = PageKey(p, s.stack.size),
                contentKey = { it.page },
                modifier = Modifier.fillMaxSize().clipToBounds(),
                transitionSpec = {
                    // pages dissolve too: the new page fades in over the old one (works the same going forward or back)
                    (fadeIn(tween(PAGE_FADE_MS, easing = LinearEasing)) togetherWith ExitTransition.None).apply { targetContentZIndex = 1f }
                },
                label = "page"
            ) { key ->
                val pg = key.page
                // on split-screen pages the header only spans the list half; the right pane runs full height
                val splitPage = pg.kind == Kind.LIST && pg.pane == Pane.AUTO && s.split
                Column(Modifier.fillMaxSize().background(th.bg)) {
                    if (!splitPage) StatusBar(s, th, pg.title)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (pg.kind) {
                            Kind.LIST -> ListPane(s, pg, th)
                            Kind.SEARCH -> SearchPane(s, pg, th)
                            Kind.COVERFLOW -> CoverFlow(s, pg, th)
                            Kind.NOWPLAYING -> NowPlaying(s, th)
                            Kind.TEXT -> TextPage(s, pg, th)
                            Kind.COLOR -> ColorPicker(s, pg, th)
                            Kind.SLIDER -> FxSlider(s, pg, th)
                        }
                    }
                }
            }
        }
        if (s.guideStep >= 0) ProvideTextStyle(TextStyle(fontFamily = PodFont)) { GuideOverlay(s, th) }
        if (!s.touchScreen) {
            Box(Modifier.matchParentSize().pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
            })
        }
    }
}

@Composable
fun StatusBar(s: PodState, th: ScreenTheme, title: String) {
    val iconBrush = Brush.verticalGradient(listOf(Color(0xFF5CCBF7), Color(0xFF1B8BD2)))
    val line = if (th.dark) Color(0xFF0C0D0F) else Color(0xFF6E6E6E)
    Row(
        Modifier.fillMaxWidth().height(29.dp)
            .background(Brush.verticalGradient(listOf(th.barTop, th.barBottom)))
            .drawBehind { drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = th.barText, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        // play / pause indicator: glossy blue, like the real header
        Canvas(Modifier.size(width = 14.dp, height = 16.dp)) {
            if (s.isPlaying) {
                drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, iconBrush)
            } else {
                val bw = size.width * 0.34f
                drawRoundRect(iconBrush, Offset(0f, 0f), Size(bw, size.height), androidx.compose.ui.geometry.CornerRadius(1.5f))
                drawRoundRect(iconBrush, Offset(size.width - bw, 0f), Size(bw, size.height), androidx.compose.ui.geometry.CornerRadius(1.5f))
            }
        }
        Spacer(Modifier.width(9.dp))
        // battery: pale body, green gradient charge, small nub
        Canvas(Modifier.size(width = 24.dp, height = 12.dp)) {
            val st = 1.2.dp.toPx()
            val bodyW = size.width - 2.5.dp.toPx()
            val outline = if (th.dark) Color(0xFF9AA3AD) else Color(0xFF6F7B86)
            drawRoundRect(if (th.dark) Color(0xFF3A4048) else Color(0xFFC9D0D6), Offset(st, st), Size(bodyW - 2 * st, size.height - 2 * st), androidx.compose.ui.geometry.CornerRadius(1.5f))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFA6DB7C), Color(0xFF4FAF2F))),
                Offset(st, st), Size((bodyW - 2 * st) * s.battery.coerceIn(0, 100) / 100f, size.height - 2 * st), androidx.compose.ui.geometry.CornerRadius(1.5f)
            )
            drawRoundRect(outline, Offset(st / 2, st / 2), Size(bodyW - st, size.height - st), androidx.compose.ui.geometry.CornerRadius(2.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(st))
            drawRoundRect(outline, Offset(bodyW, size.height * 0.3f), Size(2.dp.toPx(), size.height * 0.4f), androidx.compose.ui.geometry.CornerRadius(1f))
        }
    }
}

// ---------------------------------------------------------------- lists + split-screen pane

private class PaneSpec(val key: String, val entry: Entry?)

@Composable
fun ListPane(s: PodState, p: Page, th: ScreenTheme) {
    val items = p.items()
    val showPane = p.pane == Pane.AUTO && s.split
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(if (showPane) 0.5f else 1f).fillMaxHeight()) {
            if (showPane) StatusBar(s, th, p.title)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (items.isEmpty()) Empty(s, th) else EntryList(p, items, th, playingId = s.cur?.id)
            }
        }
        if (showPane) {
            // the pane keeps showing the previous item while the wheel is moving and only follows once it rests
            var shown by remember(p) { mutableIntStateOf(p.sel) }
            LaunchedEffect(p.sel) { delay(550); shown = p.sel }
            val e = items.getOrNull(shown.coerceAtMost(max(0, items.size - 1)))
            val hasInfo = e != null && (e.icon != null || e.dot != null || e.logo)
            val spec = PaneSpec(if (hasInfo) "info:" + e!!.label else "art", e)
            AnimatedContent(
                targetState = spec,
                contentKey = { it.key },
                modifier = Modifier.weight(0.5f).fillMaxHeight().clipToBounds(),
                transitionSpec = {
                    // same dissolve as the art slideshow: the new pane fades in over the old one
                    (fadeIn(tween(ART_FADE_MS, easing = LinearEasing)) togetherWith ExitTransition.None).apply { targetContentZIndex = 1f }
                },
                label = "pane"
            ) { sp ->
                if (sp.key == "art") ArtPane(s, th) else InfoPane(sp.entry!!, th)
            }
        }
    }
}

/**
 * Right-hand art, measured from the reference clip:
 *  - the cover is enlarged (~1.35x the pane height) and drifts in a straight line, in a random direction for
 *    each cover (up, down, left, right, diagonals or a slow zoom), the whole time it is shown;
 *  - every ~6 s the next cover dissolves in over the old one (~0.65 s, linear, no dip in brightness) while both keep drifting.
 * The next cover is loaded before the dissolve starts, so there is never a blank frame.
 */
private class ArtFrame(val song: Song?, val art: ImageBitmap?)

private const val ART_HOLD_MS = 6000L
private const val ART_FADE_MS = 650
private const val ART_PAN_MS = 6650
private const val PAGE_FADE_MS = 350

@Composable
fun ArtPane(s: PodState, th: ScreenTheme) {
    val ctx = LocalContext.current
    val pool = remember(s.songs) { s.songs.distinctBy { it.albumKey }.shuffled() }
    var frame by remember(pool) { mutableStateOf(ArtFrame(pool.firstOrNull(), null)) }
    LaunchedEffect(pool) {
        var i = 0
        pool.firstOrNull()?.let { frame = ArtFrame(it, Art.load(ctx, it)) }
        while (pool.size > 1) {
            delay(ART_HOLD_MS)
            i = (i + 1) % pool.size
            val next = pool[i]
            frame = ArtFrame(next, Art.load(ctx, next))   // load first, then dissolve
        }
    }
    AnimatedContent(
        targetState = frame,
        contentKey = { it.song?.albumKey },
        modifier = Modifier.fillMaxSize().background(th.pane).clipToBounds(),
        transitionSpec = {
            // the new cover fades in ON TOP of the old one, which stays fully opaque underneath (pure dissolve)
            (fadeIn(tween(ART_FADE_MS, easing = LinearEasing)) togetherWith ExitTransition.None).apply { targetContentZIndex = 1f }
        },
        label = "art"
    ) { f ->
        if (f.art != null) PanningArt(f.art) else NoteTile(Modifier.fillMaxSize())
    }
}

@Composable
private fun PanningArt(art: ImageBitmap) {
    val t = remember(art) { Animatable(0f) }
    LaunchedEffect(art) { t.animateTo(1f, tween(ART_PAN_MS, easing = LinearEasing)) }
    // every cover picks its own drift: one of 8 directions or a slow zoom-in
    val move = remember(art) { DRIFTS.random() }
    Canvas(Modifier.fillMaxSize().clipToBounds()) {
        val w = size.width; val h = size.height
        val bw = art.width.toFloat(); val bh = art.height.toFloat()
        val p = t.value
        val zoom = if (move.zoom) 1f + 0.10f * p else 1f
        // enlarge so the picture is ~1.35x the pane height (and always wider than the pane)
        val sc = max(1.35f * h / bh, 1.3f * w / bw) * zoom
        val dw = bw * sc; val dh = bh * sc
        val oy = -(dh - h) * (if (move.dy > 0) p else if (move.dy < 0) 1f - p else 0.5f)
        val ox = (w - dw) / 2f + move.dx * (p - 0.5f) * 0.30f * w
        drawImage(
            art, srcOffset = IntOffset.Zero, srcSize = IntSize(art.width, art.height),
            dstOffset = IntOffset(ox.toInt(), oy.toInt()), dstSize = IntSize(dw.toInt(), dh.toInt()),
            filterQuality = FilterQuality.Medium
        )
    }
}

private class Drift(val dx: Float, val dy: Float, val zoom: Boolean = false)

private val DRIFTS = listOf(
    Drift(0f, 1f), Drift(0f, -1f), Drift(1f, 0f), Drift(-1f, 0f),
    Drift(1f, 1f), Drift(-1f, 1f), Drift(1f, -1f), Drift(-1f, -1f),
    Drift(0f, 0f, zoom = true),
)

@Composable
fun InfoPane(e: Entry, th: ScreenTheme) {
    val title = e.paneTitle ?: e.label
    Column(Modifier.fillMaxSize().background(th.pane).padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2)
        Spacer(Modifier.weight(1f))
        if (e.dot != null) when (e.shape) {
            // the real shape of the part, in its current colour
            1 -> Box(Modifier.size(width = 52.dp, height = 88.dp).clip(RoundedCornerShape(12.dp)).background(e.dot).border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp))) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 7.dp).size(width = 38.dp, height = 24.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.85f)))
            }
            2 -> Box(Modifier.size(74.dp).clip(CircleShape).background(e.dot).border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(th.pane).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
            }
            3 -> Box(Modifier.size(44.dp).clip(CircleShape).background(e.dot).border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape))
            4 -> Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF121214)).border(2.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text("MENU", color = e.dot, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            else -> Box(Modifier.size(58.dp).clip(CircleShape).background(e.dot).border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape))
        }
        else if (e.logo) IpLogo(Modifier.size(78.dp))
        else if (e.icon != null) Icon(e.icon, null, tint = Color.White, modifier = Modifier.size(64.dp))
        Spacer(Modifier.weight(1f))
        val note = e.note.ifEmpty { e.right }
        Text(note, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun Empty(s: PodState, th: ScreenTheme) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Text(
            if (s.hasPermission) "No music found" else "Allow audio access to see your songs",
            color = th.sub, fontSize = 14.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EntryList(p: Page, items: List<Entry>, th: ScreenTheme, selected: Int = p.sel, playingId: Long? = null, onTap: (Int) -> Unit = { i -> if (p.sel == i) items[i].onSelect() else p.sel = i }) {
    val st = rememberLazyListState()
    LaunchedEffect(selected, items.size) {
        if (selected < 0) return@LaunchedEffect
        val vis = st.layoutInfo.visibleItemsInfo
        if (vis.isEmpty()) { st.scrollToItem(selected); return@LaunchedEffect }
        val first = vis.first().index
        val last = vis.last().index
        if (selected < first) st.animateScrollToItem(selected)
        else if (selected >= last) st.animateScrollToItem(max(0, selected - (last - first) + 1))
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), state = st) {
        itemsIndexed(items) { i, e ->
            val on = i == selected
            val fg = if (on) Color.White else th.text
            val fg2 = if (on) Color.White.copy(alpha = 0.9f) else th.sub
            // thin separator under rows that carry a second line or a value (tracks, albums, settings data)
            val divider = th.sub.copy(alpha = if (th.dark) 0.35f else 0.28f)
            val hasDivider = !on && (e.sub != null || e.right.isNotEmpty() || p.dividers)
            val hasThumb = e.thumb != null || e.noteThumb
            Row(
                Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { onTap(i) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // album thumbnail sits in its own column, outside the blue highlight 
                if (hasThumb) Box(Modifier.size(54.dp).background(th.bg)) {
                    if (e.noteThumb) Icon(Icons.Filled.MusicNote, null, tint = Color(0xFF2D9CDB), modifier = Modifier.size(40.dp).align(Alignment.Center))
                    else CoverArt(e.thumb, Modifier.fillMaxSize())
                }
                Row(
                    Modifier.weight(1f).then(if (hasThumb) Modifier.height(54.dp) else Modifier)
                        .then(if (on) Modifier.background(Brush.verticalGradient(listOf(th.hiTop, th.hiBottom))) else Modifier)
                        .drawBehind { if (hasDivider) drawRect(divider, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }
                        .padding(horizontal = 10.dp, vertical = if (e.sub != null) 5.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(e.label, color = fg, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        if (e.sub != null) Text(e.sub, color = fg2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (e.right.isNotEmpty()) Text(e.right, color = fg2, fontSize = 14.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                    // the music app's own logo (Spotify, YouTube Music, Amazon Music...) on the Streaming Apps list
                    e.appPkg?.let { pk -> rememberAppIcon(pk)?.let { Image(it, null, Modifier.padding(start = 8.dp).size(22.dp).clip(RoundedCornerShape(5.dp))) } }
                    // small speaker on the song that is playing now
                    if (playingId != null && e.songId == playingId) Icon(Icons.Filled.VolumeUp, null, tint = fg, modifier = Modifier.padding(start = 6.dp).size(15.dp))
                    // the > only shows on the highlighted row, and only if it opens a submenu
                    // drawn at a fixed size and slot (reserved on every submenu row) so the row never grows or the text reflows
                    if (e.arrow) Canvas(Modifier.padding(start = 8.dp).size(width = 8.dp, height = 14.dp)) {
                        if (on) {
                            val w = 2.4.dp.toPx()
                            drawPath(
                                Path().apply { moveTo(w / 2, w / 2); lineTo(size.width - w / 2, size.height / 2); lineTo(w / 2, size.height - w / 2) },
                                fg, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        }
    }
    // thin scrollbar on the right edge, shown when the list is longer than the screen
    val info = st.layoutInfo
    val total = items.size
    val visible = info.visibleItemsInfo.size
    if (total > 0 && visible in 1 until total) {
        Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(5.dp).padding(vertical = 2.dp)) {
            val frac = (visible.toFloat() / total).coerceIn(0.06f, 1f)
            val top = (st.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1)).coerceIn(0f, 1f) * (1f - frac) * size.height
            drawRoundRect(Color(0xFF7A828C).copy(alpha = 0.75f), Offset(0f, top), Size(size.width, frac * size.height), androidx.compose.ui.geometry.CornerRadius(size.width / 2))
        }
    }
    }
}

// ---------------------------------------------------------------- search (wheel-style letter strip)

@Composable
fun SearchPane(s: PodState, p: Page, th: ScreenTheme) {
    val items = p.items()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null, tint = th.hiBottom, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Search", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (s.query.isBlank()) "Type with the wheel" else if (items.isEmpty()) "No Search Results" else "${items.size} results",
                    color = th.sub, fontSize = 11.sp
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (items.isNotEmpty()) EntryList(p, items, th, selected = if (p.inResults) p.sel else -1, playingId = s.cur?.id) { i -> p.inResults = true; if (p.sel == i) items[i].onSelect() else p.sel = i }
        }
        Row(Modifier.fillMaxWidth().background(th.track).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(78.dp).height(24.dp).background(th.bg).border(1.dp, th.sub.copy(alpha = 0.5f)).padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) { Text(s.query, color = th.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Clip) }
            Spacer(Modifier.width(6.dp))
            val st = rememberLazyListState()
            LaunchedEffect(p.sel2) { st.animateScrollToItem(max(0, p.sel2 - 3)) }
            LazyRow(Modifier.weight(1f), state = st) {
                itemsIndexed(LETTERS) { i, l ->
                    val on = i == p.sel2 && !p.inResults
                    Box(
                        Modifier.size(width = 22.dp, height = 24.dp)
                            .then(if (on) Modifier.background(Brush.verticalGradient(listOf(th.hiTop, th.hiBottom))) else Modifier)
                            .clickable(remember { MutableInteractionSource() }, null) { p.inResults = false; p.sel2 = i; s.onSelect() },
                        contentAlignment = Alignment.Center
                    ) { Text(l, color = if (on) Color.White else th.text, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- album flow

/** The steel-blue tile with a white music note, used when a song has no embedded artwork. */
@Composable
fun NoteTile(modifier: Modifier) {
    BoxWithConstraints(
        modifier.background(Brush.verticalGradient(listOf(Color(0xFF9DB4C9), Color(0xFF5F7C99)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.95f), modifier = Modifier.size(minOf(maxWidth, maxHeight) * 0.62f))
    }
}

@Composable
fun CoverArt(song: Song?, modifier: Modifier) {
    val art = rememberArt(song)
    if (art != null) Image(art, null, modifier, contentScale = ContentScale.Crop)
    else NoteTile(modifier)
}

// ---------------------------------------------------------------- now playing

fun fmt(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(t / 60, t % 60)
}

@Composable
fun NowPlaying(s: PodState, th: ScreenTheme) {
    val ext = s.extShown
    val song = if (ext != null) null else s.cur
    if (song == null && ext == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nothing playing", color = th.sub, fontSize = 15.sp)
                if (s.streamMode) Text("Play a song in another music app", color = th.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        return
    }
    val title = ext?.title ?: song?.title.orEmpty()
    val artist = ext?.artist ?: song?.artist.orEmpty()
    val album = ext?.album ?: song?.album.orEmpty()
    // side: the exact square the reflection must fill. Streamed covers come in any pixel size, so they are pinned to it (local art is already about 480 px).
    val art: @Composable (Modifier, Dp?) -> Unit = { m, side ->
        if (ext == null) CoverArt(song, if (side != null) m.requiredSize(side) else m)
        else if (ext.art != null) Image(ext.art, null, if (side != null) m.requiredSize(side) else m, contentScale = ContentScale.Crop)
        else NoteTile(if (side != null) m.requiredSize(side) else m)
    }
    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 22.dp, top = 8.dp, bottom = 6.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val coverW = (maxWidth - 14.dp) * 0.42f
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.width(coverW)) {
                    art(Modifier.fillMaxWidth().aspectRatio(1f), null)
                    BoxWithConstraints(
                        // the reflection is as wide as the cover and about a quarter of its height, fading out
                        Modifier.fillMaxWidth().aspectRatio(1f / 0.28f).clipToBounds()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.5f), 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                            }
                    ) {
                        art(Modifier.size(maxWidth).wrapContentSize(Alignment.TopStart, unbounded = true).graphicsLayer { scaleY = -1f }, maxWidth)
                    }
                }
                Spacer(Modifier.width(14.dp))
                // the text block sits about a third of the way down the cover, as on classic players
                Column(Modifier.weight(1f).padding(top = coverW * 0.30f)) {
                    Text(title, color = th.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = th.sub, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Text(album, color = th.sub, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                    // dark stars: exactly as many as the rating (none when unrated)
                    val r = song?.let { s.ratings[it.id] } ?: 0
                    if (r > 0) Row(Modifier.padding(top = 4.dp)) {
                        repeat(r) { Text("\u2605", color = th.text.copy(alpha = 0.72f), fontSize = 15.sp) }
                    }
                    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (ext != null) rememberAppIcon(ext.pkg)?.let { Image(it, null, Modifier.padding(end = 5.dp).size(16.dp).clip(RoundedCornerShape(4.dp))) }
                        Text(if (ext != null) ext.app else "${s.queueIndex + 1} of ${s.queueSize}", color = th.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            // shuffle / repeat state icons, black, in the top-right corner
            Row(Modifier.align(Alignment.TopEnd).offset(y = (-4).dp), verticalAlignment = Alignment.CenterVertically) {
                if (ext == null && (s.shuffleOn || s.shuffleMode == 2)) Icon(Icons.Filled.Shuffle, null, tint = th.text, modifier = Modifier.size(20.dp))
                if (ext == null && s.repeatMode != 0) Icon(
                    if (s.repeatMode == 1) Icons.Filled.RepeatOne else Icons.Filled.Repeat, null,
                    tint = th.text, modifier = Modifier.padding(start = 10.dp).size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        NowPlayingBottom(s, th, song)
    }
}

/** The strip under the cover. The centre button cycles: progress/volume -> scrubber -> shuffle slider -> rating. */
@Composable
private fun NowPlayingBottom(s: PodState, th: ScreenTheme, song: Song?) {
    val showVol = s.npMode == 0 && s.now - s.volShownAt < 1500
    Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) {
        when {
            // rating: blue stars for the rating, small dots for the rest
            s.npMode == 3 -> Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                val r = song?.let { s.ratings[it.id] } ?: 0
                for (i in 1..5) {
                    if (i <= r) Text("\u2605", color = th.hiBottom, fontSize = 26.sp, modifier = Modifier.padding(horizontal = 4.dp))
                    else Box(Modifier.padding(horizontal = 13.dp).size(4.dp).clip(CircleShape).background(th.text))
                }
            }
            // shuffle slider: Off | Songs | Albums
            s.npMode == 2 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shuffle, null, tint = th.text, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(14.dp))
                Row(
                    Modifier.fillMaxWidth(0.40f).clip(RoundedCornerShape(7.dp)).background(th.track)
                        .border(1.dp, th.sub.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                ) {
                    listOf("Off", "Songs", "Albums").forEachIndexed { i, label ->
                        val on = s.shuffleMode == i
                        Box(
                            Modifier.weight(1f)
                                .background(if (on) Brush.verticalGradient(listOf(Color(0xFFE2ECF8), Color(0xFFCADBEF))) else Brush.verticalGradient(listOf(Color(0xFFF6F6F8), Color(0xFFD9DBDF))))
                                .clickable(remember { MutableInteractionSource() }, null) { s.chooseShuffle(i) }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(label, color = if (on) th.hiBottom else th.text, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            // volume: speaker icons either side of the blue bar
            showVol -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(26.dp)) { Icon(Icons.Filled.VolumeDown, null, tint = th.text, modifier = Modifier.size(17.dp)) }
                ScrubBar(s.volume, th, Modifier.weight(1f), diamond = false)
                Box(Modifier.width(28.dp), contentAlignment = Alignment.CenterEnd) { Icon(Icons.Filled.VolumeUp, null, tint = th.text, modifier = Modifier.size(17.dp)) }
            }
            // progress bar; in scrubber mode a blue diamond marks the position
            else -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(fmt(s.posMs), color = th.text, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(44.dp))
                ScrubBar(if (s.durMs > 0) s.posMs.toFloat() / s.durMs else 0f, th, Modifier.weight(1f), diamond = s.npMode == 1)
                Text("- " + fmt(s.durMs - s.posMs), color = th.text, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
            }
        }
    }
}

@Composable
private fun ScrubBar(f: Float, th: ScreenTheme, modifier: Modifier, diamond: Boolean) {
    BoxWithConstraints(modifier.height(30.dp), contentAlignment = Alignment.TopStart) {
        Bar(f, th, Modifier.fillMaxWidth().padding(top = 2.dp), thick = true)
        Box(Modifier.padding(top = 21.dp).fillMaxWidth(f.coerceIn(0f, 1f)).height(7.dp).background(Brush.verticalGradient(listOf(Color(0xFF3C80EE).copy(alpha = 0.40f), Color.Transparent))))
        if (diamond) Box(
            Modifier.padding(top = 5.dp).offset(x = (maxWidth - 13.dp) * f.coerceIn(0f, 1f)).size(13.dp)
                .graphicsLayer { rotationZ = 45f }
                .background(Brush.verticalGradient(listOf(Color(0xFF8CCBF6), Color(0xFF2B7FD0))))
        )
    }
}

@Composable
fun Bar(f: Float, th: ScreenTheme, modifier: Modifier, thick: Boolean = false) {
    Box(
        modifier.height(if (thick) 19.dp else 10.dp).clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF8F8F9), th.track)))
            .border(1.dp, Color(0xFF9A9A9E), RoundedCornerShape(2.dp))
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f))
                .background(Brush.verticalGradient(listOf(Color(0xFF7DB4F7), Color(0xFF2F78E6))))
        )
    }
}

@Composable
fun TextPage(s: PodState, p: Page, th: ScreenTheme) {
    val sc = rememberScrollState()
    LaunchedEffect(p.sel) { sc.animateScrollTo(p.sel * 90) }
    Column(Modifier.fillMaxSize().verticalScroll(sc).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(p.note, color = th.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(8.dp))
        for ((k, v) in p.lines) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(k, color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(v, color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        if (p.links.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            for ((label, url) in p.links) Text(
                label, color = th.hiBottom, fontSize = 14.sp, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline,
                modifier = Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { s.openLink(url) }.padding(vertical = 5.dp)
            )
        }
    }
}

// ---------------------------------------------------------------- color picker

private val QUICK = listOf(
    0xFF000000, 0xFFFFFFFF, 0xFF8E8E93, 0xFFE5384F, 0xFFF08A2B, 0xFFF2C94C,
    0xFF34C759, 0xFF2D9CDB, 0xFF5E5CE6, 0xFFE56FA9,
).map { Color(it) }

private fun loadHsv(p: Page, c: Color) {
    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    p.hsv[0] = hsv[0]; p.hsv[1] = hsv[1]; p.hsv[2] = hsv[2]
}

@Composable
fun ColorPicker(s: PodState, p: Page, th: ScreenTheme) {
    val cur = s.getColor(p.target)
    val h = p.hsv[0]; val sat = p.hsv[1]; val v = p.hsv[2]
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            for (q in QUICK) Box(
                Modifier.size(22.dp).clip(CircleShape).background(q).border(1.dp, th.sub.copy(alpha = 0.5f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, null) { loadHsv(p, q); s.setColor(p.target, q) }
            )
        }
        PickerSlider("Hue", h / 360f, Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f, 1f, 1f) }), p.sel == 0, th) {
            p.sel = 0; p.hsv[0] = it * 360f; s.applyHsv(p)
        }
        PickerSlider("Saturation", sat, Brush.horizontalGradient(listOf(Color.hsv(h, 0f, v), Color.hsv(h, 1f, v))), p.sel == 1, th) {
            p.sel = 1; p.hsv[1] = it; s.applyHsv(p)
        }
        PickerSlider("Brightness", v, Brush.horizontalGradient(listOf(Color.Black, Color.hsv(h, sat, 1f))), p.sel == 2, th) {
            p.sel = 2; p.hsv[2] = it; s.applyHsv(p)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 34.dp, height = 18.dp).clip(RoundedCornerShape(4.dp)).background(cur).border(1.dp, th.sub, RoundedCornerShape(4.dp)))
            Spacer(Modifier.width(8.dp))
            Text("#%06X".format(cur.toArgb() and 0xFFFFFF), color = th.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (p.target != T_BODY) {
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(th.hiTop, th.hiBottom)))
                        .clickable(remember { MutableInteractionSource() }, null) { loadHsv(p, s.bodyC); s.setColor(p.target, s.bodyC) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(s.bodyC).border(1.dp, Color.White, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Device Color", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PickerSlider(label: String, value: Float, track: Brush, selected: Boolean, th: ScreenTheme, onChange: (Float) -> Unit) {
    Column {
        Text(label, color = if (selected) th.hiBottom else th.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(20.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val d = awaitFirstDown()
                    onChange((d.position.x / size.width).coerceIn(0f, 1f))
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.first()
                        if (!ch.pressed) break
                        ch.consume()
                        onChange((ch.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
            },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(track).border(1.dp, th.sub.copy(alpha = 0.5f), RoundedCornerShape(5.dp)))
            Box(
                Modifier.offset(x = (maxWidth - 16.dp) * value.coerceIn(0f, 1f)).size(16.dp).clip(CircleShape)
                    .background(Color.White).border(2.dp, if (selected) th.hiBottom else Color(0xFF888888), CircleShape)
            )
        }
    }
}


@Composable
fun FxSlider(s: PodState, p: Page, th: ScreenTheme) {
    val v = s.getFx(p.mode, p.target)
    val what = if (p.mode == 0) "${Textures.NAMES[s.texStyle]} texture opacity" else "Shadow strength"
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        Text(what, color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("${(v * 100).toInt()}%", color = th.hiBottom, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        PickerSlider("Off  →  Full", v, Brush.horizontalGradient(listOf(Color(0xFFD9DDE2), Color(0xFF5E6772))), true, th) { s.setFx(p.mode, p.target, it) }
        Text("Wheel adjusts in 5% steps", color = th.sub, fontSize = 11.sp)
    }
}


/** First-run guide, drawn on the device screen. The wheel drives it: center = next, MENU = back, left / right = back / next. */
@Composable
fun GuideOverlay(s: PodState, th: ScreenTheme) {
    Column(Modifier.fillMaxSize().background(th.bg).clickable(remember { MutableInteractionSource() }, null) { s.guideNext() }) {
        StatusBar(s, th, "How to Use")
        Crossfade(s.guideStep, Modifier.weight(1f).fillMaxWidth(), animationSpec = tween(250), label = "guide") { i ->
            val g = GUIDE[i.coerceIn(0, GUIDE.lastIndex)]
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(g.title, color = th.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(g.body, color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 21.sp)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(GUIDE.size) { k -> Box(Modifier.size(7.dp).clip(CircleShape).background(if (k == i) th.hiBottom else th.sub.copy(alpha = 0.35f))) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (i >= GUIDE.lastIndex) "Press the center button to start" else if (i == 0) "Press the center button to continue" else "Center button: next     MENU: back",
                    color = th.sub, fontSize = 12.sp
                )
            }
        }
    }
}
