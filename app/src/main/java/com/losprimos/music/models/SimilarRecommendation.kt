package com.losprimos.music.models

import com.zionhuang.innertube.models.YTItem
import com.losprimos.music.db.entities.LocalItem

data class SimilarRecommendation(
    val title: LocalItem,
    val items: List<YTItem>,
)
