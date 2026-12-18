package io.ymusic.ui

/**
 * PO token providers. The app mints the content PO token for a video through ONE of several providers; this file
 * is the part shared with the settings screen (ids, labels, parsing). The router that actually tries them, fails
 * over and rotates daily is Android-only (androidApp/potoken/PoTokenRouter.kt) and plugs in through [PoTokenRouting].
 */
interface PoTokenRouting {
    /** Mints a content PO token for [videoId]; [engine] is the built-in (BotGuard in the JS engine) minter. */
    suspend fun mint(videoId: String, engine: suspend () -> String): String

    /** Makes the next enabled provider the active one (a retry after BotGuard failed); its label, or null when there is none. */
    suspend fun switchProvider(): String? = null
}

/** The platform's router, set once at start-up; the playback recovery asks it to switch provider. */
var activePoTokenRouting: PoTokenRouting? = null

object PoTokenIds {
    /** Built-in minter: BotGuard in the app's JS engine (the default). */
    const val ENGINE = "engine"

    /** Android WebView BotGuard minter. */
    const val WEBVIEW = "webview"

    /** The cloud server listed in the MeeTube PO-token pack (a LAN address — works only on that network). */
    const val CLOUD_PACK = "cloud_pack"

    /** A user-added cloud server: "cloud:<url>". */
    const val CUSTOM_PREFIX = "cloud:"

    const val PACK_URL = "http://192.168.31.61:4416"
}

class PoTokenProviderEntry(val id: String, val label: String, val note: String, val removable: Boolean = false)

fun parseIdList(csv: String): List<String> = csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

fun parseUrlLines(text: String): List<String> =
    text.lines().map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") }.distinct()

fun poTokenProviderEntries(customUrls: String): List<PoTokenProviderEntry> = buildList {
    add(PoTokenProviderEntry(PoTokenIds.ENGINE, "Bawaan (mesin BotGuard internal)", "Default; dipakai juga untuk pemutaran."))
    add(PoTokenProviderEntry(PoTokenIds.WEBVIEW, "WebView BotGuard (Android)", "Pembuat token lewat WebView sistem."))
    add(PoTokenProviderEntry(PoTokenIds.CLOUD_PACK, "Server cloud paket MeeTube", "${PoTokenIds.PACK_URL} — alamat jaringan lokal; hanya jalan di jaringan itu."))
    parseUrlLines(customUrls).forEach { url ->
        add(PoTokenProviderEntry(PoTokenIds.CUSTOM_PREFIX + url, "Server cloud: " + url.removePrefix("https://").removePrefix("http://"), url, removable = true))
    }
}

/** Shows a short toast on platforms that have one; else falls back to [fallback] (the in-app snackbar). */
var platformToast: ((String) -> Unit)? = null

fun showToast(message: String, fallback: (String) -> Unit) {
    val toast = platformToast
    if (toast != null) toast(message) else fallback(message)
}
