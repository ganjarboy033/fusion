package io.ymusic.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The per-page Cards / List getter: a page's own choice never reads another page's value. */
class CustomizeLayoutTest {
    private fun prefs(global: Int, vararg own: Pair<VideoPage, Int>) =
        CustomizePrefs(videoLayout = global, perPage = own.associate { it.first.key to it.second })

    @Test
    fun ownChoiceWinsOverTheAppWideValue() {
        val p = prefs(global = CustomizePrefs.LAYOUT_LIST, VideoPage.Search to CustomizePrefs.LAYOUT_CARDS)
        assertEquals(VideoLayoutMode.Cards, p.layoutFor(VideoPage.Search))
        assertEquals(VideoLayoutMode.List, p.layoutFor(VideoPage.Channels)) // follows the app-wide List
    }

    @Test
    fun pagesAreIndependentOfHome() {
        val p = prefs(
            global = CustomizePrefs.LAYOUT_CARDS,
            VideoPage.Home to CustomizePrefs.LAYOUT_LIST,
            VideoPage.Library to CustomizePrefs.LAYOUT_CARDS,
            VideoPage.Playlists to CustomizePrefs.LAYOUT_LIST,
        )
        assertEquals(VideoLayoutMode.List, p.layoutFor(VideoPage.Home))
        assertEquals(VideoLayoutMode.Cards, p.layoutFor(VideoPage.Library))
        assertEquals(VideoLayoutMode.List, p.layoutFor(VideoPage.Playlists))
        assertEquals(VideoLayoutMode.Cards, p.layoutFor(VideoPage.Channels)) // no entry -> app-wide Cards
    }

    @Test
    fun sameAsAllPagesFollowsTheAppWideValueOnly() {
        val p = prefs(global = CustomizePrefs.LAYOUT_LIST, VideoPage.Home to CustomizePrefs.LAYOUT_CARDS, VideoPage.Search to CustomizePrefs.FOLLOW)
        assertEquals(VideoLayoutMode.List, p.layoutFor(VideoPage.Search)) // not Home's Cards
        assertNull(p.ownChoiceFor(VideoPage.Search))
        assertEquals(VideoLayoutMode.List, p.layoutFor(VideoPage.Other))
    }

    @Test
    fun genericFeedsAreClassified() {
        assertEquals(VideoPage.Playlists, videoPageForFeed("/feed/watch_later", null))
        assertEquals(VideoPage.Playlists, videoPageForFeed("/feed/x", "Disukai"))
        assertEquals(VideoPage.Library, videoPageForFeed("/feed/history", "Riwayat"))
    }
}
