package com.zionhuang.innertube.models

import kotlinx.serialization.Serializable

/** Wraps the loose items of the unfiltered search, usually one item per section. */
@Serializable
data class ItemSectionRenderer(
    val contents: List<MusicShelfRenderer.Content>?,
)
