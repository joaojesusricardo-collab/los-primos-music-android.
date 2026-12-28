package com.zionhuang.innertube

import com.zionhuang.innertube.models.AlbumItem
import com.zionhuang.innertube.models.ArtistItem
import com.zionhuang.innertube.models.PlaylistItem
import com.zionhuang.innertube.models.SongItem
import com.zionhuang.innertube.models.response.SearchResponse
import com.zionhuang.innertube.pages.SearchSummary
import com.zionhuang.innertube.pages.SearchSummaryPage
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Answers of the unfiltered search recorded in December 2026, cut to a few items of each kind. */
class SearchSummaryPageTest {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun parse(name: String) = SearchSummaryPage.fromSearchResponse(
        json.decodeFromString<SearchResponse>(javaClass.getResource("/$name.json")!!.readText())
    )

    private fun SearchSummaryPage.items(kind: SearchSummary.Kind) = summaries.single { it.kind == kind }.items

    @Test
    fun `top result without header comes first`() {
        val top = parse("search_all_song").summaries.first()
        assertEquals(SearchSummary.Kind.TOP_RESULT, top.kind)
        assertTrue((top.items.single() as SongItem).artists.any { it.name == "Churrasco e Vanera" })
    }

    @Test
    fun `loose items are grouped by kind`() {
        val page = parse("search_all_song")
        assertTrue(page.items(SearchSummary.Kind.SONGS).all { it is SongItem })
        assertTrue(page.items(SearchSummary.Kind.VIDEOS).all { it is SongItem })
        assertTrue(page.items(SearchSummary.Kind.ALBUMS).all { it is AlbumItem })
        assertTrue(page.items(SearchSummary.Kind.ARTISTS).all { it is ArtistItem })
        assertTrue(page.items(SearchSummary.Kind.PLAYLISTS).all { it is PlaylistItem })
    }

    @Test
    fun `podcast episodes are left out`() {
        val titles = parse("search_all_song").summaries.flatMap { it.items }.map { it.title }
        assertTrue(titles.none { "PODCAST" in it.uppercase() })
    }

    @Test
    fun `songs under an artist card get that artist and their duration`() {
        val top = parse("search_all_artist").summaries.first().items
        assertEquals("Marília Mendonça", (top.first() as ArtistItem).title)
        val songs = top.filterIsInstance<SongItem>()
        assertEquals(3, songs.size)
        songs.forEach {
            assertEquals(listOf("Marília Mendonça"), it.artists.map { artist -> artist.name })
            assertTrue(it.duration!! > 0)
        }
    }

    @Test
    fun `an item is not repeated`() {
        val ids = parse("search_all_artist").summaries.flatMap { it.items }.map { it.id }
        assertEquals(ids.distinct(), ids)
    }
}
