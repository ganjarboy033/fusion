package io.ymusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.dynamicengine.yt.YtFeedItem
import io.ymusic.player.LoopMode
import io.ymusic.player.PlayableItem
import io.ymusic.player.QueueOrigin
import kotlin.math.roundToInt

/** What a parked slot remembers: its queue, where it was, and whether it was playing. */
internal class SlotSnapshot(
    val items: List<PlayableItem>,
    val index: Int,
    val positionMs: Long,
    val durationMs: Long,
    val wasPlaying: Boolean,
) {
    val current: PlayableItem? get() = items.getOrNull(index)
    fun paused() = SlotSnapshot(items, index, positionMs, durationMs, wasPlaying = false)
}

/**
 * Two independent "decks" — Main (videos / music from Home and Library) and Shorts — on the app's ONE
 * physical player. Only one deck can sound at a time (two streams mixed together would be noise), but
 * neither ever loses its place: opening a Short parks the Main queue, queue + position + play state,
 * and leaving the Shorts tab (or tapping the Main mini player) swaps them back. Each deck has its own
 * mini player, so a parked deck is always one tap from resuming exactly where it stopped.
 */
class DualPlayback(internal val coordinator: PlaybackCoordinator) {
    enum class Slot { Main, Shorts }

    private val player get() = coordinator.player

    /** The deck that currently owns the player. */
    var active by mutableStateOf(Slot.Main)
        private set
    internal var mainSnap by mutableStateOf<SlotSnapshot?>(null)
        private set
    internal var shortsSnap by mutableStateOf<SlotSnapshot?>(null)
        private set
    private var savedLoop: LoopMode = LoopMode.None

    /**
     * Shorts "Auto" checkbox. On, a Short plays once and the pager moves to the next one when it ends; off, a Short
     * loops until the user swipes. Read by the Shorts screen; applied to the player here.
     */
    var autoAdvance by mutableStateOf(false)
        private set

    private fun shortsLoop(): LoopMode = if (autoAdvance) LoopMode.None else LoopMode.One

    fun applyAutoAdvance(on: Boolean) {
        autoAdvance = on
        if (active == Slot.Shorts) player.setLoopMode(shortsLoop())
    }

    /** The Shorts deck is muted; the volume it replaced is put back as soon as another deck takes over. */
    var shortsMuted by mutableStateOf(false)
        private set
    private var savedVolume = 1f

    fun toggleShortsMute() {
        if (!shortsMuted) {
            savedVolume = player.volume
            player.volume = 0f
            shortsMuted = true
        } else {
            player.volume = savedVolume
            shortsMuted = false
        }
    }

    private fun restoreVolume() {
        if (shortsMuted) {
            player.volume = savedVolume
            shortsMuted = false
        }
    }

    private fun capture(): SlotSnapshot? {
        val q = player.queue.value
        if (q.currentItem == null) return null
        val progress = player.progress.value
        return SlotSnapshot(q.items, q.currentIndex, progress.positionMs, progress.durationMs, player.status.value.playWhenReady)
    }

    private fun restore(snap: SlotSnapshot, playing: Boolean) {
        player.setQueue(snap.items, snap.index, snap.positionMs, playing, origin = QueueOrigin.Unknown)
    }

    private fun currentVideoId(): String? = player.queue.value.currentItem?.videoId

    /** The Shorts tab settled on [item]: play it on the Shorts deck, parking Main if it was playing. */
    fun openShort(item: YtFeedItem) {
        if (active == Slot.Shorts) {
            if (currentVideoId() == item.id) {
                if (!player.status.value.playWhenReady) player.play()
                return
            }
            coordinator.playAll(listOf(item))
            player.setLoopMode(shortsLoop())
            shortsSnap = null
            return
        }
        if (shortsSnap?.current?.videoId == item.id) {
            swapTo(Slot.Shorts)
            return
        }
        mainSnap = capture()
        savedLoop = player.queue.value.loopMode
        active = Slot.Shorts
        shortsSnap = null
        coordinator.playAll(listOf(item))
        player.setLoopMode(shortsLoop())
    }

    /** The X on the Main deck's mini player: stop it and forget its queue (a parked Main deck is just dropped). */
    fun closeMain() {
        if (active == Slot.Main) {
            player.stop()
            player.clearQueue()
        } else {
            mainSnap = null
        }
    }

    /**
     * The X on the Shorts deck's mini player. Live: the Short stops and is forgotten, and Main (if it was parked) comes
     * back where it was, paused. Parked: its snapshot is simply dropped.
     */
    fun closeShorts() {
        if (active != Slot.Shorts) {
            shortsSnap = null
            return
        }
        restoreVolume()
        shortsSnap = null
        val main = mainSnap
        if (main != null) {
            restore(main, playing = false)
            mainSnap = null
        } else {
            player.stop()
            player.clearQueue()
        }
        active = Slot.Main
        player.setLoopMode(savedLoop)
    }

    /** The Shorts tab closed: park the Short (paused) and bring Main back where and how it was. */
    fun leaveShorts() {
        if (active != Slot.Shorts) return
        restoreVolume()
        shortsSnap = capture()?.paused()
        val main = mainSnap
        if (main != null) {
            restore(main, playing = main.wasPlaying)
            mainSnap = null
            active = Slot.Main
            player.setLoopMode(savedLoop)
        } else {
            player.pause()
        }
    }

    /** Give the player to [slot] (its parked state is restored and played); the other deck is parked. */
    fun swapTo(slot: Slot) {
        if (slot == active) {
            player.play()
            return
        }
        val target = (if (slot == Slot.Main) mainSnap else shortsSnap) ?: return
        if (slot == Slot.Main) restoreVolume()
        val parked = capture()
        if (active == Slot.Main) {
            mainSnap = parked
            shortsSnap = null
            savedLoop = player.queue.value.loopMode
        } else {
            shortsSnap = parked?.paused()
            mainSnap = null
        }
        active = slot
        restore(target, playing = true)
        player.setLoopMode(if (slot == Slot.Shorts) shortsLoop() else savedLoop)
    }
}

val LocalDualPlayback = staticCompositionLocalOf<DualPlayback?> { null }

/** Where a floating mini player sits: free (side 0) or docked to the left (-1) / right (+1) edge as a small tab. */
class DockState {
    var x by mutableStateOf(Float.NaN)
    var y by mutableStateOf(Float.NaN)
    var side by mutableStateOf(0)

    /** True once the user dragged it: until then the default spot is recomputed whenever sizes change. */
    var moved by mutableStateOf(false)

    /** The mini player is folded into a draggable bubble (floating mode). */
    var bubble by mutableStateOf(false)
}

/**
 * Draggable mini player. Drag it anywhere; push it past a side edge and it docks there as a small tab
 * (it stays out of the way of the content), tap the tab — or drag it back — and it returns.
 */
@Composable
internal fun FloatingDock(
    state: DockState,
    host: IntSize,
    bottomInsetPx: Int,
    level: Int,
    tabIcon: ImageVector,
    /** Show [bubble] instead of [content] (folded, or the bubble model is selected). */
    asBubble: Boolean = false,
    bubble: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val tabW = with(density) { 34.dp.roundToPx() }
    val tabH = with(density) { 64.dp.roundToPx() }
    val gap = with(density) { 8.dp.roundToPx() }
    var full by remember { mutableStateOf(IntSize.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val docked = state.side != 0

    // The default spot (centered, just above the bottom bar) follows size changes until the first drag, so a
    // first measure taken before the layout settled can never leave the mini player stranded at the top.
    LaunchedEffect(host, full, bottomInsetPx) {
        if (!state.moved && host != IntSize.Zero && full.width > 0 && full.height > 0) {
            state.x = (host.width - full.width) / 2f
            state.y = (host.height - bottomInsetPx - (full.height + gap) * (level + 1)).toFloat().coerceAtLeast(0f)
        }
    }

    if (host == IntSize.Zero) return

    fun undock() {
        val w = if (full.width > 0) full.width else tabW
        state.x = if (state.side < 0) gap.toFloat() else (host.width - w - gap).toFloat()
        state.side = 0
        state.moved = true
    }

    Box(
        Modifier
            // Hidden for the one frame between first measure and its starting spot being set.
            .alpha(if (state.x.isNaN()) 0f else 1f)
            .offset {
                val w = if (docked) tabW else size.width
                val x = when {
                    state.x.isNaN() -> 0
                    state.side < 0 -> 0
                    state.side > 0 -> host.width - tabW
                    else -> state.x.roundToInt()
                }
                IntOffset(x.coerceIn(-w, host.width), if (state.y.isNaN()) 0 else state.y.roundToInt().coerceIn(0, (host.height - tabH).coerceAtLeast(0)))
            }
            .onSizeChanged {
                size = it
                if (!docked) full = it
            }
            .pointerInput(docked, host) {
                detectDragGestures(
                    onDragStart = { state.moved = true },
                    onDragEnd = {
                        if (!docked) {
                            val w = full.width.toFloat()
                            when {
                                state.x < -w * 0.3f -> state.side = -1
                                state.x + w > host.width + w * 0.3f -> state.side = 1
                                else -> state.x = state.x.coerceIn(0f, (host.width - w).coerceAtLeast(0f))
                            }
                        }
                    },
                ) { change, drag ->
                    change.consume()
                    state.y = (state.y + drag.y).coerceIn(0f, (host.height - tabH).coerceAtLeast(0).toFloat())
                    if (!docked) {
                        state.x += drag.x
                    } else if ((state.side < 0 && drag.x > 18f) || (state.side > 0 && drag.x < -18f)) {
                        undock()
                    }
                }
            },
    ) {
        if (docked) {
            Box(
                Modifier.width(34.dp).height(64.dp)
                    .clip(RoundedCornerShape(topEnd = if (state.side < 0) 16.dp else 0.dp, bottomEnd = if (state.side < 0) 16.dp else 0.dp,
                        topStart = if (state.side > 0) 16.dp else 0.dp, bottomStart = if (state.side > 0) 16.dp else 0.dp))
                    .background(glassSurface())
                    .border(1.dp, DesignColors.Accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .clickable { undock() },
                contentAlignment = Alignment.Center,
            ) { Icon(tabIcon, null, tint = DesignColors.Accent, modifier = Modifier.size(22.dp)) }
        } else if (asBubble) {
            bubble()
        } else {
            Box(Modifier.width(with(density) { (host.width.coerceAtLeast(1) - 2 * gap).coerceAtMost(330.dp.roundToPx()).toDp() })) { content() }
        }
    }
}

/** Both floating mini players. The live one is the deck that owns the player; the other shows its parked state. */
@Composable
internal fun FloatingMinis(
    dual: DualPlayback,
    onShortsTab: Boolean,
    bottomInsetPx: Int,
    mainDock: DockState,
    shortsDock: DockState,
    /** 0 capsule · 1 rounded box · 2 flat bar · 3 bubble (always a bubble). */
    miniStyle: Int,
    onExpand: () -> Unit,
    /** The live mini player; [onMinimize] folds it into a bubble, [onClose] is its X. */
    liveMini: @Composable (onMinimize: () -> Unit, onClose: () -> Unit) -> Unit,
) {
    val queue by dual.coordinator.player.queue.collectAsStateWithLifecycle()
    val hasLive = queue.currentItem != null
    val mainSnap = dual.mainSnap
    val shortsSnap = dual.shortsSnap
    val showMain = (dual.active == DualPlayback.Slot.Main && hasLive) || mainSnap != null
    val showShorts = !onShortsTab && ((dual.active == DualPlayback.Slot.Shorts && hasLive) || shortsSnap != null)
    var host by remember { mutableStateOf(IntSize.Zero) }
    Box(Modifier.fillMaxSize().onSizeChanged { host = it }) {
        if (showMain) {
            FloatingDock(
                mainDock, host, bottomInsetPx, level = 0, tabIcon = Icons.Filled.PlayArrow,
                asBubble = mainDock.bubble || miniStyle == 3,
                bubble = {
                    if (dual.active == DualPlayback.Slot.Main || mainSnap == null) {
                        LiveBubble(dual.coordinator, onTap = { if (miniStyle == 3) onExpand() else mainDock.bubble = false }, onOpen = onExpand, onClose = { dual.closeMain() })
                    } else {
                        SnapshotBubble(mainSnap, onClose = { dual.closeMain() }) { dual.swapTo(DualPlayback.Slot.Main) }
                    }
                },
            ) {
                if (dual.active == DualPlayback.Slot.Main || mainSnap == null) liveMini({ mainDock.bubble = true }, { dual.closeMain() })
                else SnapshotMini(dual.coordinator, mainSnap, onClose = { dual.closeMain() }) { dual.swapTo(DualPlayback.Slot.Main) }
            }
        }
        if (showShorts) {
            FloatingDock(
                shortsDock, host, bottomInsetPx, level = 1, tabIcon = Icons.Outlined.SmartDisplay,
                asBubble = shortsDock.bubble || miniStyle == 3,
                bubble = {
                    if (dual.active == DualPlayback.Slot.Shorts || shortsSnap == null) {
                        LiveBubble(dual.coordinator, onTap = { if (miniStyle == 3) onExpand() else shortsDock.bubble = false }, onOpen = onExpand, onClose = { dual.closeShorts() })
                    } else {
                        SnapshotBubble(shortsSnap, onClose = { dual.closeShorts() }) { dual.swapTo(DualPlayback.Slot.Shorts) }
                    }
                },
            ) {
                if (dual.active == DualPlayback.Slot.Shorts || shortsSnap == null) liveMini({ shortsDock.bubble = true }, { dual.closeShorts() })
                else SnapshotMini(dual.coordinator, shortsSnap, onClose = { dual.closeShorts() }) { dual.swapTo(DualPlayback.Slot.Shorts) }
            }
        }
    }
}

/** The parked deck's mini player: its title, a still progress line, and a play button that swaps it in. */
@Composable
private fun SnapshotMini(coordinator: PlaybackCoordinator, snap: SlotSnapshot, onClose: (() -> Unit)? = null, onPlay: () -> Unit) {
    val item = snap.current ?: return
    val shape = RoundedCornerShape(18.dp)
    val fraction = if (snap.durationMs > 0) (snap.positionMs.toFloat() / snap.durationMs).coerceIn(0f, 1f) else 0f
    val dismiss = rememberMiniDismiss(onClose)
    Row(
        Modifier.fillMaxWidth().then(dismiss.modifier).clip(shape).border(1.dp, DesignColors.Outline.copy(alpha = 0.6f), shape)
            .background(glassSurface()).liquidMelt().clickable(onClick = onPlay),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniArtTile(coordinator, item, null, onPlay, Modifier.height(56.dp).width(100.dp), coverOnly = true)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                item.displayTitle,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).background(DesignColors.Outline.copy(alpha = 0.4f))) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxSize().background(DesignColors.Accent))
            }
        }
        IconButton(onClick = onPlay, modifier = Modifier.liquidPress()) { Icon(Icons.Filled.PlayArrow, null, tint = DesignColors.InkMuted) }
        if (onClose != null) MiniCloseButton(dismiss::dismiss)
    }
}
