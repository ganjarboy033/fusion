package io.ymusic.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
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
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.shorts_empty
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Topic rotation for the anonymous fallback (the same list the ytx project cycles through). */
private val ShortsTopics = listOf(
    "#shorts", "Trending shorts", "Viral shorts", "Funny shorts",
    "Gaming shorts", "Music shorts", "Entertainment shorts", "Tech shorts",
)

/** A Short's own tiles carry no duration (null) — keep those; a known duration must be <= 3 minutes. */
private fun isShortLength(item: YtFeedItem): Boolean = item.durationMs?.let { it in 1L..MaxShortMs } ?: true

/** A Short is a video of up to 3 minutes (YouTube's own cap since 2024). */
private const val MaxShortMs = 180_000L

/**
 * The few Shorts for Beranda's shelf: the engine's Shorts shelf first, else one topic search
 * (clips up to 3 minutes). Never throws and gives up after 4 s, so it can never hold the Home feed back.
 */
internal suspend fun loadShortsShelf(graph: AppGraph, log: kmpcommon.log.Logger?): List<YtFeedItem> =
    kotlinx.coroutines.withTimeoutOrNull(4_000L) {
        val shelf = runCatching { graph.engines.extractShortsFeed(null, log) }.getOrNull()
            ?.sections?.flatMap { it.items }.orEmpty()
            .filter { it.kind == YtFeedItem.KIND_VIDEO && !it.live }
        shelf.ifEmpty {
            runCatching { graph.engines.search(query = "#shorts", logger = log) }.getOrNull()
                ?.sections?.flatMap { it.items }.orEmpty()
                .filter { it.kind == YtFeedItem.KIND_VIDEO && !it.live && isShortLength(it) }
        }
    }.orEmpty()

/**
 * Pager state for the Shorts feed. Source order, as in ytx: (1) the engine's Shorts shelf
 * (`yt/shorts`, signed-in sessions) paged by its continuation; (2) when that gives nothing — an
 * anonymous session — rotating topic searches, keeping only clips up to 3 minutes. Every id is
 * shown once per session ([seen]), and [more] tops the list up as the user nears the end.
 */
private class ShortsFeedState(private val graph: AppGraph, private val chip: ShortsChip) {
    var items by mutableStateOf<List<YtFeedItem>?>(null)
        private set
    private var next: String? = null
    private var shelfDry = false
    private var topic = 0
    private var busy = false
    private val seen = HashSet<String>()

    private fun List<YtFeedItem>.fresh() = filter {
        it.kind == YtFeedItem.KIND_VIDEO && !it.live && seen.add(it.id)
    }

    private suspend fun fetchBatch(): List<YtFeedItem> {
        if (chip == ShortsChip.All && !shelfDry) {
            val page = runCatching { graph.engines.extractShortsFeed(next, graph.logger?.fork("Shorts")) }.getOrNull()
            val got = page?.sections?.flatMap { it.items }.orEmpty().fresh()
            next = page?.continuation
            if (got.isNotEmpty()) return got
            if (next == null) shelfDry = true
        }
        repeat(4) {
            val query = if (chip == ShortsChip.All) {
                ShortsTopics[topic++ % ShortsTopics.size]
            } else {
                listOf("#shorts ${chip.query}", "${chip.query} shorts", "${chip.query} shorts viral")[topic++ % 3]
            }
            val got = runCatching { graph.engines.search(query = query, logger = graph.logger?.fork("Shorts")) }
                .getOrNull()?.sections?.flatMap { it.items }.orEmpty()
                .filter { isShortLength(it) }
                .fresh()
            if (got.isNotEmpty()) return got
        }
        return emptyList()
    }

    suspend fun first() {
        items = fetchBatch()
    }

    suspend fun more() {
        if (busy) return
        busy = true
        val got = fetchBatch()
        if (got.isNotEmpty()) items = items.orEmpty() + got
        busy = false
    }
}

/**
 * Shorts tab: a vertical pager of rounded cards; landing on a page plays it through the shared
 * player (audio + mini player; tap the card for the full Now Playing video). Like / dislike /
 * comments use the engine's own video-details + rate commands — the same ones as the video
 * details dialog — and need a signed-in session to rate.
 */
@Composable
fun ShortsScreen(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    onOpen: ((YtFeedItem) -> Unit)? = null,
    onDeeplink: ((link: String, title: String?) -> Unit)? = null,
) {
    var chip by remember { mutableStateOf(ShortsChip.All) }
    var attempt by remember { mutableStateOf(0) }
    val state = remember(graph, chip, attempt) { ShortsFeedState(graph, chip) }
    LaunchedEffect(state) { state.first() }
    val list = state.items
    val scope = rememberCoroutineScope()
    var commentsFor by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        ShortsChipRow(chip) { chip = it }
        Box(Modifier.weight(1f)) {
            when {
                list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = DesignColors.Accent) }
                list.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    // Tap to try again (a failed network call looks the same as "no Shorts").
            Text(
                stringResource(Res.string.shorts_empty),
                color = DesignColors.InkSecondary,
                modifier = Modifier.clickable { attempt++ }.padding(24.dp),
            )
                }
                else -> {
                    val pager = rememberPagerState { list.size }
                    LaunchedEffect(pager, state) {
                        snapshotFlow { pager.settledPage }.collect { page ->
                            state.items?.getOrNull(page)?.let { coordinator.playAll(listOf(it)) }
                            if (page >= (state.items?.size ?: 0) - 3) state.more()
                        }
                    }
                    VerticalPager(pager, Modifier.fillMaxSize().padding(bottom = LocalMiniPlayerInset.current), pageSpacing = 8.dp) { page ->
                        ShortsCard(
                            graph, coordinator, list[page], pager.settledPage == page, scope,
                            onOpen, onDeeplink, onComments = { commentsFor = it },
                        )
                    }
                }
            }
        }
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
private fun ShortsCard(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    item: YtFeedItem,
    active: Boolean,
    scope: kotlinx.coroutines.CoroutineScope,
    onOpen: ((YtFeedItem) -> Unit)?,
    onDeeplink: ((link: String, title: String?) -> Unit)?,
    onComments: (String) -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val glass = Color.White.copy(alpha = 0.16f)
    // Details (counts, the viewer's rating, rate tokens) load once this card is the settled page.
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

    Box(
        Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(shape).background(Color.Black)
            .border(1.dp, DesignColors.Accent.copy(alpha = 0.35f), shape)
            .clickable { onOpen?.invoke(item) },
    ) {
        ThumbImage(item.thumbs, shape) {}
        // The settled card shows the live picture through the shared player surface (the mini player
        // stands down on this tab, see App.kt); the thumbnail stays underneath until the first frame.
        val surface = graph.playerSurface
        if (active && surface != null) VideoHole(coordinator.player, surface, Modifier.fillMaxSize())
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp).padding(end = 76.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item.channelTitle?.let { name ->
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
            Text(item.title, style = TextStyle(fontSize = 13.sp, color = Color.White), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RailAction(
                Icons.Outlined.ThumbUp, details?.likeCount ?: "", on = rating == YtVideoDetails.LIKE, enabled = canRate,
            ) { rate(YtVideoDetails.LIKE) }
            RailAction(
                Icons.Outlined.ThumbDown, "", on = rating == YtVideoDetails.DISLIKE, enabled = canRate,
            ) { rate(YtVideoDetails.DISLIKE) }
            RailAction(
                Icons.Outlined.ChatBubbleOutline, details?.commentsCount ?: "", on = false, enabled = details?.commentsContinuation != null,
            ) { onComments(item.id) }
            DownloadChip(item)
            val spin by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart))
            Icon(Icons.Outlined.Album, null, tint = Color.White, modifier = Modifier.size(40.dp).rotate(spin))
        }
        item.duration?.let {
            Text(it, style = TextStyle(fontSize = 11.sp, color = Color.White), modifier = Modifier.align(Alignment.TopEnd).padding(14.dp))
        }
    }
}

@Composable
private fun RailAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.alpha(if (enabled) 1f else 0.5f).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (on) DesignColors.Accent else Color.White, modifier = Modifier.size(30.dp))
        if (label.isNotBlank()) Text(label, style = TextStyle(fontSize = 11.sp, color = Color.White), maxLines = 1)
    }
}
