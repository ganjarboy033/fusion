package io.ymusic.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.ymusic.dynamicengine.yt.YtFeedItem
import io.ymusic.dynamicengine.yt.extractShortsFeed
import io.ymusic.dynamicengine.yt.search
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Browse shelves that carry Shorts (the same four ytx walks); FEhistory / FEsubscriptions need a login. */
private val ShortsShelves = listOf("FEshorts", "FEwhat_to_watch", "FEsubscriptions", "FEhistory")

/** Topic rotation for the fallback when no shelf gives Shorts (anonymous / blocked). */
private val ShortsTopics = listOf(
    "#shorts", "Trending shorts", "Viral shorts", "Funny shorts",
    "Gaming shorts", "Music shorts", "Entertainment shorts", "Tech shorts",
)

/** A Short is a video of up to 3 minutes (YouTube's own cap since 2024). */
internal const val MaxShortMs = 180_000L

/** A Short's own tiles carry no duration (null) — keep those; a known duration must be <= 3 minutes. */
internal fun isShortLength(item: YtFeedItem): Boolean = item.durationMs?.let { it in 1L..MaxShortMs } ?: true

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
 * Pager state for the Shorts feed, sourced like ytx / MeeTube: Shorts ride in several YouTube
 * browse shelves (FEshorts, the Home feed, subscriptions, history), so the first batch reads them
 * all at once and later batches walk them round-robin by their own continuation. Only when the
 * shelves are dry (anonymous sessions) do rotating topic searches take over. Every id is shown once
 * per session ([seen]).
 */
internal class ShortsFeedState(private val graph: AppGraph, private val chip: ShortsChip) {
    /** null while the first batch loads. */
    var items by mutableStateOf<List<YtFeedItem>?>(null)
        private set
    /** The settled page, kept so a tab switch returns to it. */
    var page by mutableStateOf(0)
    private var loaded = false
    private val tokens = HashMap<String, String>() // shelf -> next continuation; "" = exhausted
    private var started = false
    private var shelfCursor = 0
    private var topic = 0
    private var busy = false
    private val seen = HashSet<String>()

    private fun List<YtFeedItem>.fresh() = filter {
        it.kind == YtFeedItem.KIND_VIDEO && !it.live && isShortLength(it) && seen.add(it.id)
    }

    private suspend fun fetchShelf(shelf: String): List<YtFeedItem> {
        val token = tokens[shelf]
        if (token == "") return emptyList()
        val page = runCatching {
            graph.engines.extractShortsFeed(token, graph.logger?.fork("Shorts"), shelf)
        }.getOrNull()
        tokens[shelf] = page?.continuation.orEmpty()
        return page?.sections?.flatMap { it.items }.orEmpty()
    }

    private suspend fun fetchBatch(): List<YtFeedItem> {
        if (chip == ShortsChip.All) {
            if (!started) {
                started = true
                val pages = coroutineScope { ShortsShelves.map { async { fetchShelf(it) } }.awaitAll() }
                val got = pages.flatten().fresh().shuffled()
                if (got.isNotEmpty()) return got
            } else {
                repeat(ShortsShelves.size) {
                    val got = fetchShelf(ShortsShelves[shelfCursor++ % ShortsShelves.size]).fresh()
                    if (got.isNotEmpty()) return got.shuffled()
                }
            }
        }
        repeat(4) {
            val query = if (chip == ShortsChip.All) {
                ShortsTopics[topic++ % ShortsTopics.size]
            } else {
                listOf("#shorts ${chip.query}", "${chip.query} shorts", "${chip.query} shorts viral")[topic++ % 3]
            }
            val got = runCatching { graph.engines.search(query = query, logger = graph.logger?.fork("Shorts")) }
                .getOrNull()?.sections?.flatMap { it.items }.orEmpty().fresh()
            if (got.isNotEmpty()) return got
        }
        return emptyList()
    }

    /** Loads the first batch once; a Short promoted before it finished stays first. */
    suspend fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val got = fetchBatch()
        items = (items.orEmpty() + got).distinctBy { it.id }
    }

    /** Puts [item] at the very top without touching the Shorts already loaded. */
    fun promote(item: YtFeedItem) {
        seen.add(item.id)
        items = listOf(item) + items.orEmpty().filter { it.id != item.id }
        page = 0
    }

    /**
     * Appends the next batch behind the Shorts already loaded — never replaces them, so the pager keeps its place
     * and scrolling on never needs a reload. One batch at a time; an empty or failed batch is retried by the next
     * call (the pager asks again as the viewer nears the end).
     */
    suspend fun more() {
        if (busy) return
        busy = true
        try {
            val got = runCatching { fetchBatch() }.getOrDefault(emptyList())
            if (got.isNotEmpty()) items = (items.orEmpty() + got).distinctBy { it.id }
        } finally {
            busy = false
        }
    }
}


/**
 * App-level Shorts state. The Shorts screen leaves composition whenever another tab is open, so the
 * loaded Shorts, the selected chip and the page each chip stopped on live HERE and are handed back
 * when the tab returns — switching tabs never reloads or rewinds the feed. [refresh] is the manual
 * reload (the button in the top bar); [promote] is the Home shelf's tap: that Short jumps to the top of
 * the already-loaded feed and the Shorts screen scrolls to it and plays it.
 */
class ShortsHub(private val graph: AppGraph) {
    var chip by mutableStateOf(ShortsChip.All)

    /** Bumped by [refresh] so the screen drops the old state and loads a fresh one. */
    var version by mutableStateOf(0)
        private set

    /** Id of the Short the screen should scroll to and play, set by [promote]. */
    var pendingFocus by mutableStateOf<String?>(null)
    private val states = HashMap<ShortsChip, ShortsFeedState>()

    internal fun state(): ShortsFeedState = states.getOrPut(chip) { ShortsFeedState(graph, chip) }

    /** Reload the current chip from scratch (new Shorts), keeping the other chips as they were. */
    fun refresh() {
        states.remove(chip)
        version++
    }

    /** Make [item] the first Short of the "All" feed and ask the screen to play it. */
    fun promote(item: YtFeedItem) {
        chip = ShortsChip.All
        state().promote(item)
        pendingFocus = item.id
    }
}

val LocalShortsHub = staticCompositionLocalOf<ShortsHub?> { null }
