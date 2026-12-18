package io.ymusic.settings

import kotlinx.coroutines.flow.StateFlow

data class StringSetting(val key: String, val default: String)

fun SettingsStore.flow(setting: StringSetting): StateFlow<String> = string(setting.key, setting.default)

suspend fun SettingsStore.put(
    setting: StringSetting,
    value: String,
) = putString(setting.key, value)

/**
 * A multi-value string setting: a set of values kept in one key, newline-joined (values themselves
 * must not contain '\n' — BCP-47 codes, uris, etc. don't). The decoded view preserves insertion
 * order and drops blanks; an empty key reads as the empty set.
 */
data class StringSetSetting(val key: String, val default: Set<String> = emptySet())

private const val SET_DELIMITER = "\n"

fun SettingsStore.flow(setting: StringSetSetting): StateFlow<Set<String>> =
    MappedStateFlow(string(setting.key, "")) { decodeStringSet(it) }

suspend fun SettingsStore.put(
    setting: StringSetSetting,
    values: Set<String>,
) = putString(setting.key, values.joinToString(SET_DELIMITER))

internal fun decodeStringSet(raw: String): Set<String> =
    raw.split(SET_DELIMITER).filter { it.isNotBlank() }.toCollection(LinkedHashSet())

data class BoolSetting(val key: String, val default: Boolean)

fun SettingsStore.flow(setting: BoolSetting): StateFlow<Boolean> = boolean(setting.key, setting.default)

suspend fun SettingsStore.put(
    setting: BoolSetting,
    value: Boolean,
) = putBoolean(setting.key, value)

data class IntSetting(val key: String, val default: Int)

fun SettingsStore.flow(setting: IntSetting): StateFlow<Int> = int(setting.key, setting.default)

suspend fun SettingsStore.put(
    setting: IntSetting,
    value: Int,
) = putInt(setting.key, value)

/** A float setting, kept as its decimal string; an unparsable value reads as [default]. */
data class FloatSetting(val key: String, val default: Float)

fun SettingsStore.flow(setting: FloatSetting): StateFlow<Float> =
    MappedStateFlow(string(setting.key, "")) { it.toFloatOrNull() ?: setting.default }

suspend fun SettingsStore.put(
    setting: FloatSetting,
    value: Float,
) = putString(setting.key, value.toString())

/**
 * The app language, seeded on first ask: a blank read resolves [default], PERSISTS it, and returns
 * it — from then on the key is never blank and is the single source of truth for every reader (the
 * UI and the engine's settings pull alike). Shells call this once before starting the engine.
 */
suspend fun SettingsStore.ensureUiLanguage(default: () -> String): String {
    val held = string(AppSettings.uiLanguage.key, "").value
    if (held.isNotBlank()) return held
    val resolved = default()
    putString(AppSettings.uiLanguage.key, resolved)
    return resolved
}

object AppSettings {
    // The CONTENT locale (YouTube hl/gl) is deliberately absent: it lives in the engine
    // (yt/locale/apply + the engine's own ladder), not in app settings.

    /** The accent color as `RRGGBB`; empty = the default orange. */
    val themeAccent = StringSetting("theme.accent", "")

    /**
     * Whether the media SESSION metadata carries artwork — what the lock screen / system media
     * controls show (the app's own notification always carries the art). The v4 form of legacy's
     * albumArtOnLockScreen ALBUM_ART/ALBUM_ART2 trick.
     */

    /** The Quick download preset, JSON-encoded by the UI; empty = the UI's default preset. */
    val quickDownloadPreset = StringSetting("download.quickPreset", "")

    /** Video caption text size, a multiplier of the default caption font. */
    val captionScale = FloatSetting("captions.scale", 1f)

    /** Video caption text color as `RRGGBB`. */
    val captionTextColor = StringSetting("captions.textColor", "FFFFFF")

    /** Video caption box color as `RRGGBB`, drawn at [captionBackgroundOpacity]. */
    val captionBackgroundColor = StringSetting("captions.backgroundColor", "000000")
    val captionBackgroundOpacity = FloatSetting("captions.backgroundOpacity", 0.55f)

    /** Player cache size limit in MB; 0 = no cache. The cache also leaves the disk's last 100 MB free. */
    val playerCacheMaxMb = IntSetting("playerCache.maxMb", 2048)

    /** UI language override (BCP-47); empty = follow the system locale. */
    val uiLanguage = StringSetting("app.uiLanguage", "")

    /** The main section (Discover / Library / YtMusic) the app reopens on: an AppSection key, blank = none yet. */
    val lastSection = StringSetting("nav.lastSection", "")

    /** The rail's state as the user last toggled it, `true` = expanded; blank = never toggled, the window width decides. */
    val railExpanded = StringSetting("nav.railExpanded", "")

    /** The Discover tab the app reopens on: a DiscoverTab key, blank = none yet. */
    val lastDiscoverTab = StringSetting("discover.lastTab", "")

    /** Keys no build reads any more; the app deletes them at start. */
    val retiredKeys = listOf("app.lastSection", "app.lastDiscoverTab", "app.lastLibraryTab", "app.lastYtMusicTab")

    /** The codes of the caption tracks last picked anywhere (Now Playing, download pickers), most recent first. */
    val recentTranslateLanguages = StringSetSetting("captions.recentTranslateLanguages")

    /** The YT Music tab the app reopens on: a YtMusicTab key, blank = none yet. */
    val lastYtMusicTab = StringSetting("ytmusic.lastTab", "")

    /** The Library tab the app reopens on: a LibraryTab key, blank = none yet. */
    val lastLibraryTab = StringSetting("library.lastTab", "")

    /** The folder the Folders tab reopens on: its bucket id in decimal, blank = the root. */
    val libraryFoldersOpen = StringSetting("library.folders.open", "")

    /** A Library list's sort choice, `"<option index>,<1 = descending>"`; blank = the list's default. */
    fun librarySort(id: String) = StringSetting("library.sort.$id", "")

    /**
     * Fetch updates in the background as soon as they are found, so the update prompt opens ready
     * to install. On by default; the install itself always waits for the user's tap. Android and
     * desktop (iOS has no updater).
     */
    val autoDownloadUpdates = BoolSetting("update.autoDownload", true)

    /** The versionCode of the last launch (0 = none recorded), for the "updated" notice. */
    val lastRunVersionCode = IntSetting("update.lastRunVersionCode", 0)

    /**
     * The sha256 of the release whose automatic download failed. That release is never fetched
     * automatically again — the user downloads it from the update dialog — while a corrected one
     * (a new hash) is.
     */
    val updateAutoDownloadFailed = StringSetting("update.autoDownloadFailed", "")

    /** Anonymous stable device id — a random UUID minted on first launch by [anonymousDeviceId],
     *  never derived from hardware identity. Empty = unseeded. */
    val deviceId = StringSetting("telemetry.deviceId", "")

    /** The engine.js / player.js revision last loaded on this device (0 = never): reported before the bundle boots. */
    val lastLoadedEngineJsVer = IntSetting("telemetry.lastLoadedEngineJsVer", 0)
    val lastLoadedPlayerJsVer = IntSetting("telemetry.lastLoadedPlayerJsVer", 0)

    /** The versionCode a blocked native library was last reported for: one event per version, not per launch. */
    val nativeBlockReportedVersion = IntSetting("telemetry.nativeBlockReportedVersion", 0)

    /**
     * Theme: "light" | "dark" | "amoled" (dark on pure black), or empty to follow the system appearance.
     *
     * Defaults to DARK rather than to the system: this is a music app that is mostly looked at
     * while something else has the foreground, and a white sheet is the wrong default for that.
     * Following the system is still one of the choices, just not the unset one.
     */
    val theme = StringSetting("app.theme", "dark")

    /** Maqyren chrome: wavy Now Playing seekbar, glass opacity of the bottom bar (percent), mini-player shrink on scroll. */
    val wavySeekbar = BoolSetting("ui.wavySeekbar", true)
    val navGlassPercent = IntSetting("ui.navGlassPercent", 78)
    val miniShrinkOnScroll = BoolSetting("ui.miniShrinkOnScroll", true)

    /** Customization > Home and video lists (mirrors MeeTube's). */
    val homeRows = BoolSetting("ui.homeRows", false)
    val shortsOnHome = BoolSetting("ui.shortsOnHome", true)
    /** 0 original, 1 start, 2 middle, 3 end frame of the video as the thumbnail. */
    val thumbFrame = IntSetting("ui.thumbFrame", 0)
    val playlistsAsList = BoolSetting("ui.playlistsAsList", false)
    /** 0 cards, 1 list — the app-wide default; a page's own value (-1 = follow) overrides it. */
    val videoLayout = IntSetting("ui.videoLayout", 0)
    fun videoLayoutPage(pageKey: String) = IntSetting("ui.videoLayout.$pageKey", -1)
    val downloadChip = BoolSetting("ui.downloadChip", true)

    /** Customization > Tabs and bars / Effects (from MeeTube). */
    val homeChips = BoolSetting("ui.homeChips", true)
    val tabNames = BoolSetting("ui.tabNames", true)
    val topBadge = BoolSetting("ui.topBadge", true)
    val badgeText = StringSetting("ui.badgeText", "YMUSIC V-KRUZENLAB")
    val liquidGlass = BoolSetting("ui.liquidGlass", true)
    /** 0 default, 1 minimal (compact capsule), 2 minimal 2 (no picture), 3 disabled (no mini player). */
    val miniType = IntSetting("ui.miniType", 0)
    /** On: the bottom bar always shows. Off: it hides while the page scrolls down. */
    val fixedNav = BoolSetting("ui.fixedNav", true)
    val progressGlow = BoolSetting("ui.progressGlow", true)
    val tabGlow = BoolSetting("ui.tabGlow", true)
    val watchedLine = BoolSetting("ui.watchedLine", true)
    val haptics = BoolSetting("ui.haptics", true)

    /** Home Shorts shelf: 0 grid 2x2, 1 horizontal list, 2 vertical list (on/off is [shortsOnHome]). */
    val shortsShelfMode = IntSetting("ui.shortsShelfMode", 0)
    val showBottomNav = BoolSetting("ui.showBottomNav", true)
    /** Bottom bar as icons only, tighter. */
    val navCompact = BoolSetting("ui.navCompact", false)
    /** Mini players float freely (draggable, edge-docking) instead of sitting above the bottom bar. */
    val miniFloating = BoolSetting("ui.miniFloating", true)
    /** Light / dark for the Nexora themes: 0 follow the system, 1 light, 2 dark. */
    val nexoraMode = IntSetting("ui.nexoraMode", 0)
    /** Nexora theme ids the user deleted from the picker (comma separated); "Restore" empties it. */
    val hiddenThemes = StringSetting("ui.hiddenThemes", "")
    /** Home "algorithm": interests the feed is steered by, one per line (empty = the normal feed). */
    val algoInterests = StringSetting("ui.algoInterests", "")
    /** Mini player model: 0 capsule, 1 rounded box, 2 flat bar, 3 bubble. */
    val miniStyle = IntSetting("ui.miniStyle", 0)
    /** Now Playing transport controls in Material style with press / play-pause animations. */
    val materialPlayer = BoolSetting("ui.materialPlayer", true)
    /** Shorts: when a Short ends the pager scrolls to the next one by itself (off: the Short loops). */
    val shortsAutoScroll = BoolSetting("ui.shortsAutoScroll", false)
    /** Shorts: the screen stays on while the Shorts tab is open. */
    val shortsKeepOn = BoolSetting("ui.shortsKeepOn", false)
    /** Liquid-glass motion: the glass surfaces slowly melt and drip, and every press / open / close springs. */
    val liquidAnim = BoolSetting("ui.liquidAnim", true)

    /** PO token providers: auto = fail over to the next enabled provider and rotate the active one once a day. */
    val poTokenAuto = BoolSetting("po.auto", true)
    /** BotGuard failed during playback: load the track again by itself (up to 3 times). */
    val poRetryOnFail = BoolSetting("po.retryOnFail", true)
    /** On such a retry continue from where it stopped (off: start the track from the beginning). */
    val poRetryResume = BoolSetting("po.retryResume", true)
    /** On such a retry mint a NEW token with another provider (off: same provider, fresh BotGuard run). */
    val poRetrySwitch = BoolSetting("po.retrySwitch", true)
    /** Enabled provider ids, comma separated (see PoTokenIds). */
    val poTokenProviders = StringSetting("po.providers", "engine,webview")
    /** The provider tried first (set by hand, by the daily rotation, or by a failover). */
    val poTokenActive = StringSetting("po.active", "engine")
    /** Extra cloud / bgutil-style servers added by the user, one URL per line. */
    val poTokenCustomUrls = StringSetting("po.customUrls", "")
    /** Epoch day of the last daily rotation (0 = never). */
    val poTokenRotationDay = IntSetting("po.rotationDay", 0)
    /** Scheduled change of the active PO-token provider: every N minutes / hours / days, each with its own checkbox. */
    val poRotMinOn = BoolSetting("po.rotMinOn", false)
    val poRotMinEvery = IntSetting("po.rotMinEvery", 30)
    val poRotHourOn = BoolSetting("po.rotHourOn", false)
    val poRotHourEvery = IntSetting("po.rotHourEvery", 6)
    val poRotDayOn = BoolSetting("po.rotDayOn", true)
    val poRotDayEvery = IntSetting("po.rotDayEvery", 1)
    /** Off: providers take turns in the built-in order. On: in the order the user arranged (Naik buttons). */
    val poRotCustomOrder = BoolSetting("po.rotCustomOrder", false)
    /** Epoch millis of the last scheduled change (a string: there is no Long setting). */
    val poRotLastAt = StringSetting("po.rotLastAt", "0")

    /**
     * Whether anonymous crash reports may be sent. Default OFF — reporting must never start before
     * the user said yes in Settings.
     */
    val crashReports = BoolSetting("telemetry.crashReports", true)

    /**
     * Whether anonymous usage stats (app opens and the like) may be sent. Default OFF, same
     * contract as [crashReports]: nothing is ever sent before the user said yes.
     */
    val stats = BoolSetting("telemetry.stats", true)

    /**
     * Enter picture-in-picture when the OS asks (Home / app switch) while Now Playing or
     * fullscreen video is up. Off: going to background drops to AudioOnly until the app returns.
     */
    val enablePip = BoolSetting("playback.enablePip", true)

    /**
     * Android: publish the audio session to equalizer apps (AudioEffect control-session broadcasts)
     * and bypass the in-app equalizer. Ignored on shells that don't offer it.
     */
    val systemAudioEffects = BoolSetting("playback.systemAudioEffects", true)

    /**
     * Android: when other audio pauses playback — [AUDIO_FOCUS_APPS] (default) follows audio focus
     * and pauses whenever another app plays, [AUDIO_FOCUS_CALLS] pauses only for phone calls.
     */
    val audioFocus = StringSetting("playback.audioFocus", AUDIO_FOCUS_APPS)
    const val AUDIO_FOCUS_CALLS = "calls"
    const val AUDIO_FOCUS_APPS = "apps"

    /** The sleep-timer dialog's last chosen duration, its starting value next time. */
    val sleepTimerMinutes = IntSetting("playback.sleepTimerMinutes", 30)

    /**
     * Where finished downloads are written — a media-store bucket uri (the folder is also a Library
     * bucket, since downloads land inside the local library). Empty = not chosen yet: the download
     * flow asks the user to pick a folder before the first download.
     */
    val downloadLocation = StringSetting("download.location", "")

    /**
     * Skip SponsorBlock segments on YouTube items. Default on; a per-video whitelist still
     * excludes individual videos.
     */
    val sponsorBlockEnabled = BoolSetting("playback.sponsorBlock", true)

    /**
     * SponsorBlock categories that are skipped, comma-separated keys. Segments of a known category
     * missing here are dropped; a category the service sends that this build does not know passes.
     */
    val sponsorBlockCategories = StringSetting(
        "playback.sponsorBlock.categories",
        "sponsor,selfpromo,interaction,music_offtopic",
    )

    /**
     * Attach a PO token to YouTube playback and download requests. Off: the engine answers an empty
     * token, so googlevideo may stop playback. player.js reads this key over the settings protocol,
     * at the start of a player session.
     */
    val poTokenEnabled = BoolSetting("playback.poToken", true)

    /**
     * YouTube's Stable volume: playback applies the loudness gain (streams, and files whose measured gain
     * was stored) and picks YouTube's dynamic-range-compressed track. Downloads and scans store the gain
     * either way. player.js reads this key over the settings protocol.
     */
    val stableVolume = BoolSetting("playback.stableVolume", true)

    /**
     * Overlay pictures-per-second on the Now Playing / fullscreen video hole.
     * Off by default. Sampling runs only while that hole is composed, the window is focused,
     * and playWhenReady is true.
     */
    val showFps = BoolSetting("debug.showFps", false)
}
