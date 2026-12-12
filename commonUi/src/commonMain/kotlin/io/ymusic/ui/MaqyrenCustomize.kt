package io.ymusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.dynamicengine.yt.YtThumb
import io.ymusic.imageloader.ImageSource
import io.ymusic.settings.AppSettings
import io.ymusic.settings.IntSetting
import io.ymusic.settings.flow
import io.ymusic.settings.put
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.cz_cards
import io.ymusic.ui.resources.cz_customize_summary
import io.ymusic.ui.resources.cz_badge_text
import io.ymusic.ui.resources.cz_download_chip
import io.ymusic.ui.resources.cz_fixed_nav
import io.ymusic.ui.resources.cz_haptics
import io.ymusic.ui.resources.cz_material_player
import io.ymusic.ui.resources.cz_mini_style
import io.ymusic.ui.resources.cz_style_bar
import io.ymusic.ui.resources.cz_style_box
import io.ymusic.ui.resources.cz_style_bubble
import io.ymusic.ui.resources.cz_style_capsule
import io.ymusic.ui.resources.cz_nexora_mode
import io.ymusic.ui.resources.cz_nexora_title
import io.ymusic.ui.resources.settings_theme_dark
import io.ymusic.ui.resources.settings_theme_light
import io.ymusic.ui.resources.settings_theme_system
import io.ymusic.ui.resources.cz_mini_floating
import io.ymusic.ui.resources.cz_nav_compact
import io.ymusic.ui.resources.cz_shorts_grid
import io.ymusic.ui.resources.cz_shorts_hlist
import io.ymusic.ui.resources.cz_shorts_style
import io.ymusic.ui.resources.cz_shorts_vlist
import io.ymusic.ui.resources.cz_show_nav
import io.ymusic.ui.resources.cz_home_chips
import io.ymusic.ui.resources.cz_progress_glow
import io.ymusic.ui.resources.cz_tab_glow
import io.ymusic.ui.resources.cz_watched_line
import io.ymusic.ui.resources.cz_mini_default
import io.ymusic.ui.resources.cz_mini_disabled
import io.ymusic.ui.resources.cz_mini_minimal
import io.ymusic.ui.resources.cz_mini_minimal2
import io.ymusic.ui.resources.cz_mini_type
import io.ymusic.ui.resources.cz_liquid_glass
import io.ymusic.ui.resources.cz_tab_names
import io.ymusic.ui.resources.cz_top_badge
import io.ymusic.ui.resources.cz_effects
import io.ymusic.ui.resources.cz_end
import io.ymusic.ui.resources.cz_feed
import io.ymusic.ui.resources.cz_home_layout
import io.ymusic.ui.resources.cz_home_lists
import io.ymusic.ui.resources.cz_list
import io.ymusic.ui.resources.cz_middle
import io.ymusic.ui.resources.cz_orig
import io.ymusic.ui.resources.cz_page_channels
import io.ymusic.ui.resources.cz_page_home
import io.ymusic.ui.resources.cz_page_library
import io.ymusic.ui.resources.cz_page_playlists
import io.ymusic.ui.resources.cz_page_search
import io.ymusic.ui.resources.cz_playlists
import io.ymusic.ui.resources.cz_playlists_you
import io.ymusic.ui.resources.cz_rows
import io.ymusic.ui.resources.cz_same
import io.ymusic.ui.resources.cz_shorts_home
import io.ymusic.ui.resources.cz_start
import io.ymusic.ui.resources.cz_tabs
import io.ymusic.ui.resources.cz_theme
import io.ymusic.ui.resources.cz_thumbnails
import io.ymusic.ui.resources.cz_title
import io.ymusic.ui.resources.cz_video_layout
import io.ymusic.ui.resources.cz_videos
import io.ymusic.ui.resources.cz_watch
import io.ymusic.ui.resources.settings_mini_shrink
import io.ymusic.ui.resources.settings_nav_glass
import io.ymusic.ui.resources.settings_wavy_seekbar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Pages whose video layout (cards / list) can be set on its own — the MeeTube "Video layout" list. */
enum class VideoPage(val key: String, val label: StringResource) {
    Home("home", Res.string.cz_page_home),
    Library("library", Res.string.cz_page_library),
    Playlists("playlists", Res.string.cz_page_playlists),
    Channels("channels", Res.string.cz_page_channels),
    Search("search", Res.string.cz_page_search),

    /** A feed that follows no page setting (YT Music tabs): always the app-wide layout. */
    Other("other", Res.string.cz_page_home),
}

/** Everything the Customization screens set, as one read-only snapshot for the feed and thumbnails. */
data class CustomizePrefs(
    val homeRows: Boolean = false,
    val shortsOnHome: Boolean = true,
    val thumbFrame: Int = 0,
    val playlistsAsList: Boolean = false,
    val videoLayout: Int = 0,
    val perPage: Map<String, Int> = emptyMap(),
    val downloadChip: Boolean = true,
    val homeChips: Boolean = true,
    val tabNames: Boolean = true,
    val topBadge: Boolean = true,
    val badgeText: String = "MAQYREN x YMUSIC",
    val liquidGlass: Boolean = true,
    val miniType: Int = 0,
    val fixedNav: Boolean = true,
    val progressGlow: Boolean = true,
    val tabGlow: Boolean = true,
    val watchedLine: Boolean = true,
    val haptics: Boolean = true,
    val shortsShelfMode: Int = 0,
    val showBottomNav: Boolean = true,
    val navCompact: Boolean = false,
    val miniFloating: Boolean = true,
    val miniStyle: Int = 0,
    val materialPlayer: Boolean = true,
) {
    /**
     * THE getter every list renders through. A page's OWN choice (Cards / List) wins and never looks
     * at Home or at the app-wide value; only "Same as all pages" (-1, or no entry) — and the pages
     * that have no setting of their own ([VideoPage.Other]) — fall back to the app-wide value.
     */
    fun layoutFor(page: VideoPage): VideoLayoutMode {
        val own = if (page == VideoPage.Other) FOLLOW else perPage[page.key] ?: FOLLOW
        return when (own) {
            LAYOUT_CARDS -> VideoLayoutMode.Cards
            LAYOUT_LIST -> VideoLayoutMode.List
            else -> if (videoLayout == LAYOUT_LIST) VideoLayoutMode.List else VideoLayoutMode.Cards
        }
    }

    /** True when [page] shows videos as list rows. */
    fun listFor(page: VideoPage): Boolean = layoutFor(page) == VideoLayoutMode.List

    /** The page's own choice, or null when it follows the app-wide value. */
    fun ownChoiceFor(page: VideoPage): VideoLayoutMode? = when (if (page == VideoPage.Other) FOLLOW else perPage[page.key] ?: FOLLOW) {
        LAYOUT_CARDS -> VideoLayoutMode.Cards
        LAYOUT_LIST -> VideoLayoutMode.List
        else -> null
    }

    companion object {
        const val FOLLOW = -1
        const val LAYOUT_CARDS = 0
        const val LAYOUT_LIST = 1
    }
}

enum class VideoLayoutMode { Cards, List }

/**
 * Which setting a generic feed page (History, Watch later, Liked, Subscriptions...) belongs to:
 * playlist-like feeds use the "Playlists, Watch later and Liked" row, every other tab the
 * "History, Downloads and other tabs" row.
 */
fun videoPageForFeed(url: String?, title: String?): VideoPage {
    val key = (url.orEmpty() + " " + title.orEmpty()).lowercase()
    val playlistLike = listOf("playlist", "watch_later", "watchlater", "watch later", "tonton nanti", "liked", "disukai", "vlwl", "vlll")
    return if (playlistLike.any { it in key }) VideoPage.Playlists else VideoPage.Library
}

/** Local Pustaka (Downloads, Folders, Playlists): the page's explicit choice forces grid or list; unset keeps the responsive default. */
@Composable
internal fun libraryAsGrid(responsiveDefault: Boolean): Boolean =
    when (LocalCustomize.current.ownChoiceFor(VideoPage.Library)) {
        VideoLayoutMode.Cards -> true
        VideoLayoutMode.List -> false
        null -> responsiveDefault
    }

val LocalCustomize = staticCompositionLocalOf { CustomizePrefs() }

@Composable
fun rememberCustomizePrefs(graph: AppGraph): CustomizePrefs {
    val rows by remember(graph) { graph.settings.flow(AppSettings.homeRows) }.collectAsStateWithLifecycle()
    val shorts by remember(graph) { graph.settings.flow(AppSettings.shortsOnHome) }.collectAsStateWithLifecycle()
    val frame by remember(graph) { graph.settings.flow(AppSettings.thumbFrame) }.collectAsStateWithLifecycle()
    val plist by remember(graph) { graph.settings.flow(AppSettings.playlistsAsList) }.collectAsStateWithLifecycle()
    val layout by remember(graph) { graph.settings.flow(AppSettings.videoLayout) }.collectAsStateWithLifecycle()
    val dl by remember(graph) { graph.settings.flow(AppSettings.downloadChip) }.collectAsStateWithLifecycle()
    val chips by remember(graph) { graph.settings.flow(AppSettings.homeChips) }.collectAsStateWithLifecycle()
    val names by remember(graph) { graph.settings.flow(AppSettings.tabNames) }.collectAsStateWithLifecycle()
    val badge by remember(graph) { graph.settings.flow(AppSettings.topBadge) }.collectAsStateWithLifecycle()
    val badgeText by remember(graph) { graph.settings.flow(AppSettings.badgeText) }.collectAsStateWithLifecycle()
    val liquid by remember(graph) { graph.settings.flow(AppSettings.liquidGlass) }.collectAsStateWithLifecycle()
    val miniType by remember(graph) { graph.settings.flow(AppSettings.miniType) }.collectAsStateWithLifecycle()
    val fixedNav by remember(graph) { graph.settings.flow(AppSettings.fixedNav) }.collectAsStateWithLifecycle()
    val progressGlow by remember(graph) { graph.settings.flow(AppSettings.progressGlow) }.collectAsStateWithLifecycle()
    val tabGlow by remember(graph) { graph.settings.flow(AppSettings.tabGlow) }.collectAsStateWithLifecycle()
    val watchedLine by remember(graph) { graph.settings.flow(AppSettings.watchedLine) }.collectAsStateWithLifecycle()
    val haptics by remember(graph) { graph.settings.flow(AppSettings.haptics) }.collectAsStateWithLifecycle()
    val shelfMode by remember(graph) { graph.settings.flow(AppSettings.shortsShelfMode) }.collectAsStateWithLifecycle()
    val showNav by remember(graph) { graph.settings.flow(AppSettings.showBottomNav) }.collectAsStateWithLifecycle()
    val navCompact by remember(graph) { graph.settings.flow(AppSettings.navCompact) }.collectAsStateWithLifecycle()
    val miniFloating by remember(graph) { graph.settings.flow(AppSettings.miniFloating) }.collectAsStateWithLifecycle()
    val miniStyle by remember(graph) { graph.settings.flow(AppSettings.miniStyle) }.collectAsStateWithLifecycle()
    val materialPlayer by remember(graph) { graph.settings.flow(AppSettings.materialPlayer) }.collectAsStateWithLifecycle()
    val perPage = VideoPage.entries.filter { it != VideoPage.Other }.associate { p ->
        val v by remember(graph) { graph.settings.flow(AppSettings.videoLayoutPage(p.key)) }.collectAsStateWithLifecycle()
        p.key to v
    }
    return CustomizePrefs(rows, shorts, frame, plist, layout, perPage, dl, chips, names, badge, badgeText, liquid, miniType.coerceIn(0, 3), fixedNav, progressGlow, tabGlow, watchedLine, haptics, shelfMode.coerceIn(0, 2), showNav, navCompact, miniFloating, miniStyle.coerceIn(0, 3), materialPlayer)
}

/**
 * Thumbnail frame choice: YouTube serves frames of the video as hq1 / hq2 / hq3 (start, middle,
 * end). The chosen frame goes first; the normal sources stay behind it as the fallback.
 */
internal fun applyThumbFrame(
    thumbs: List<YtThumb>,
    base: Pair<String, List<ImageSource>>,
    frame: Int,
): Pair<String, List<ImageSource>> {
    if (frame !in 1..3) return base
    val id = thumbs.firstNotNullOfOrNull { youtubeVideoIdOf(it.url) } ?: return base
    val url = "https://i.ytimg.com/vi/$id/hq$frame.jpg"
    return (base.first + "#frame$frame") to (listOf(ImageSource(url, 1280, 720)) + base.second)
}

private enum class CzPage { Hub, Theme, HomeLists, Watch, Tabs, Effects }

@Composable
fun CustomizeEntryRow(onClick: () -> Unit) = HubRow(Res.string.cz_title, stringResource(Res.string.cz_customize_summary), onClick)

@Composable
private fun HubRow(title: StringResource, summary: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = DesignSpacing.SettingsRowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = TextStyle(fontSize = 15.sp, color = DesignColors.Ink))
            if (summary != null) Text(summary, style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DesignColors.InkSecondary)
    }
}

/** A titled row of selectable chips; [selected] is an index into [labels]. */
@Composable
private fun Choice(title: StringResource, labels: List<StringResource>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 8.dp)) {
        Text(stringResource(title), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            labels.forEachIndexed { i, l -> FeedChip(stringResource(l), selected = i == selected) { onSelect(i) } }
        }
    }
}

@Composable
fun CustomizationScreen(graph: AppGraph, onBack: () -> Unit) {
    var page by remember { mutableStateOf(CzPage.Hub) }
    NestedBackHandler(enabled = true) { if (page == CzPage.Hub) onBack() else page = CzPage.Hub }
    val scope = rememberCoroutineScope()
    val prefs = LocalCustomize.current
    fun <T> set(put: suspend () -> T) { scope.launch { put() } }

    val title = when (page) {
        CzPage.Hub -> Res.string.cz_title
        CzPage.Theme -> Res.string.cz_theme
        CzPage.HomeLists -> Res.string.cz_home_lists
        CzPage.Watch -> Res.string.cz_watch
        CzPage.Tabs -> Res.string.cz_tabs
        CzPage.Effects -> Res.string.cz_effects
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (page == CzPage.Hub) onBack() else page = CzPage.Hub }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = DesignColors.Ink)
            }
            Text(stringResource(title), style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp + LocalMiniPlayerInset.current)) {
            when (page) {
                CzPage.Hub -> {
                    HubRow(Res.string.cz_theme, null) { page = CzPage.Theme }
                    HubRow(Res.string.cz_home_lists, null) { page = CzPage.HomeLists }
                    HubRow(Res.string.cz_watch, null) { page = CzPage.Watch }
                    HubRow(Res.string.cz_tabs, null) { page = CzPage.Tabs }
                    HubRow(Res.string.cz_effects, null) { page = CzPage.Effects }
                }
                CzPage.Theme -> {
                    val theme by remember(graph) { graph.settings.flow(AppSettings.theme) }.collectAsStateWithLifecycle()
                    ThemeRow(theme) { v -> set { graph.settings.put(AppSettings.theme, v) } }
                    Text(
                        stringResource(Res.string.cz_nexora_title),
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
                        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 10.dp),
                    )
                    NexoraThemePicker(theme) { v -> set { graph.settings.put(AppSettings.theme, v) } }
                    val nxMode by remember(graph) { graph.settings.flow(AppSettings.nexoraMode) }.collectAsStateWithLifecycle()
                    Choice(
                        Res.string.cz_nexora_mode,
                        listOf(Res.string.settings_theme_system, Res.string.settings_theme_light, Res.string.settings_theme_dark),
                        nxMode.coerceIn(0, 2),
                    ) { set { graph.settings.put(AppSettings.nexoraMode, it) } }
                    val accent by remember(graph) { graph.settings.flow(AppSettings.themeAccent) }.collectAsStateWithLifecycle()
                    AccentRow(
                        current = accentColorOf(accent),
                        onPick = { color ->
                            val hex = accentHexOf(color).takeIf { it != accentHexOf(DefaultAccent) }.orEmpty()
                            set { graph.settings.put(AppSettings.themeAccent, hex) }
                        },
                    )
                }
                CzPage.HomeLists -> {
                    Choice(Res.string.cz_home_layout, listOf(Res.string.cz_feed, Res.string.cz_rows), if (prefs.homeRows) 1 else 0) {
                        set { graph.settings.put(AppSettings.homeRows, it == 1) }
                    }
                    MaqyrenToggleRow(Res.string.cz_shorts_home, prefs.shortsOnHome) { v -> set { graph.settings.put(AppSettings.shortsOnHome, v) } }
                    Choice(
                        Res.string.cz_shorts_style,
                        listOf(Res.string.cz_shorts_grid, Res.string.cz_shorts_hlist, Res.string.cz_shorts_vlist),
                        prefs.shortsShelfMode,
                    ) { set { graph.settings.put(AppSettings.shortsShelfMode, it) } }
                    Choice(
                        Res.string.cz_thumbnails,
                        listOf(Res.string.cz_orig, Res.string.cz_start, Res.string.cz_middle, Res.string.cz_end),
                        prefs.thumbFrame.coerceIn(0, 3),
                    ) { set { graph.settings.put(AppSettings.thumbFrame, it) } }
                    Choice(Res.string.cz_playlists_you, listOf(Res.string.cz_playlists, Res.string.cz_videos), if (prefs.playlistsAsList) 1 else 0) {
                        set { graph.settings.put(AppSettings.playlistsAsList, it == 1) }
                    }
                    Choice(Res.string.cz_video_layout, listOf(Res.string.cz_cards, Res.string.cz_list), prefs.videoLayout.coerceIn(0, 1)) {
                        set { graph.settings.put(AppSettings.videoLayout, it) }
                    }
                    VideoPage.entries.filter { it != VideoPage.Other }.forEach { p ->
                        // index 0 = same as all pages (-1), 1 = cards (0), 2 = list (1)
                        Choice(p.label, listOf(Res.string.cz_same, Res.string.cz_cards, Res.string.cz_list), (prefs.perPage[p.key] ?: -1) + 1) {
                            set { graph.settings.put(AppSettings.videoLayoutPage(p.key), it - 1) }
                        }
                    }
                }
                CzPage.Watch -> {
                    MaqyrenToggleRow(Res.string.cz_material_player, prefs.materialPlayer) { v -> set { graph.settings.put(AppSettings.materialPlayer, v) } }
                    MaqyrenToggleRow(Res.string.cz_mini_floating, prefs.miniFloating) { v -> set { graph.settings.put(AppSettings.miniFloating, v) } }
                    Choice(
                        Res.string.cz_mini_style,
                        listOf(Res.string.cz_style_capsule, Res.string.cz_style_box, Res.string.cz_style_bar, Res.string.cz_style_bubble),
                        prefs.miniStyle,
                    ) { set { graph.settings.put(AppSettings.miniStyle, it) } }
                    Choice(
                        Res.string.cz_mini_type,
                        listOf(Res.string.cz_mini_default, Res.string.cz_mini_minimal, Res.string.cz_mini_minimal2, Res.string.cz_mini_disabled),
                        prefs.miniType,
                    ) { set { graph.settings.put(AppSettings.miniType, it) } }
                    val wavy by remember(graph) { graph.settings.flow(AppSettings.wavySeekbar) }.collectAsStateWithLifecycle()
                    MaqyrenToggleRow(Res.string.settings_wavy_seekbar, wavy) { v -> set { graph.settings.put(AppSettings.wavySeekbar, v) } }
                }
                CzPage.Tabs -> {
                    MaqyrenToggleRow(Res.string.cz_show_nav, prefs.showBottomNav) { v -> set { graph.settings.put(AppSettings.showBottomNav, v) } }
                    MaqyrenToggleRow(Res.string.cz_nav_compact, prefs.navCompact) { v -> set { graph.settings.put(AppSettings.navCompact, v) } }
                    MaqyrenToggleRow(Res.string.cz_tab_glow, prefs.tabGlow) { v -> set { graph.settings.put(AppSettings.tabGlow, v) } }
                    MaqyrenToggleRow(Res.string.cz_fixed_nav, prefs.fixedNav) { v -> set { graph.settings.put(AppSettings.fixedNav, v) } }
                    MaqyrenToggleRow(Res.string.cz_home_chips, prefs.homeChips) { v -> set { graph.settings.put(AppSettings.homeChips, v) } }
                    MaqyrenToggleRow(Res.string.cz_tab_names, prefs.tabNames) { v -> set { graph.settings.put(AppSettings.tabNames, v) } }
                    MaqyrenToggleRow(Res.string.cz_top_badge, prefs.topBadge) { v -> set { graph.settings.put(AppSettings.topBadge, v) } }
                    var badge by remember(prefs.badgeText) { mutableStateOf(prefs.badgeText) }
                    androidx.compose.material3.OutlinedTextField(
                        value = badge,
                        onValueChange = { v -> badge = v.take(24); set { graph.settings.put(AppSettings.badgeText, badge) } },
                        label = { Text(stringResource(Res.string.cz_badge_text)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 8.dp),
                    )
                    val glass by remember(graph) { graph.settings.flow(AppSettings.navGlassPercent) }.collectAsStateWithLifecycle()
                    val shrink by remember(graph) { graph.settings.flow(AppSettings.miniShrinkOnScroll) }.collectAsStateWithLifecycle()
                    MaqyrenSliderRow(Res.string.settings_nav_glass, glass) { v -> set { graph.settings.put(AppSettings.navGlassPercent, v) } }
                    MaqyrenToggleRow(Res.string.settings_mini_shrink, shrink) { v -> set { graph.settings.put(AppSettings.miniShrinkOnScroll, v) } }
                }
                CzPage.Effects -> {
                    MaqyrenToggleRow(Res.string.cz_progress_glow, prefs.progressGlow) { v -> set { graph.settings.put(AppSettings.progressGlow, v) } }
                    MaqyrenToggleRow(Res.string.cz_watched_line, prefs.watchedLine) { v -> set { graph.settings.put(AppSettings.watchedLine, v) } }
                    MaqyrenToggleRow(Res.string.cz_haptics, prefs.haptics) { v -> set { graph.settings.put(AppSettings.haptics, v) } }
                    MaqyrenToggleRow(Res.string.cz_liquid_glass, prefs.liquidGlass) { v -> set { graph.settings.put(AppSettings.liquidGlass, v) } }
                    MaqyrenToggleRow(Res.string.cz_download_chip, prefs.downloadChip) { v -> set { graph.settings.put(AppSettings.downloadChip, v) } }
                }
            }
        }
    }
}
