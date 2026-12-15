package io.ymusic.android.potoken

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import io.ymusic.settings.AppSettings
import io.ymusic.settings.SettingsStore
import io.ymusic.settings.flow
import io.ymusic.settings.put
import io.ymusic.ui.PoTokenIds
import io.ymusic.ui.PoTokenRouting
import io.ymusic.ui.parseIdList
import io.ymusic.ui.parseUrlLines
import io.ymusic.ui.poTokenProviderEntries
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/**
 * Chooses WHICH provider mints the content PO token and keeps that choice healthy:
 *  - providers: the built-in engine, the Android WebView minter, the MeeTube-pack cloud server, and any number of
 *    cloud servers the user adds; each has a checkbox in Settings (`AppSettings.poTokenProviders`);
 *  - auto mode: the active provider is tried first and, when it fails, the next enabled ones in turn — the one
 *    that works becomes active (toast: "Pindah otomatis ke ..."); once a day the active provider also rotates to
 *    the next enabled one (toast: "PO token harian: ...");
 *  - manual mode: only the provider the user picked is used, no failover.
 * Every change of the active provider shows a toast.
 */
class PoTokenRouter(
    private val context: Context,
    private val settings: SettingsStore,
    private val webView: WebViewPoTokenSource,
) : PoTokenRouting {

    private val main = Handler(Looper.getMainLooper())
    private val lock = Mutex()

    fun toast(message: String) {
        main.post { Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show() }
    }

    private fun customUrls(): String = settings.flow(AppSettings.poTokenCustomUrls).value

    private fun label(id: String): String =
        poTokenProviderEntries(customUrls()).firstOrNull { it.id == id }?.label ?: id

    /** Enabled providers that still exist (a removed custom server drops out); never empty. */
    private fun enabled(): List<String> {
        val known = poTokenProviderEntries(customUrls()).map { it.id }.toSet()
        return parseIdList(settings.flow(AppSettings.poTokenProviders).value).filter { it in known }.ifEmpty { listOf(PoTokenIds.ENGINE) }
    }

    private suspend fun activeProvider(enabled: List<String>): String {
        val current = settings.flow(AppSettings.poTokenActive).value
        if (current in enabled) return current
        val first = enabled.first()
        settings.put(AppSettings.poTokenActive, first)
        return first
    }

    /** Once a day (auto mode): move the active provider to the next enabled one, built-in ones included. */
    suspend fun rotateIfDue() = lock.withLock {
        if (!settings.flow(AppSettings.poTokenAuto).value) return@withLock
        val today = (System.currentTimeMillis() / 86_400_000L).toInt()
        val last = settings.flow(AppSettings.poTokenRotationDay).value
        if (last == today) return@withLock
        settings.put(AppSettings.poTokenRotationDay, today)
        if (last == 0) return@withLock // first run: just start the clock
        val enabled = enabled()
        if (enabled.size < 2) return@withLock
        val active = activeProvider(enabled)
        val next = enabled[(enabled.indexOf(active) + 1) % enabled.size]
        settings.put(AppSettings.poTokenActive, next)
        toast("PO token harian: " + label(next))
    }

    override suspend fun mint(videoId: String, engine: suspend () -> String): String {
        rotateIfDue()
        val enabled = enabled()
        val active = activeProvider(enabled)
        val auto = settings.flow(AppSettings.poTokenAuto).value
        val order = if (auto) listOf(active) + enabled.filter { it != active } else listOf(active)
        var failure: Exception? = null
        for (id in order) {
            try {
                val token = withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { mintWith(id, videoId, engine) }
                if (token.isNullOrBlank()) {
                    failure = failure ?: IllegalStateException("${label(id)}: tidak ada token")
                    continue
                }
                if (id != active) {
                    settings.put(AppSettings.poTokenActive, id)
                    toast("PO token pindah otomatis ke " + label(id))
                }
                return token
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                failure = e
            }
        }
        throw failure ?: IllegalStateException("no PO token provider")
    }

    private suspend fun mintWith(id: String, videoId: String, engine: suspend () -> String): String? = when {
        id == PoTokenIds.ENGINE -> engine()
        id == PoTokenIds.WEBVIEW -> webView.mint(videoId)
        id == PoTokenIds.CLOUD_PACK -> cloud(PoTokenIds.PACK_URL, videoId)
        id.startsWith(PoTokenIds.CUSTOM_PREFIX) -> cloud(id.removePrefix(PoTokenIds.CUSTOM_PREFIX), videoId)
        else -> null
    }

    /**
     * `GET <server>?content_binding=<videoId>` → `{"poToken": "...", "contentBinding": "...", "expiresAt": ...}`,
     * the shape the MeeTube cloud service uses. A URL that already carries a query string just gets the binding appended.
     */
    private suspend fun cloud(base: String, videoId: String): String? = withContext(Dispatchers.IO) {
        val separator = if ('?' in base) '&' else '?'
        val connection = URL(base + separator + "content_binding=" + URLEncoder.encode(videoId, "UTF-8")).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            json.optString("poToken").ifBlank { json.optString("po_token") }.ifBlank { null }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val PROVIDER_TIMEOUT_MS = 30_000L
    }
}
