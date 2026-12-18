package com.ipaudiophile.stream

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

// Radial layout, as fractions of the wheel radius (r):
//   center button radius 0.34r, ring spans 0.34r..1.0r, labels sit on the ring's midline at 0.67r.
private const val CENTER_R = 0.37f
private const val LABEL_R = 0.885f

@Composable
fun ClickWheel(s: PodState, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val ctx = LocalContext.current
    // the wheel click: a short sound generated from scratch (res/raw/wheel_click.wav)
    val click = remember {
        val pool = SoundPool.Builder().setMaxStreams(4)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        pool to pool.load(ctx, R.raw.wheel_click, 1)
    }
    DisposableEffect(Unit) { onDispose { click.first.release() } }
    val sens by rememberUpdatedState(s.sens)
    val measurer = rememberTextMeasurer()
    val fg = s.textC
    val pulse by rememberInfiniteTransition(label = "guide").animateFloat(0.10f, 0.40f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")

    fun feedback() {
        if (s.vibrate) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (s.sounds) click.first.play(click.second, 1f, 1f, 1, 0, 1f)
    }

    Box(
        modifier
            .shadow((30f * s.shadow[1]).dp, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val rel = down.position - c
                    val r = size.width / 2f
                    if (rel.getDistance() < r * CENTER_R) {
                        if (waitForUpOrCancellation() != null) { feedback(); s.onSelect() }
                        return@awaitEachGesture
                    }
                    val slop = viewConfiguration.touchSlop * 2f
                    // degrees of rotation per tick: low 34, medium 24, high 15
                    val step = when (sens) { 0 -> 34f; 2 -> 15f; else -> 24f } * (PI.toFloat() / 180f)
                    var last = atan2(rel.y, rel.x)
                    var acc = 0f
                    var moved = 0f
                    // long press: right side = fast-forward, left side = rewind, MENU = jump to the main menu
                    val zoneLR = abs(rel.x) > abs(rel.y)
                    val zoneMenu = !zoneLR && rel.y < 0
                    val holdable = zoneLR || zoneMenu
                    var held = false
                    try {
                        while (true) {
                            val ev = if (holdable && !held && moved < slop) withTimeoutOrNull(450L) { awaitPointerEvent() } else awaitPointerEvent()
                            if (ev == null) {                       // finger stayed down
                                held = true
                                feedback()
                                if (zoneMenu) s.goHome() else s.holdSeek = if (rel.x > 0) 1 else -1
                                continue
                            }
                            val ch = ev.changes.first()
                            if (!ch.pressed) {
                                if (held) s.holdSeek = 0
                                else if (moved < slop && ch.changedToUp()) {
                                    feedback()
                                    if (zoneLR) { if (rel.x > 0) s.next() else s.prev() }
                                    else if (rel.y < 0) s.onMenu() else s.togglePlay()
                                }
                                break
                            }
                            if (held) { ch.consume(); continue }   // no scrolling while holding
                            val p = ch.position - c
                            val a = atan2(p.y, p.x)
                            var d = a - last
                            if (d > PI) d -= (2 * PI).toFloat()
                            if (d < -PI) d += (2 * PI).toFloat()
                            last = a
                            moved += (ch.position - ch.previousPosition).getDistance()
                            if (moved > slop) {
                                ch.consume()
                                acc += d
                                while (abs(acc) >= step) {
                                    val dir = if (acc > 0) 1 else -1
                                    acc -= dir * step
                                    feedback()
                                    s.onScroll(dir)
                                }
                            }
                        }
                    } finally {
                        s.holdSeek = 0
                    }
                }
            }
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2f
            val ctr = center
            drawCircle(s.wheelC, r)
            val wt = s.texture[1]
            if (wt > 0f) { drawCircle(Textures.brush(s.texStyle), r, ctr, alpha = wt); if (s.texStyle == 0) drawCircle(Metal.sweep(ctr), r, ctr, alpha = wt) }
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.03f), Color.Transparent), ctr - Offset(0f, r * 0.5f), r * 1.1f),
                r
            )
            val cr = r * CENTER_R
            // centre button drop shadow: stacked translucent discs, offset downwards, grow with the strength
            val sh = s.shadow[2]
            if (sh > 0f) for (k in 8 downTo 1) {
                val f = k / 8f
                drawCircle(Color.Black.copy(alpha = 0.10f * sh), cr + r * 0.07f * sh * f, ctr + Offset(0f, r * 0.035f * sh * f))
            }
            drawCircle(Brush.verticalGradient(listOf(s.centerC, darken(s.centerC, 0.7f)), ctr.y - cr, ctr.y + cr), cr, ctr)
            val ct = s.texture[2]
            if (ct > 0f) { drawCircle(Textures.brush(s.texStyle), cr, ctr, alpha = ct); if (s.texStyle == 0) drawCircle(Metal.sweep(ctr), cr, ctr, alpha = ct) }
            drawCircle(Color.Black.copy(alpha = 0.85f), cr, ctr, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.006f))

            val lr = r * LABEL_R
            val u = r * 0.023f // icon unit scales with the wheel
            skip(ctr + Offset(lr, 0f), u, true, fg)
            skip(ctr - Offset(lr, 0f), u, false, fg)
            playPause(ctr + Offset(0f, lr), u, fg)

            // MENU label: cap height ~ 0.07r, centered on the ring midline at the top
            val layout = measurer.measure(
                "MENU",
                TextStyle(color = fg, fontSize = (r * 0.078f).toSp(), fontWeight = FontWeight.Bold, letterSpacing = (r * 0.004f).toSp())
            )
            drawText(layout, topLeft = Offset(ctr.x - layout.size.width / 2f, ctr.y - lr - layout.size.height / 2f))

            // first-run guide: pulse the part of the wheel being explained
            if (s.guideStep >= 0) {
                val hc = Color.White.copy(alpha = pulse)
                when (GUIDE[s.guideStep.coerceIn(0, GUIDE.lastIndex)].hl) {
                    1 -> drawCircle(hc, r * 0.685f, ctr, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.63f))
                    2 -> { drawCircle(hc, cr, ctr); drawCircle(hc, r * 0.2f, ctr - Offset(0f, lr)) }
                    3 -> { drawCircle(hc, r * 0.17f, ctr + Offset(lr, 0f)); drawCircle(hc, r * 0.17f, ctr - Offset(lr, 0f)); drawCircle(hc, r * 0.17f, ctr + Offset(0f, lr)) }
                    4 -> drawCircle(hc, cr, ctr)
                }
            }
        }
    }
}

private fun DrawScope.skip(c: Offset, u: Float, forward: Boolean, col: Color) {
    val d = if (forward) 1f else -1f
    // two triangles + a bar, total width 5.4u, centered on c
    for (k in 0..1) {
        val x0 = c.x + d * (k * 1.8f - 1.4f) * u
        val p = Path().apply {
            moveTo(x0 - d * u, c.y - 1.5f * u); lineTo(x0 + d * u, c.y); lineTo(x0 - d * u, c.y + 1.5f * u); close()
        }
        drawPath(p, col)
    }
    drawRect(col, Offset(c.x + d * 2.3f * u - 0.25f * u, c.y - 1.5f * u), Size(0.5f * u, 3f * u))
}

private fun DrawScope.playPause(c: Offset, u: Float, col: Color) {
    val p = Path().apply {
        moveTo(c.x - 3.0f * u, c.y - 1.5f * u); lineTo(c.x - 0.8f * u, c.y); lineTo(c.x - 3.0f * u, c.y + 1.5f * u); close()
    }
    drawPath(p, col)
    drawRect(col, Offset(c.x + 0.3f * u, c.y - 1.5f * u), Size(0.7f * u, 3f * u))
    drawRect(col, Offset(c.x + 1.8f * u, c.y - 1.5f * u), Size(0.7f * u, 3f * u))
}


/** The app logo (the launcher icon wheel) in white and grey, for the Settings pane. */
@Composable
fun IpLogo(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        val grey = Color(0xFF6C737C)
        drawCircle(Color.Black.copy(alpha = 0.18f), r, c + Offset(0f, r * 0.04f))
        drawCircle(Color.White, r, c)                       // wheel
        drawCircle(grey, r * 0.34f, c)                      // centre button
        val u = r * 0.052f
        val lr = r * 0.67f
        skip(c + Offset(lr, 0f), u, true, grey)
        skip(c - Offset(lr, 0f), u, false, grey)
        playPause(c + Offset(0f, lr), u, grey)
        val t = measurer.measure("IP", TextStyle(color = grey, fontSize = (r * 0.2f).toSp(), fontWeight = FontWeight.Medium))
        drawText(t, topLeft = Offset(c.x - t.size.width / 2f, c.y - lr - t.size.height / 2f))
    }
}
