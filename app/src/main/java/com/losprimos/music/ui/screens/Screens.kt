package com.losprimos.music.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.losprimos.music.R

@Immutable
sealed class Screens(
    @StringRes val titleId: Int,
    @DrawableRes val iconId: Int,
    val route: String,
) {
    object Home : Screens(R.string.home, R.drawable.home, "home")
    object Explore : Screens(R.string.search, R.drawable.search, "explore")
    object Library : Screens(R.string.library, R.drawable.library_music, "library")

    // Legacy single-collection routes. No longer in the bottom bar (they live
    // as filters inside Library) but kept navigable for deep links.
    object Songs : Screens(R.string.songs, R.drawable.music_note, "songs")
    object Artists : Screens(R.string.artists, R.drawable.artist, "artists")
    object Albums : Screens(R.string.albums, R.drawable.album, "albums")
    object Playlists : Screens(R.string.playlists, R.drawable.queue_music, "playlists")

    companion object {
        val MainScreens = listOf(Home, Explore, Library)
    }
}
