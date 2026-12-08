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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ymusic.dynamicengine.yt.YtFeedItem
import io.ymusic.dynamicengine.yt.YtVideoDetails
import io.ymusic.dynamicengine.yt.extractShortsFeed
import io.ymusic.dynamicengine.yt.extractVideoDetails
import io.ymusic.dynamicengine.yt.rateVideo
import io.ymusic.dynamicengine.yt.search
import io.ymusic.player.LoopMode
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.shorts_download_advanced
import io.ymusic.ui.resources.shorts_empty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/**
 * The Shorts tab, as in MeeTube: full-bleed vertical pages, the settled page plays its video in
 * place and LOOPS, tap pauses / resumes, double tap likes (with a heart), long press opens the full
 * player, a thin progress line scrubs. Channel row + caption sit bottom-left, the action rail
 * (like / dislike / comments / share / download) bottom-right. Neighbour pages keep their portrait
 * thumbnail composed so a swipe slides the next Short in with its picture, then the video takes over.
 */
@Composable
fun ShortsScreen(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    onOpen: ((YtFeedItem) -> Unit)? = null,
    onDeeplink: ((link: String, title: String?) -> Unit)? = null,
) {
    // Hub and decks live above this screen, so a tab switch neither reloads the feed nor loses the page.
    val hub = LocalShortsHub.current ?: remember(graph) { ShortsHub(graph) }
    val dual = LocalDualPlayback.current ?: remember(coordinator) { DualPlayback(coordinator) }
    val chip = hub.chip
    val state = remember(chip, hub.version, hub) { hub.state() }
    LaunchedEffect(state) { state.ensureLoaded() }
    val list = state.items
    val scope = rememberCoroutineScope()
    var commentsFor by remember { mutableStateOf<String?>(null) }

    // Leaving the tab parks the Short and gives the player back to whatever was playing before.
    DisposableEffect(dual) { onDispose { dual.leaveShorts() } }

    Box(Modifier.fillMaxSize()) {
        when {
            list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = DesignColors.Accent) }
            list.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                // Tap to try again (a failed network call looks the same as "no Shorts").
                Text(
                    stringResource(Res.string.shorts_empty),
                    color = DesignColors.InkSecondary,
                    modifier = Modifier.clickable { hub.refresh() }.padding(24.dp),
                )
            }
            else -> key(state) {
                val pager = rememberPagerState(initialPage = state.page.coerceIn(0, list.size - 1)) { list.size }
                LaunchedEffect(pager, state) {
                    snapshotFlow { pager.settledPage }.collect { page ->
                        state.page = page
                        state.items?.getOrNull(page)?.let { dual.openShort(it) }
                        if (page >= (state.items?.size ?: 0) - 4) state.more()
                    }
                }
                // A Short tapped on Home: it is already first in the feed; scroll there and play it.
                LaunchedEffect(hub.pendingFocus, list) {
                    val id = hub.pendingFocus ?: return@LaunchedEffect
                    val index = list.indexOfFirst { it.id == id }
                    if (index >= 0) {
                        pager.scrollToPage(index)
                        hub.pendingFocus = null
                    }
                }
                VerticalPager(
                    pager,
                    Modifier.fillMaxSize().padding(bottom = LocalMiniPlayerInset.current),
                    beyondViewportPageCount = 1,
                ) { page ->
                    ShortsPage(
                        graph, coordinator, dual, list[page], pager.settledPage == page, scope,
                        onOpen, onDeeplink, onComments = { commentsFor = it },
                    )
                }
            }
        }
        // Chips float over the picture, as the tab strip does on YouTube.
        Box(
            Modifier.align(Alignment.TopStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))),
        ) { ShortsChipRow(chip) { hub.chip = it } }
    }
    commentsFor?.let { id ->
        VideoDetailsDialog(
            graph, id,
            onOpenChannel = { url, title -> commentsFor = null; onDeeplink?.invoke(url, title) },
            onDismiss = { commentsFor = null },
        )
    }
}

@Composable
private fun ShortsPage(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    dual: DualPlayback,
    item: YtFeedItem,
    active: Boolean,
    scope: CoroutineScope,
    onOpen: ((YtFeedItem) -> Unit)?,
    onDeeplink: ((link: String, title: String?) -> Unit)?,
    onComments: (String) -> Unit,
) {
    val glass = Color.White.copy(alpha = 0.16f)
    val tap = rememberTap()
    val share = LocalShareYoutube.current
    // Details (counts, the viewer's rating, rate tokens) load once this page is the settled one.
    var details by remember(item.id) { mutableStateOf<YtVideoDetails?>(null) }
    var rating by remember(item.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(item.id, active) {
        if (active && details == null) {
            details = runCatching { graph.engines.extractVideoDetails(item.id, graph.logger?.fork("ShortsDetails")) }.getOrNull()
            rating = details?.likeStatus
        }
    }
    val canRate = details?.rateTokens?.isNotEmpty() == true
    fun rate(target: String) {
        val d = details ?: return
        val next = if (rating == target) YtVideoDetails.INDIFFERENT else target
        val token = d.rateTokens[next] ?: return
        val before = rating
        rating = next
        scope.launch { runCatching { graph.engines.rateVideo(item.id, next, token, graph.logger) }.onFailure { rating = before } }
    }

    val heart = remember(item.id) { Animatable(0f) }
    var heartTick by remember(item.id) { mutableStateOf(0) }
    LaunchedEffect(heartTick) {
        if (heartTick > 0) {
            heart.snapTo(1f)
            heart.animateTo(0f, tween(700))
        }
    }
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    var boosting by remember(item.id) { mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(item.id, active) {
            detectTapGestures(
                // Hold = 2x while the finger is down (as in MeeTube); a plain tap or double tap is unaffected.
                onPress = {
                    if (active && dual.active == DualPlayback.Slot.Shorts) {
                        val released = withTimeoutOrNull(350) { tryAwaitRelease() }
                        if (released == null) {
                            val before = coordinator.player.speed
                            coordinator.player.speed = 2f
                            boosting = true
                            tryAwaitRelease()
                            coordinator.player.speed = before
                            boosting = false
                        }
                    }
                },
                onTap = {
                    if (active) {
                        // The Main deck may own the player (its mini was tapped): a tap here takes it back.
                        if (dual.active != DualPlayback.Slot.Shorts) dual.openShort(item) else coordinator.player.togglePlay()
                    }
                },
                onDoubleTap = {
                    if (active) {
                        tap()
                        heartTick++
                        if (canRate && rating != YtVideoDetails.LIKE) rate(YtVideoDetails.LIKE)
                    }
                },
                onLongPress = { /* handled by onPress (2x); present so a long hold never counts as a tap */ },
            )
        },
    ) {
        ThumbImage(item.thumbs, RectangleShape) {}
        // The settled page shows the live picture through the shared player surface (the mini player
        // stands down on this tab, see App.kt); the thumbnail stays underneath until the first frame.
        val surface = graph.playerSurface
        val shortsOwnsPlayer = dual.active == DualPlayback.Slot.Shorts
        if (active && shortsOwnsPlayer && surface != null) VideoHole(coordinator.player, surface, Modifier.fillMaxSize())
        // Legibility gradient under the caption and rail.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(260.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))),
        )
        if (active && (!status.playWhenReady || !shortsOwnsPlayer)) {
            Icon(
                Icons.Filled.PlayArrow, null, tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center).size(72.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)),
            )
        }
        if (boosting) {
            Text(
                "2\u00D7",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        Icon(
            Icons.Filled.Favorite, null, tint = Color(0xFFFF4D6D),
            modifier = Modifier.align(Alignment.Center).size(96.dp).alpha(heart.value).scale(0.7f + 0.5f * heart.value),
        )

        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 80.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item.channelTitle?.let { name ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("@" + name.replace(" ", ""), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White))
                    Text(
                        "Subscribe",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                        modifier = Modifier.clip(CircleShape).background(glass)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            .clickable { item.channelUrl?.let { onDeeplink?.invoke(it, name) } }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
            Text(item.title, style = TextStyle(fontSize = 13.sp, color = Color.White), maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(
                "\u266B " + (item.channelTitle ?: ""),
                style = TextStyle(fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f)),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RailAction(Icons.Outlined.ThumbUp, details?.likeCount ?: "", on = rating == YtVideoDetails.LIKE, enabled = canRate) { rate(YtVideoDetails.LIKE) }
            RailAction(Icons.Outlined.ThumbDown, "", on = rating == YtVideoDetails.DISLIKE, enabled = canRate) { rate(YtVideoDetails.DISLIKE) }
            RailAction(Icons.Outlined.ChatBubbleOutline, details?.commentsCount ?: "", on = false, enabled = details?.commentsContinuation != null) { onComments(item.id) }
            RailAction(Icons.Outlined.Share, "", on = false, enabled = share != null) { share?.invoke(YtFeedItem.KIND_VIDEO, item.id) }
            RailAction(
                if (dual.shortsMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                "", on = dual.shortsMuted, enabled = dual.active == DualPlayback.Slot.Shorts,
            ) { dual.toggleShortsMute() }
            DownloadChip(item)
            // The full format / quality / location dialog (the one Now Playing and the ⋮ menu open).
            val downloadLauncher = LocalDownloadLauncher.current
            RailAction(Icons.Outlined.Tune, stringResource(Res.string.shorts_download_advanced), on = false, enabled = downloadLauncher != null) {
                downloadLauncher?.launch(item)
            }
            val spin by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart))
            // The vinyl opens the full player (Now Playing) for this Short.
            Icon(
                Icons.Outlined.Album, null, tint = Color.White,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onOpen?.invoke(item) }
                    .rotate(if (active && status.playWhenReady) spin else 0f),
            )
        }
        if (active) ShortsProgress(coordinator, Modifier.align(Alignment.BottomCenter))
    }
}

/** The thin gold line under the picture; tap or drag on it to seek. */
@Composable
private fun ShortsProgress(coordinator: PlaybackCoordinator, modifier: Modifier = Modifier) {
    val progress by coordinator.player.progress.collectAsStateWithLifecycle()
    val duration = progress.durationMs
    val fraction = if (duration > 0) (progress.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val accent = DesignColors.Accent
    val glow = LocalCustomize.current.progressGlow
    fun seekTo(x: Float, width: Float) {
        if (duration > 0 && width > 0f) coordinator.player.seekTo((duration * (x / width).coerceIn(0f, 1f)).toLong())
    }
    Canvas(
        modifier.fillMaxWidth().height(22.dp)
            .pointerInput(duration) { detectTapGestures { seekTo(it.x, size.width.toFloat()) } }
            .pointerInput(duration) { detectHorizontalDragGestures { change, _ -> seekTo(change.position.x, size.width.toFloat()) } },
    ) {
        val y = size.height - 3.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        if (glow) drawLine(accent.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(accent, Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun RailAction(icon: ImageVector, label: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.alpha(if (enabled) 1f else 0.5f).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (on) DesignColors.Accent else Color.White, modifier = Modifier.size(30.dp))
        if (label.isNotBlank()) Text(label, style = TextStyle(fontSize = 11.sp, color = Color.White), maxLines = 1)
    }
}
