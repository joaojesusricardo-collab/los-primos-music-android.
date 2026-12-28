package com.zionhuang.music.ui.screens.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.asPaddingValues
import com.zionhuang.music.LocalPlayerAwareWindowInsets
import com.zionhuang.music.R
import com.zionhuang.music.ui.theme.LpGold
import com.zionhuang.music.ui.theme.LpMuted

/** Aba Buscar: a barra de busca fica no topo (MainActivity); aqui só o título e a dica. */
@Composable
fun SearchHomeScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues())
            .padding(horizontal = 20.dp, vertical = 26.dp)
    ) {
        Text(
            text = stringResource(R.string.tab_search),
            style = MaterialTheme.typography.displaySmall,
            color = LpGold
        )
        Text(
            text = stringResource(R.string.search_songs_artists),
            style = MaterialTheme.typography.bodyLarge,
            color = LpMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
