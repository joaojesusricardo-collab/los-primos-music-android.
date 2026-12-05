package com.losprimos.music.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.losprimos.music.LocalPlayerAwareWindowInsets
import com.losprimos.music.R
import com.losprimos.music.constants.LibraryFilterKey
import com.losprimos.music.utils.rememberEnumPreference

enum class LibraryFilter(@StringRes val titleId: Int) {
    SONGS(R.string.songs),
    ARTISTS(R.string.artists),
    ALBUMS(R.string.albums),
    PLAYLISTS(R.string.playlists),
}

/**
 * Consolidated library tab: one screen, four collections behind filter chips.
 * Each collection reuses its original screen (sorting, select mode, menus,
 * FAB) unchanged; we only strip the top inset because the header and chips
 * here already occupy that space.
 */
@Composable
fun LibraryScreen(navController: NavController) {
    var filter by rememberEnumPreference(LibraryFilterKey, LibraryFilter.SONGS)
    val outerInsets = LocalPlayerAwareWindowInsets.current

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(start = 20.dp, end = 8.dp, top = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.library),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { navController.navigate("settings") }) {
                Icon(
                    painter = painterResource(R.drawable.settings),
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            LibraryFilter.entries.forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(stringResource(item.titleId)) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == item,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
        }

        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(
                LocalPlayerAwareWindowInsets provides outerInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            ) {
                Crossfade(targetState = filter, label = "libraryFilter") { current ->
                    when (current) {
                        LibraryFilter.SONGS -> LibrarySongsScreen(navController)
                        LibraryFilter.ARTISTS -> LibraryArtistsScreen(navController)
                        LibraryFilter.ALBUMS -> LibraryAlbumsScreen(navController)
                        LibraryFilter.PLAYLISTS -> LibraryPlaylistsScreen(navController)
                    }
                }
            }
        }
    }
}
