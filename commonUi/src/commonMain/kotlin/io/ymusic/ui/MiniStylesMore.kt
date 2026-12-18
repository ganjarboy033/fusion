package io.ymusic.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.cd_next
import io.ymusic.ui.resources.cd_pause
import io.ymusic.ui.resources.cd_play
import io.ymusic.ui.resources.cd_previous
import org.jetbrains.compose.resources.stringResource

/*
 * More mini player models (4..7), same state and same player calls as the others:
 *   4 vinyl (a spinning record with a progress ring) · 5 wide card · 6 neon (glowing pill with equalizer) · 7 text line
 */

@Composable
private fun MiniPlayPause(coordinator: PlaybackCoordinator, playing: Boolean, size: Int = 44) {
    IconButton(
        onClick = { coordinator.player.togglePlay() },
        modifier = Modifier.size(size.dp).liquidPress(0.10f).a11yActionLabel(
            stringResource(if (playing) Res.string.cd_pause else Res.string.cd_play),
        ),
    ) {
        Icon(
            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
            null,
            tint = DesignColors.Accent,
            modifier = Modifier.size((size * 0.62f).dp),
        )
    }
}

@Composable
private fun MiniSkip(coordinator: PlaybackCoordinator, next: Boolean) {
    IconButton(
        onClick = { if (next) coordinator.player.skipNext() else coordinator.player.skipPrev() },
        modifier = Modifier.size(38.dp).liquidPress().a11yActionLabel(
            stringResource(if (next) Res.string.cd_next else Res.string.cd_previous),
        ),
    ) {
        Icon(if (next) Icons.Default.SkipNext else Icons.Default.SkipPrevious, null, tint = DesignColors.InkMuted)
    }
}

private fun fractionOf(positionMs: Long, durationMs: Long): Float =
    if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

/** 4: a record that spins while playing, wrapped in a progress ring. */
@Composable
internal fun VinylMini(
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val shape = RoundedCornerShape(40.dp)
    val dismiss = rememberMiniDismiss(onClose)
    val playing = status.showsPause()
    val accent = DesignColors.Accent
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            while (true) angle.animateTo(angle.value + 360f, tween(12_000, easing = LinearEasing))
        }
    }
    val fraction = fractionOf(progress.positionMs, progress.durationMs)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).then(dismiss.modifier)
            .clip(shape).background(glassSurface()).liquidMelt()
            .border(1.dp, DesignColors.Outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onExpand).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2f
                val arc = Size(size.width - stroke, size.height - stroke)
                drawArc(accent.copy(alpha = 0.25f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                drawArc(accent, -90f, 360f * fraction, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Box(Modifier.size(48.dp).graphicsLayer { rotationZ = angle.value }.clip(CircleShape)) {
                MiniArtTile(coordinator, item, surface, onExpand, Modifier.fillMaxSize(), coverOnly = true)
                // The spindle hole of the record.
                Box(Modifier.align(Alignment.Center).size(9.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.75f)))
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                item.displayTitle,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            artistText(item, status)?.let {
                Text(it, style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        MiniPlayPause(coordinator, playing)
        if (onClose != null) MiniCloseButton(dismiss::dismiss)
    }
}

/** 5: a wide card — big cover, title, a thick progress bar and the full transport row. */
@Composable
internal fun WideCardMini(
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val shape = RoundedCornerShape(22.dp)
    val dismiss = rememberMiniDismiss(onClose)
    val accent = DesignColors.Accent
    val fraction = fractionOf(progress.positionMs, progress.durationMs)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).then(dismiss.modifier)
            .clip(shape).background(glassSurface())
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
            .liquidMelt()
            .border(1.dp, DesignColors.Outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onExpand),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(84.dp)) {
            MiniArtTile(coordinator, item, surface, onExpand, Modifier.fillMaxSize(), coverOnly = true)
        }
        Column(Modifier.weight(1f).padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.displayTitle,
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DesignColors.InkStrong),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    artistText(item, status)?.let {
                        Text(it, style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (onClose != null) MiniCloseButton(dismiss::dismiss)
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(5.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(accent))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                MiniSkip(coordinator, next = false)
                MiniPlayPause(coordinator, status.showsPause(), size = 48)
                MiniSkip(coordinator, next = true)
            }
        }
    }
}

/** 6: a glowing pill — a sweep of light runs round its border and an equalizer dances while playing. */
@Composable
internal fun NeonMini(
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val shape = RoundedCornerShape(50)
    val dismiss = rememberMiniDismiss(onClose)
    val accent = DesignColors.Accent
    val playing = status.showsPause()
    val transition = rememberInfiniteTransition(label = "neon")
    val sweep by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(3_200, easing = LinearEasing), RepeatMode.Restart), label = "neonSweep",
    )
    val bars = listOf(520, 380, 610, 450).mapIndexed { i, ms ->
        transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
    }
    val fraction = fractionOf(progress.positionMs, progress.durationMs)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).then(dismiss.modifier)
            .clip(shape).background(Color.Black.copy(alpha = 0.55f)).background(glassSurface()).liquidMelt()
            .border(
                1.5.dp,
                Brush.sweepGradient(
                    listOf(accent, accent.copy(alpha = 0.15f), Color.White.copy(alpha = 0.85f), accent.copy(alpha = 0.15f), accent),
                    center = Offset(sweep * 900f, 40f),
                ),
                shape,
            )
            .clickable(onClick = onExpand).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape)) {
            MiniArtTile(coordinator, item, surface, onExpand, Modifier.fillMaxSize(), coverOnly = true)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                item.displayTitle,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(2.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent))
            }
        }
        // Equalizer: four bars that move while playing and rest low when paused.
        Row(Modifier.height(22.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            bars.forEach { bar ->
                val h = if (playing) bar.value else 0.25f
                Box(Modifier.width(3.dp).fillMaxHeight(h).clip(RoundedCornerShape(2.dp)).background(accent))
            }
        }
        MiniPlayPause(coordinator, playing, size = 40)
        if (onClose != null) MiniCloseButton(dismiss::dismiss)
    }
}

/** 7: text only — the thinnest model: a play button, one line of title, a hairline of progress. */
@Composable
internal fun TextLineMini(
    coordinator: PlaybackCoordinator,
    onExpand: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val dismiss = rememberMiniDismiss(onClose)
    val accent = DesignColors.Accent
    val fraction = fractionOf(progress.positionMs, progress.durationMs)
    Column(Modifier.fillMaxWidth().then(dismiss.modifier).background(glassSurface()).liquidMelt().clickable(onClick = onExpand)) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniPlayPause(coordinator, status.showsPause(), size = 40)
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    item.displayTitle,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = DesignColors.InkStrong),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                artistText(item, status)?.let {
                    Text(it, style = TextStyle(fontSize = 11.sp, color = DesignColors.InkSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            MiniSkip(coordinator, next = true)
            if (onClose != null) MiniCloseButton(dismiss::dismiss)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(accent.copy(alpha = 0.2f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent))
        }
    }
}
