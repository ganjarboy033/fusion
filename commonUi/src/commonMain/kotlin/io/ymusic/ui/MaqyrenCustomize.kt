package io.ymusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import io.ymusic.ui.resources.po_active
import io.ymusic.ui.resources.po_add
import io.ymusic.ui.resources.po_add_label
import io.ymusic.ui.resources.po_auto
import io.ymusic.ui.resources.po_auto_hint
import io.ymusic.ui.resources.po_master
import io.ymusic.ui.resources.po_providers
import io.ymusic.ui.resources.po_remove
import io.ymusic.ui.resources.po_toast_active
import io.ymusic.ui.resources.po_toast_auto_off
import io.ymusic.ui.resources.po_toast_auto_on
import io.ymusic.ui.resources.po_toast_bad_url
import io.ymusic.ui.resources.po_toast_disabled
import io.ymusic.ui.resources.po_toast_enabled
import io.ymusic.ui.resources.po_toast_min_one
import io.ymusic.ui.resources.po_toast_off
import io.ymusic.ui.resources.po_toast_on
import io.ymusic.ui.resources.po_use
import io.ymusic.ui.resources.cz_potoken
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
import io.ymusic.ui.resources.cz_liquid_anim
import io.ymusic.ui.resources.cz_shorts_keepon
import io.ymusic.ui.resources.algo_add
import io.ymusic.ui.resources.cz_style_vinyl
import io.ymusic.ui.resources.cz_style_card
import io.ymusic.ui.resources.cz_style_neon
import io.ymusic.ui.resources.cz_style_text
import io.ymusic.ui.resources.cz_algo
import io.ymusic.ui.resources.algo_hint
import io.ymusic.ui.resources.algo_field
import io.ymusic.ui.resources.algo_placeholder
import io.ymusic.ui.resources.algo_save
import io.ymusic.ui.resources.algo_delete
import io.ymusic.ui.resources.algo_saved
import io.ymusic.ui.resources.algo_deleted
import io.ymusic.ui.resources.po_retry_title
import io.ymusic.ui.resources.po_rot_title
import io.ymusic.ui.resources.po_rot_every
import io.ymusic.ui.resources.po_rot_min
import io.ymusic.ui.resources.po_rot_hour
import io.ymusic.ui.resources.po_rot_day
import io.ymusic.ui.resources.po_rot_round
import io.ymusic.ui.resources.po_rot_custom
import io.ymusic.ui.resources.po_rot_hint
import io.ymusic.ui.resources.po_move_up
import io.ymusic.ui.resources.po_retry_on
import io.ymusic.ui.resources.po_retry_resume
import io.ymusic.ui.resources.po_retry_switch
import io.ymusic.ui.resources.cz_shorts_autoscroll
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
import org.jetbrains.compose.resources.getString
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
    val badgeText: String = "YMUSIC V-KRUZENLAB",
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
    val shortsAutoScroll: Boolean = false,
    val liquidAnim: Boolean = true,
    val shortsKeepOn: Boolean = false,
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
    val shortsAuto by remember(graph) { graph.settings.flow(AppSettings.shortsAutoScroll) }.collectAsStateWithLifecycle()
    val liquidAnim by remember(graph) { graph.settings.flow(AppSettings.liquidAnim) }.collectAsStateWithLifecycle()
    val shortsKeepOn by remember(graph) { graph.settings.flow(AppSettings.shortsKeepOn) }.collectAsStateWithLifecycle()
    val perPage = VideoPage.entries.filter { it != VideoPage.Other }.associate { p ->
        val v by remember(graph) { graph.settings.flow(AppSettings.videoLayoutPage(p.key)) }.collectAsStateWithLifecycle()
        p.key to v
    }
    return CustomizePrefs(rows, shorts, frame, plist, layout, perPage, dl, chips, names, badge, badgeText.let { if (it == "MAQYREN x YMUSIC") "YMUSIC V-KRUZENLAB" else it }, liquid, miniType.coerceIn(0, 3), fixedNav, progressGlow, tabGlow, watchedLine, haptics, shelfMode.coerceIn(0, 2), showNav, navCompact, miniFloating, miniStyle.coerceIn(0, 7), materialPlayer, shortsAuto, liquidAnim, shortsKeepOn)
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

private enum class CzPage { Hub, Theme, HomeLists, Watch, Tabs, Effects, PoToken, Algo }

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
        CzPage.PoToken -> Res.string.cz_potoken
        CzPage.Algo -> Res.string.cz_algo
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
                    HubRow(Res.string.cz_potoken, null) { page = CzPage.PoToken }
                    HubRow(Res.string.cz_algo, null) { page = CzPage.Algo }
                }
                CzPage.Theme -> {
                    val theme by remember(graph) { graph.settings.flow(AppSettings.theme) }.collectAsStateWithLifecycle()
                    ThemeRow(theme) { v -> set { graph.settings.put(AppSettings.theme, v) } }
                    Text(
                        stringResource(Res.string.cz_nexora_title),
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
                        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 10.dp),
                    )
                    val hiddenThemes by remember(graph) { graph.settings.flow(AppSettings.hiddenThemes) }.collectAsStateWithLifecycle()
                    NexoraThemePicker(
                        current = theme,
                        hiddenCsv = hiddenThemes,
                        onHide = { id -> set { graph.settings.put(AppSettings.hiddenThemes, (parseIdList(hiddenThemes) + id).distinct().joinToString(",")) } },
                        onRestore = { set { graph.settings.put(AppSettings.hiddenThemes, "") } },
                    ) { v -> set { graph.settings.put(AppSettings.theme, v) } }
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
                        listOf(
                            Res.string.cz_style_capsule, Res.string.cz_style_box, Res.string.cz_style_bar, Res.string.cz_style_bubble,
                            Res.string.cz_style_vinyl, Res.string.cz_style_card, Res.string.cz_style_neon, Res.string.cz_style_text,
                        ),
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
                CzPage.PoToken -> PoTokenPage(graph)
                CzPage.Algo -> AlgoPage(graph)
                CzPage.Effects -> {
                    MaqyrenToggleRow(Res.string.cz_progress_glow, prefs.progressGlow) { v -> set { graph.settings.put(AppSettings.progressGlow, v) } }
                    MaqyrenToggleRow(Res.string.cz_watched_line, prefs.watchedLine) { v -> set { graph.settings.put(AppSettings.watchedLine, v) } }
                    MaqyrenToggleRow(Res.string.cz_haptics, prefs.haptics) { v -> set { graph.settings.put(AppSettings.haptics, v) } }
                    MaqyrenToggleRow(Res.string.cz_liquid_glass, prefs.liquidGlass) { v -> set { graph.settings.put(AppSettings.liquidGlass, v) } }
                    MaqyrenToggleRow(Res.string.cz_liquid_anim, prefs.liquidAnim) { v -> set { graph.settings.put(AppSettings.liquidAnim, v) } }
                    MaqyrenToggleRow(Res.string.cz_shorts_autoscroll, prefs.shortsAutoScroll) { v -> set { graph.settings.put(AppSettings.shortsAutoScroll, v) } }
                    MaqyrenToggleRow(Res.string.cz_shorts_keepon, prefs.shortsKeepOn) { v -> set { graph.settings.put(AppSettings.shortsKeepOn, v) } }
                    MaqyrenToggleRow(Res.string.cz_download_chip, prefs.downloadChip) { v -> set { graph.settings.put(AppSettings.downloadChip, v) } }
                }
            }
        }
    }
}

internal const val ALGO_SLOTS = 10

/** The interests the Home feed is steered by (non-empty lines of `AppSettings.algoInterests`). */
internal fun algoInterestsOf(raw: String): List<String> =
    raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(ALGO_SLOTS)

/**
 * Settings > Customization > Home algorithm. Each field is one interest with its own Save and Remove; "+" adds a
 * field (up to [ALGO_SLOTS]). What is saved becomes shelves on Home; with every field empty Home stays the default feed.
 */
@Composable
private fun AlgoPage(graph: AppGraph) {
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val raw by remember(graph) { graph.settings.flow(AppSettings.algoInterests) }.collectAsStateWithLifecycle()
    val saved = raw.split('\n').map { it.trim() }
    var rowCount by remember { mutableStateOf(maxOf(1, saved.indexOfLast { it.isNotEmpty() } + 1)) }
    fun write(next: List<String>, toast: suspend () -> String) {
        scope.launch {
            graph.settings.put(AppSettings.algoInterests, next.joinToString("\n"))
            showToast(toast(), snackbar)
        }
    }
    Text(
        stringResource(Res.string.algo_hint),
        style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 8.dp),
    )
    for (i in 0 until rowCount) {
        val current = saved.getOrNull(i).orEmpty()
        var draft by remember(i, current) { mutableStateOf(current) }
        Column(Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 6.dp)) {
            androidx.compose.material3.OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.replace("\n", " ").take(60) },
                singleLine = true,
                label = { Text(stringResource(Res.string.algo_field, i + 1)) },
                placeholder = { Text(stringResource(Res.string.algo_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val next = List(rowCount) { saved.getOrNull(it).orEmpty() }.toMutableList()
                        next[i] = draft.trim()
                        write(next) { getString(Res.string.algo_saved) }
                    },
                    enabled = draft.trim() != current,
                    modifier = Modifier.liquidPress(),
                ) { Text(stringResource(Res.string.algo_save)) }
                // Remove: the field goes away (the ones below move up); the last field is only cleared.
                androidx.compose.material3.TextButton(
                    onClick = {
                        val next = List(rowCount) { saved.getOrNull(it).orEmpty() }.toMutableList()
                        if (rowCount > 1) {
                            next.removeAt(i)
                            rowCount -= 1
                        } else {
                            next[0] = ""
                            draft = ""
                        }
                        write(next) { getString(Res.string.algo_deleted) }
                    },
                    enabled = rowCount > 1 || current.isNotEmpty() || draft.isNotEmpty(),
                    modifier = Modifier.liquidPress(),
                ) { Text(stringResource(Res.string.algo_delete)) }
            }
        }
    }
    if (rowCount < ALGO_SLOTS) {
        androidx.compose.material3.TextButton(
            onClick = { rowCount += 1 },
            modifier = Modifier.padding(horizontal = 8.dp).liquidPress(),
        ) { Text("+  " + stringResource(Res.string.algo_add)) }
    }
}

/**
 * Settings > Customization > PO Token: the master switch, automatic / manual mode, a checkbox per provider
 * (built-in engine, WebView, the MeeTube-pack cloud server and any server added here) and a "use" button that picks
 * the active one by hand. Every change shows a toast.
 */
@Composable
private fun PoTokenPage(graph: AppGraph) {
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val master by remember(graph) { graph.settings.flow(AppSettings.poTokenEnabled) }.collectAsStateWithLifecycle()
    val auto by remember(graph) { graph.settings.flow(AppSettings.poTokenAuto) }.collectAsStateWithLifecycle()
    val providersCsv by remember(graph) { graph.settings.flow(AppSettings.poTokenProviders) }.collectAsStateWithLifecycle()
    val active by remember(graph) { graph.settings.flow(AppSettings.poTokenActive) }.collectAsStateWithLifecycle()
    val customUrls by remember(graph) { graph.settings.flow(AppSettings.poTokenCustomUrls) }.collectAsStateWithLifecycle()
    val entries = poTokenProviderEntries(customUrls)
    val enabled = parseIdList(providersCsv).ifEmpty { listOf(PoTokenIds.ENGINE) }
    fun toast(message: suspend () -> String) { scope.launch { showToast(message(), snackbar) } }

    MaqyrenToggleRow(Res.string.po_master, master) { on ->
        scope.launch {
            graph.settings.put(AppSettings.poTokenEnabled, on)
            showToast(getString(if (on) Res.string.po_toast_on else Res.string.po_toast_off), snackbar)
        }
    }
    MaqyrenToggleRow(Res.string.po_auto, auto) { on ->
        scope.launch {
            graph.settings.put(AppSettings.poTokenAuto, on)
            showToast(getString(if (on) Res.string.po_toast_auto_on else Res.string.po_toast_auto_off), snackbar)
        }
    }
    Text(
        stringResource(Res.string.po_auto_hint),
        style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 2.dp),
    )
    val retry by remember(graph) { graph.settings.flow(AppSettings.poRetryOnFail) }.collectAsStateWithLifecycle()
    val resume by remember(graph) { graph.settings.flow(AppSettings.poRetryResume) }.collectAsStateWithLifecycle()
    val switch by remember(graph) { graph.settings.flow(AppSettings.poRetrySwitch) }.collectAsStateWithLifecycle()
    Text(
        stringResource(Res.string.po_retry_title),
        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 12.dp),
    )
    @Composable
    fun CheckRow(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
            Text(label, style = TextStyle(fontSize = 14.sp, color = if (enabled) DesignColors.Ink else DesignColors.InkSecondary), modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
        }
    }
    CheckRow(stringResource(Res.string.po_retry_on), retry) { v -> scope.launch { graph.settings.put(AppSettings.poRetryOnFail, v) } }
    CheckRow(stringResource(Res.string.po_retry_resume), resume, retry) { v -> scope.launch { graph.settings.put(AppSettings.poRetryResume, v) } }
    CheckRow(stringResource(Res.string.po_retry_switch), switch, retry) { v -> scope.launch { graph.settings.put(AppSettings.poRetrySwitch, v) } }
    // Scheduled change of the active provider: every N minutes / hours / days (each its own checkbox), in turn or in custom order.
    val rotMinOn by remember(graph) { graph.settings.flow(AppSettings.poRotMinOn) }.collectAsStateWithLifecycle()
    val rotMin by remember(graph) { graph.settings.flow(AppSettings.poRotMinEvery) }.collectAsStateWithLifecycle()
    val rotHourOn by remember(graph) { graph.settings.flow(AppSettings.poRotHourOn) }.collectAsStateWithLifecycle()
    val rotHour by remember(graph) { graph.settings.flow(AppSettings.poRotHourEvery) }.collectAsStateWithLifecycle()
    val rotDayOn by remember(graph) { graph.settings.flow(AppSettings.poRotDayOn) }.collectAsStateWithLifecycle()
    val rotDay by remember(graph) { graph.settings.flow(AppSettings.poRotDayEvery) }.collectAsStateWithLifecycle()
    val customOrder by remember(graph) { graph.settings.flow(AppSettings.poRotCustomOrder) }.collectAsStateWithLifecycle()
    Text(
        stringResource(Res.string.po_rot_title),
        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 12.dp),
    )
    @Composable
    fun IntervalRow(on: Boolean, every: Int, unit: String, onOn: (Boolean) -> Unit, onEvery: (Int) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Checkbox(checked = on, onCheckedChange = onOn)
            Text(stringResource(Res.string.po_rot_every), style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink))
            var text by remember(every) { mutableStateOf(every.toString()) }
            androidx.compose.material3.OutlinedTextField(
                value = text,
                onValueChange = { v ->
                    val digits = v.filter { it.isDigit() }.take(3)
                    text = digits
                    digits.toIntOrNull()?.takeIf { it > 0 }?.let(onEvery)
                },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.width(84.dp).padding(horizontal = 8.dp),
            )
            Text(unit, style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink))
        }
    }
    IntervalRow(rotMinOn, rotMin, stringResource(Res.string.po_rot_min), { v -> scope.launch { graph.settings.put(AppSettings.poRotMinOn, v) } }) { n -> scope.launch { graph.settings.put(AppSettings.poRotMinEvery, n) } }
    IntervalRow(rotHourOn, rotHour, stringResource(Res.string.po_rot_hour), { v -> scope.launch { graph.settings.put(AppSettings.poRotHourOn, v) } }) { n -> scope.launch { graph.settings.put(AppSettings.poRotHourEvery, n) } }
    IntervalRow(rotDayOn, rotDay, stringResource(Res.string.po_rot_day), { v -> scope.launch { graph.settings.put(AppSettings.poRotDayOn, v) } }) { n -> scope.launch { graph.settings.put(AppSettings.poRotDayEvery, n) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Checkbox(checked = !customOrder, onCheckedChange = { scope.launch { graph.settings.put(AppSettings.poRotCustomOrder, false) } })
        Text(stringResource(Res.string.po_rot_round), style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink), modifier = Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Checkbox(checked = customOrder, onCheckedChange = { scope.launch { graph.settings.put(AppSettings.poRotCustomOrder, true) } })
        Text(stringResource(Res.string.po_rot_custom), style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink), modifier = Modifier.weight(1f))
    }
    Text(
        stringResource(Res.string.po_rot_hint),
        style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 2.dp),
    )
    Text(
        stringResource(Res.string.po_providers),
        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Ink),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 12.dp),
    )
    entries.forEach { e ->
        val on = e.id in enabled
        val isActive = e.id == active && on
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Checkbox(
                checked = on,
                onCheckedChange = { checked ->
                    val next = if (checked) (enabled + e.id).distinct() else enabled - e.id
                    if (next.isEmpty()) {
                        toast { getString(Res.string.po_toast_min_one) }
                    } else {
                        scope.launch {
                            graph.settings.put(AppSettings.poTokenProviders, next.joinToString(","))
                            if (!checked && e.id == active) graph.settings.put(AppSettings.poTokenActive, next.first())
                            showToast(getString(if (checked) Res.string.po_toast_enabled else Res.string.po_toast_disabled, e.label), snackbar)
                        }
                    }
                },
            )
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(e.label, style = TextStyle(fontSize = 14.sp, color = DesignColors.Ink))
                Text(e.note, style = TextStyle(fontSize = 11.sp, color = DesignColors.InkSecondary))
            }
            if (customOrder && on && enabled.indexOf(e.id) > 0) {
                Text(
                    stringResource(Res.string.po_move_up),
                    style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        scope.launch {
                            val at = enabled.indexOf(e.id)
                            val moved = enabled.toMutableList().also { it.add(at - 1, it.removeAt(at)) }
                            graph.settings.put(AppSettings.poTokenProviders, moved.joinToString(","))
                        }
                    }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            if (isActive) {
                Text(stringResource(Res.string.po_active), style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DesignColors.Accent))
            } else if (on) {
                Text(
                    stringResource(Res.string.po_use),
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Accent),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        scope.launch {
                            graph.settings.put(AppSettings.poTokenActive, e.id)
                            showToast(getString(Res.string.po_toast_active, e.label), snackbar)
                        }
                    }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            if (e.removable) {
                Text(
                    stringResource(Res.string.po_remove),
                    style = TextStyle(fontSize = 12.sp, color = DesignColors.InkSecondary),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        scope.launch {
                            val url = e.id.removePrefix(PoTokenIds.CUSTOM_PREFIX)
                            graph.settings.put(AppSettings.poTokenCustomUrls, parseUrlLines(customUrls).filter { it != url }.joinToString("\n"))
                            val kept = enabled.filter { it != e.id }.ifEmpty { listOf(PoTokenIds.ENGINE) }
                            graph.settings.put(AppSettings.poTokenProviders, kept.joinToString(","))
                            if (active == e.id) graph.settings.put(AppSettings.poTokenActive, kept.first())
                        }
                    }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
    var newUrl by remember { mutableStateOf("") }
    androidx.compose.material3.OutlinedTextField(
        value = newUrl,
        onValueChange = { newUrl = it },
        label = { Text(stringResource(Res.string.po_add_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 8.dp),
    )
    Text(
        stringResource(Res.string.po_add),
        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Accent),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 4.dp)
            .clip(RoundedCornerShape(50)).clickable {
                val url = newUrl.trim().trimEnd('/')
                if (parseUrlLines(url).isEmpty()) {
                    toast { getString(Res.string.po_toast_bad_url) }
                } else {
                    scope.launch {
                        val urls = (parseUrlLines(customUrls) + url).distinct()
                        graph.settings.put(AppSettings.poTokenCustomUrls, urls.joinToString("\n"))
                        graph.settings.put(AppSettings.poTokenProviders, (enabled + (PoTokenIds.CUSTOM_PREFIX + url)).distinct().joinToString(","))
                        showToast(getString(Res.string.po_toast_enabled, url), snackbar)
                        newUrl = ""
                    }
                }
            }.padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
