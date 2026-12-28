package com.zionhuang.music.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.zionhuang.music.LocalPlayerAwareWindowInsets
import com.zionhuang.music.R
import com.zionhuang.music.ui.theme.LpGold
import com.zionhuang.music.ui.theme.LpMuted

private val HeaderHeight = 104.dp

/** Aba Biblioteca (protótipo v4): título e segmentos de texto; Álbuns, Artistas e Playlists continuam aqui. */
@Composable
fun LibraryScreen(navController: NavController) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val base = LocalPlayerAwareWindowInsets.current
    val inner = remember(base) { base.add(WindowInsets(top = HeaderHeight)) }
    val segments = listOf(R.string.songs, R.string.artists, R.string.albums, R.string.playlists)

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalPlayerAwareWindowInsets provides inner) {
            when (segment) {
                0 -> LibrarySongsScreen(navController)
                1 -> LibraryArtistsScreen(navController)
                2 -> LibraryAlbumsScreen(navController)
                else -> LibraryPlaylistsScreen(navController)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        ) {
            Text(
                text = stringResource(R.string.filter_library),
                style = MaterialTheme.typography.headlineMedium,
                color = LpGold,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 0.dp)
            )
            Row(Modifier.padding(horizontal = 12.dp)) {
                segments.forEachIndexed { index, title ->
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (index == segment) FontWeight.Bold else FontWeight.Normal,
                        color = if (index == segment) LpGold else LpMuted,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { segment = index }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
