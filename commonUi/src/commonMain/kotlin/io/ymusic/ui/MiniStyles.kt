package io.ymusic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.cd_minimize
import io.ymusic.ui.resources.cd_next
import io.ymusic.ui.resources.cd_pause
import io.ymusic.ui.resources.cd_play
import io.ymusic.ui.resources.cd_previous
import org.jetbrains.compose.resources.stringResource

/**
 * The mini player's other models. Each one reads the same player state and calls the same player functions
 * as the capsule ([MiniPlayer]); only the shape and the arrangement of the controls differ.
 *   0 capsule · 1 rounded box · 2 flat bar · 3 bubble · 4 vinyl · 5 wide card · 6 neon · 7 text line (MiniStylesMore.kt)
 */
@Composable
internal fun StyledLiveMini(
    style: Int,
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    compact: Boolean,
    slim: Boolean,
    onMinimize: (() -> Unit)?,
    /** In the bottom stack (no floating) a bubble has nothing to unfold into, so tapping it opens the player. */
    onBubbleTap: () -> Unit = onExpand,
    /** The X on every model: closes (stops) the deck this mini player shows. Null hides the X. */
    onClose: (() -> Unit)? = null,
) {
    when (style) {
        1 -> RoundedBoxMini(coordinator, surface, onExpand, onMinimize, onClose)
        2 -> FlatBarMini(coordinator, surface, onExpand, onClose)
        3 -> LiveBubble(coordinator, onTap = onBubbleTap, onOpen = onExpand, onClose = onClose)
        4 -> VinylMini(coordinator, surface, onExpand, onClose)
        5 -> WideCardMini(coordinator, surface, onExpand, onClose)
        6 -> NeonMini(coordinator, surface, onExpand, onClose)
        7 -> TextLineMini(coordinator, onExpand, onClose)
        else -> MiniPlayer(coordinator, surface, onExpand, compact = compact, slim = slim, onMinimize = onMinimize, onClose = onClose)
    }
}

@Composable
private fun ControlButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.liquidPress().a11yActionLabel(label)) {
        Icon(icon, null, tint = DesignColors.InkMuted)
    }
}

/** A big rounded card: picture, title, a row of transport controls and the progress line underneath. */
@Composable
internal fun RoundedBoxMini(
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    onMinimize: (() -> Unit)?,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val shape = RoundedCornerShape(26.dp)
    val dismiss = rememberMiniDismiss(onClose)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).then(dismiss.modifier)
            .clip(shape).background(glassSurface()).liquidMelt()
            .border(1.dp, DesignColors.Outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onExpand),
    ) {
        Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))) {
                MiniArtTile(coordinator, item, surface, onExpand, Modifier.fillMaxSize(), coverOnly = true)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    item.displayTitle,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                artistText(item, status)?.let {
                    Text(it, style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onMinimize != null) {
                IconButton(onClick = onMinimize, modifier = Modifier.liquidPress().a11yActionLabel(stringResource(Res.string.cd_minimize))) {
                    Icon(Icons.Default.Circle, null, tint = DesignColors.InkSecondary, modifier = Modifier.size(14.dp))
                }
            }
            if (onClose != null) MiniCloseButton(dismiss::dismiss)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlButton(Icons.Default.SkipPrevious, stringResource(Res.string.cd_previous)) { coordinator.player.skipPrev() }
            val playing = status.showsPause()
            Box(
                Modifier.size(50.dp).liquidPress(0.10f).clip(CircleShape).background(DesignColors.Accent)
                    .clickable { coordinator.player.togglePlay() }
                    .a11yActionLabel(stringResource(if (playing) Res.string.cd_pause else Res.string.cd_play)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = DesignColors.OnAccent, modifier = Modifier.size(28.dp))
            }
            ControlButton(Icons.Default.SkipNext, stringResource(Res.string.cd_next)) { coordinator.player.skipNext() }
        }
        MiniProgress({ progress }, Modifier.fillMaxWidth().height(4.dp))
    }
}

/** A full-width, square-cornered bar: picture, title and the three transport buttons, progress line on top. */
@Composable
internal fun FlatBarMini(
    coordinator: PlaybackCoordinator,
    surface: (@Composable (Modifier) -> Unit)?,
    onExpand: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val dismiss = rememberMiniDismiss(onClose)
    Column(Modifier.fillMaxWidth().then(dismiss.modifier).background(glassSurface()).liquidMelt().clickable(onClick = onExpand)) {
        MiniProgress({ progress }, Modifier.fillMaxWidth().height(3.dp))
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp)) { MiniArtTile(coordinator, item, surface, onExpand, Modifier.fillMaxSize(), coverOnly = true) }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(
                    item.displayTitle,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                artistText(item, status)?.let {
                    Text(it, style = TextStyle(fontSize = 11.sp, color = DesignColors.InkSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ControlButton(Icons.Default.SkipPrevious, stringResource(Res.string.cd_previous)) { coordinator.player.skipPrev() }
            val playing = status.showsPause()
            ControlButton(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, stringResource(if (playing) Res.string.cd_pause else Res.string.cd_play)) {
                coordinator.player.togglePlay()
            }
            ControlButton(Icons.Default.SkipNext, stringResource(Res.string.cd_next)) { coordinator.player.skipNext() }
            if (onClose != null) MiniCloseButton(dismiss::dismiss)
        }
    }
}

/**
 * The floating bubble: the cover in a circle with the progress as a ring around it.
 * Tap = [onTap] (unfold to the full mini player), double tap = play / pause, hold = open the player.
 */
@Composable
internal fun LiveBubble(coordinator: PlaybackCoordinator, onTap: () -> Unit, onOpen: () -> Unit, onClose: (() -> Unit)? = null) {
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val item = queue.currentItem ?: return
    val fraction = if (progress.durationMs > 0) (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f) else 0f
    val dismiss = rememberMiniDismiss(onClose)
    BubbleBody(item.displayThumbnailUrl, fraction, showPlay = !status.showsPause(), onClose = onClose?.let { dismiss::dismiss }, dismiss = dismiss) {
        pointerInput(Unit) {
            detectTapGestures(
                onTap = { onTap() },
                onDoubleTap = { coordinator.player.togglePlay() },
                onLongPress = { onOpen() },
            )
        }
    }
}

/** A parked deck's bubble: its cover and where it stopped; tapping swaps that deck back in. */
@Composable
internal fun SnapshotBubble(snap: SlotSnapshot, onClose: (() -> Unit)? = null, onTap: () -> Unit) {
    val item = snap.current ?: return
    val fraction = if (snap.durationMs > 0) (snap.positionMs.toFloat() / snap.durationMs).coerceIn(0f, 1f) else 0f
    val dismiss = rememberMiniDismiss(onClose)
    BubbleBody(item.displayThumbnailUrl, fraction, showPlay = true, onClose = onClose?.let { dismiss::dismiss }, dismiss = dismiss) {
        pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }
    }
}

@Composable
private fun BubbleBody(
    coverUrl: String?,
    fraction: Float,
    showPlay: Boolean,
    onClose: (() -> Unit)? = null,
    dismiss: MiniDismiss? = null,
    gestures: Modifier.() -> Modifier,
) {
    val accent = DesignColors.Accent
    // The X sits on the bubble's corner, outside the circle's clip, so it gets its own 64 dp frame.
    Box(Modifier.size(64.dp).then(dismiss?.modifier ?: Modifier)) {
    Box(
        Modifier.size(64.dp).liquidPress(0.09f).clip(CircleShape).background(Color.Black)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .gestures(),
        contentAlignment = Alignment.Center,
    ) {
        AudioOnlyCover(coverUrl, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val inset = 2.dp.toPx()
            drawArc(
                color = Color.Black.copy(alpha = 0.35f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset),
                style = Stroke(width = 3.dp.toPx()),
            )
            drawArc(
                color = accent, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false,
                topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        if (showPlay) {
            Icon(
                Icons.Default.PlayArrow, null, tint = Color.White,
                modifier = Modifier.size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
            )
        }
    }
    if (onClose != null) BubbleCloseBadge(onClose, Modifier.align(Alignment.TopEnd))
    }
}
