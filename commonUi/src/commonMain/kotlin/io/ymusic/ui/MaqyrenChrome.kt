package io.ymusic.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ymusic.dynamicengine.yt.YtFeedItem
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.action_download_short
import io.ymusic.ui.resources.chip_all
import io.ymusic.ui.resources.chip_comedian
import io.ymusic.ui.resources.chip_dance
import io.ymusic.ui.resources.chip_funny
import io.ymusic.ui.resources.chip_mix
import io.ymusic.ui.resources.chip_music
import io.ymusic.ui.resources.chip_new
import io.ymusic.ui.resources.chip_viral
import io.ymusic.ui.resources.nav_home
import io.ymusic.ui.resources.nav_library
import io.ymusic.ui.resources.nav_profile
import io.ymusic.ui.resources.nav_search
import io.ymusic.ui.resources.nav_shorts
import io.ymusic.ui.resources.shorts_see_all
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.sin

/** Opacity of the glass bottom bar / mini player (0.3..1), from `AppSettings.navGlassPercent`. */
val LocalGlassAlpha = staticCompositionLocalOf { 0.78f }

/** Wavy Now Playing seekbar on/off, from `AppSettings.wavySeekbar`. */
val LocalWavySeekbar = staticCompositionLocalOf { false }

enum class MaqyrenNavTab(val label: StringResource, val icon: ImageVector) {
    Home(Res.string.nav_home, Icons.Outlined.Home),
    Search(Res.string.nav_search, Icons.Default.Search),
    Library(Res.string.nav_library, Icons.Outlined.LibraryMusic),
    Shorts(Res.string.nav_shorts, Icons.Outlined.SmartDisplay),
    Profile(Res.string.nav_profile, Icons.Outlined.Person),
}

/**
 * The floating bottom stack: mini-player capsule ABOVE the glass nav capsule, in ONE column.
 * Because both live in the same column (one measured height, reported through the caller's
 * onSizeChanged into `LocalMiniPlayerInset`), they can never overlap and every screen's list padding
 * already clears the whole stack. [miniCompact] shrinks the mini capsule (scroll-down).
 */
@Composable
fun BottomNavWithMiniPlayer(
    selected: MaqyrenNavTab?,
    onSelect: (MaqyrenNavTab) -> Unit,
    miniVisible: Boolean,
    miniCompact: Boolean,
    mini: @Composable (compact: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** False while the page scrolls down with "Fixed nav bar" off, or when the bar is switched off: it slides away. */
    navVisible: Boolean = true,
    /** Icons only, tighter. */
    compactNav: Boolean = false,
) {
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnimatedVisibility(
            visible = miniVisible,
            enter = liquidEnter(),
            exit = liquidExit(),
        ) { mini(miniCompact) }
        AnimatedVisibility(
            visible = navVisible,
            enter = liquidEnter(),
            exit = liquidExit(),
        ) { GlassNavBar(selected, onSelect, compactNav) }
    }
}

@Composable
private fun GlassNavBar(selected: MaqyrenNavTab?, onSelect: (MaqyrenNavTab) -> Unit, compact: Boolean) {
    val tap = rememberTap()
    val p = DesignColors
    val shape = RoundedCornerShape(30.dp)
    val liquid = LocalCustomize.current.liquidGlass
    val glow = if (liquid) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), p.Accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.2f)))
    } else {
        Brush.linearGradient(listOf(p.Outline, p.Outline))
    }
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(if (liquid) p.SurfaceDim.copy(alpha = LocalGlassAlpha.current) else p.SurfaceDim)
            .liquidMelt()
            .border(1.dp, glow, shape)
            .padding(horizontal = 6.dp, vertical = if (compact) 3.dp else 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MaqyrenNavTab.entries.forEach { tab ->
            val on = tab == selected
            val animated = LocalCustomize.current.liquidAnim
            // The highlight pill and the icon ease between tabs; the icon pops with a spring when its tab is picked.
            val pill by animateColorAsState(if (on) p.Accent.copy(alpha = 0.16f) else Color.Transparent, label = "navPill")
            val tint by animateColorAsState(if (on) p.Accent else p.InkSecondary, label = "navTint")
            val pop by animateFloatAsState(
                if (on && animated) 1.18f else 1f,
                spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium),
                label = "navPop",
            )
            Column(
                Modifier.weight(1f).liquidPress().clip(RoundedCornerShape(22.dp))
                    .background(pill)
                    .clickable { tap(); onSelect(tab) }.padding(vertical = if (compact) 8.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, null, tint = tint, modifier = Modifier.graphicsLayer { scaleX = pop; scaleY = pop })
                if (!compact) {
                    Text(
                        stringResource(tab.label),
                        style = TextStyle(fontSize = 10.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = tint),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}


/**
 * Wavy seekbar: the played part is an animated sine wave in the accent, the rest a flat line. The
 * touch handling, accessibility and SponsorBlock skip marks are SlimSeekBar's own (drawn transparent
 * over the wave), so seeking behaves exactly as before.
 */
@Composable
fun WavySeekBar(
    fraction: Float,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    trackColor: Color,
    modifier: Modifier = Modifier,
    bufferedFraction: Float = 0f,
    bufferedColor: Color = Color.Transparent,
    onScrub: ((Float?) -> Unit)? = null,
    skipFractions: List<Pair<Float, Float>> = emptyList(),
    a11y: SliderA11y? = null,
) {
    val accent = DesignColors.Accent
    val glow = LocalCustomize.current.progressGlow
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    val phase by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
    )
    Box(modifier.height(28.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val shown = (scrubbing ?: fraction).coerceIn(0f, 1f)
            val w = size.width
            val mid = size.height / 2f
            val playedX = w * shown
            val amp = 4.dp.toPx()
            val waveLen = 22.dp.toPx()
            drawLine(trackColor, Offset(playedX, mid), Offset(w, mid), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            if (bufferedFraction > shown) {
                drawLine(bufferedColor, Offset(playedX, mid), Offset(w * bufferedFraction.coerceIn(0f, 1f), mid), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
            if (playedX > 0f) {
                val path = Path()
                var x = 0f
                path.moveTo(0f, mid + amp * sin(phase))
                while (x <= playedX) {
                    path.lineTo(x, mid + amp * sin(phase + (x / waveLen) * 2f * PI.toFloat()))
                    x += 2f
                }
                if (glow) drawPath(path, accent.copy(alpha = 0.28f), style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
                drawPath(path, accent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        SlimSeekBar(
            fraction = fraction,
            enabled = enabled,
            onSeek = onSeek,
            trackColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
            fillColor = Color.Transparent,
            bufferedColor = Color.Transparent,
            thumbColor = accent,
            barHeight = 28.dp,
            onScrub = { f -> scrubbing = f; onScrub?.invoke(f) },
            skipFractions = skipFractions,
            a11y = a11y,
        )
    }
}

/** "⬇ UNDUH" quick action on a thumbnail corner — the Quick download preset, no dialog. */
@Composable
fun DownloadChip(item: YtFeedItem, modifier: Modifier = Modifier) {
    val launcher = LocalDownloadLauncher.current ?: return
    if (!LocalCustomize.current.downloadChip) return
    val tap = rememberTap()
    if (item.kind != YtFeedItem.KIND_VIDEO || item.live) return
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape)
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, DesignColors.Accent.copy(alpha = 0.8f), shape)
            .clickable { tap(); launcher.quickLaunch(item) }
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "⬇ " + stringResource(Res.string.action_download_short),
            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White),
            maxLines = 1,
        )
    }
}

@Composable
internal fun MaqyrenToggleRow(title: StringResource, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = DesignSpacing.SettingsRowVertical),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink), modifier = Modifier.weight(1f))
        CompactSwitch(on)
    }
}

@Composable
internal fun MaqyrenSliderRow(title: StringResource, percent: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 8.dp)) {
        Text("${stringResource(title)} · $percent%", style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink))
        Slider(
            value = percent / 100f,
            onValueChange = { onChange((it * 100).toInt().coerceIn(30, 100)) },
            valueRange = 0.3f..1f,
            colors = SliderDefaults.colors(thumbColor = DesignColors.Accent, activeTrackColor = DesignColors.Accent),
        )
    }
}

/** Beranda's category chips. Filtering is client-side on the already-ranked home feed. */
enum class HomeChip(val label: StringResource) {
    All(Res.string.chip_all), Mix(Res.string.chip_mix), Music(Res.string.chip_music),
    Viral(Res.string.chip_viral), New(Res.string.chip_new);

    fun apply(items: List<YtFeedItem>): List<YtFeedItem> = when (this) {
        All -> items
        Mix -> items.filter { it.kind == YtFeedItem.KIND_PLAYLIST && it.id.startsWith("RD") }
        Music -> items.filter { it.musicVideo }
        // Best effort: the engine exposes no numeric views/age, only YouTube's localized subtitle text.
        Viral -> items.filter { viewCountOf(it) >= 1_000_000L }.sortedByDescending { viewCountOf(it) }
        New -> items.filter { isRecent(it) }
    }
}

private val viewsRegex = Regex("""([\d][\d.,]*)\s*(K|M|B|rb|ribu|jt|juta)?\s*(views?|x ditonton|ditonton|tayangan)""", RegexOption.IGNORE_CASE)
private val ageRegex = Regex("""(\d+)\s*(second|minute|hour|day|detik|menit|jam|hari)""", RegexOption.IGNORE_CASE)

private fun subtitleOf(item: YtFeedItem) = listOfNotNull(item.subtitleLine1, item.subtitleLine2).joinToString(" • ")

private fun viewCountOf(item: YtFeedItem): Long {
    val m = viewsRegex.find(subtitleOf(item)) ?: return 0L
    val raw = m.groupValues[1]
    val suffix = m.groupValues[2].lowercase()
    val mult = when (suffix) { "k", "rb", "ribu" -> 1_000.0; "m", "jt", "juta" -> 1_000_000.0; "b" -> 1_000_000_000.0; else -> 1.0 }
    val number = if (suffix.isEmpty()) raw.replace(".", "").replace(",", "").toDoubleOrNull()
    else raw.replace(",", ".").toDoubleOrNull()
    return ((number ?: 0.0) * mult).toLong()
}

private fun isRecent(item: YtFeedItem): Boolean {
    val m = ageRegex.find(subtitleOf(item)) ?: return false
    val n = m.groupValues[1].toIntOrNull() ?: return false
    return when (m.groupValues[2].lowercase()) {
        "second", "minute", "hour", "detik", "menit", "jam" -> true
        else -> n <= 7 // day / hari
    }
}

@Composable
fun HomeChipRow(selected: HomeChip, onSelect: (HomeChip) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeChip.entries.forEach { c -> FeedChip(stringResource(c.label), selected = c == selected) { onSelect(c) } }
    }
}

/** Shorts chips: each one is a search keyword appended to "#shorts". */
enum class ShortsChip(val label: StringResource, val query: String) {
    All(Res.string.chip_all, ""), Funny(Res.string.chip_funny, "funny"), Music(Res.string.chip_music, "music"),
    Dance(Res.string.chip_dance, "dance"), Comedian(Res.string.chip_comedian, "comedy"),
}

@Composable
fun ShortsChipRow(selected: ShortsChip, onSelect: (ShortsChip) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShortsChip.entries.forEach { c -> FeedChip(stringResource(c.label), selected = c == selected) { onSelect(c) } }
    }
}

/**
 * Home's Shorts shelf in the chosen style — a 2x2 grid, a horizontal list or a vertical list. A tap
 * promotes that Short to the top of the Shorts feed (already loaded Shorts stay as they are) and opens
 * the Shorts tab, which plays it; "see all" just opens the tab.
 */
@Composable
fun ShortsShelf(items: List<YtFeedItem>, onOpen: ((YtFeedItem) -> Unit)?) {
    val goTo = LocalNavigateToSection.current
    val hub = LocalShortsHub.current
    val mode = LocalCustomize.current.shortsShelfMode
    val open: (YtFeedItem) -> Unit = { item ->
        // Like YouTube: the tapped Short goes first in the Shorts feed and the Shorts tab plays it.
        hub?.promote(item)
        goTo(AppSection.Shorts)
        if (hub == null) onOpen?.invoke(item)
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(MaqyrenNavTab.Shorts.icon, null, tint = DesignColors.Accent)
            Text(
                stringResource(Res.string.nav_shorts),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DesignColors.InkStrong),
                modifier = Modifier.padding(start = 8.dp).weight(1f),
            )
            Text(
                stringResource(Res.string.shorts_see_all),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Accent),
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { goTo(AppSection.Shorts) }.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        when (mode) {
            1 -> androidx.compose.foundation.lazy.LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // The List overload (the Int-count one is a member and is not reachable through the alias).
                lazyItems(items.take(8), key = { it.id }) { short ->
                    ShortsShelfCard(short, open, Modifier.width(136.dp), ratio = 0.56f)
                }
            }
            2 -> items.take(4).forEach { ShortsShelfRow(it, open) }
            else -> items.take(4).chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { ShortsShelfCard(it, open, Modifier.weight(1f)) }
                    if (row.size < 2) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortsShelfRow(item: YtFeedItem, onOpen: (YtFeedItem) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).clickable { onOpen(item) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(60.dp).aspectRatio(0.6f).clip(shape).background(Color.Black)) { ThumbImage(item.thumbs, shape) {} }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                item.title,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            item.channelTitle?.let {
                Text(it, style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary), maxLines = 1)
            }
        }
        DownloadChip(item)
    }
}

@Composable
private fun ShortsShelfCard(item: YtFeedItem, onOpen: ((YtFeedItem) -> Unit)?, modifier: Modifier, ratio: Float = 0.72f) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.aspectRatio(ratio).clip(shape).background(Color.Black)
            .border(1.dp, DesignColors.Accent.copy(alpha = 0.3f), shape)
            .clickable { onOpen?.invoke(item) },
    ) {
        ThumbImage(item.thumbs, shape) {}
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), startY = 200f),
            ),
        )
        Text(
            item.title,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
        )
        DownloadChip(item, Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
}

/**
 * Weaves the Shorts [shelf] into a Home page after the first few videos (as YouTube does): the first
 * section is split in two around it when it is long, else the shelf follows the first section.
 */
fun weaveShortsShelf(sections: List<io.ymusic.dynamicengine.yt.YtSection>, shelf: List<YtFeedItem>): List<io.ymusic.dynamicengine.yt.YtSection> {
    if (shelf.size < 2 || sections.isEmpty()) return sections
    val shelfSection = io.ymusic.dynamicengine.yt.YtSection(layout = io.ymusic.dynamicengine.yt.YtSection.LAYOUT_SHORTS, items = shelf.take(8))
    val first = sections.first()
    val at = 4
    return if (first.items.size > at + 2) {
        listOf(first.copy(items = first.items.take(at), continuation = null), shelfSection, first.copy(header = null, items = first.items.drop(at))) + sections.drop(1)
    } else {
        listOf(first, shelfSection) + sections.drop(1)
    }
}

/** A tap-feedback callback that honours the Haptics setting (a no-op when it is off). */
@Composable
fun rememberTap(): () -> Unit {
    val feedback = LocalHapticFeedback.current
    val on = LocalCustomize.current.haptics
    return remember(feedback, on) { { if (on) feedback.performHapticFeedback(HapticFeedbackType.LongPress) } }
}
