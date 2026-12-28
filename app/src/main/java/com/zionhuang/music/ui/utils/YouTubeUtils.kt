package com.zionhuang.music.ui.utils

private val GoogleImage = Regex("(https://(?:lh3|yt3)\\.(?:googleusercontent|ggpht)\\.com/.+)=([^=/]*)")
private val WidthHeight = Regex("w(\\d+)-h(\\d+).*")
private val SquareSize = Regex("\\bs\\d+\\b")
private val VideoImage = Regex("https://i\\.ytimg\\.com/vi/([^/]+)/[^/]+")

private val CoverSizes = listOf(226, 544, 1080)

/** Height in pixels of the small image that YouTube gives for videos */
private const val SMALL_VIDEO_IMAGE_HEIGHT = 226

fun String.resize(
    width: Int? = null,
    height: Int? = null,
): String {
    if (width == null && height == null) return this
    val (base, params) = GoogleImage.matchEntire(this)?.destructured ?: return this
    WidthHeight.matchEntire(params)?.let { match ->
        val (currentWidth, currentHeight) = match.destructured.toList().map { it.toInt() }
        val w = width ?: (height!! * currentWidth / currentHeight)
        val h = height ?: (width!! * currentHeight / currentWidth)
        return "$base=w$w-h$h-p-l90-rj"
    }
    return "$base=${params.replaceFirst(SquareSize, "s${maxOf(width ?: 0, height ?: 0)}")}"
}

/**
 * The same cover in the smallest standard size that is sharp at [pixels], so that few versions of it are
 * downloaded and cached. Returns the URL itself for images that have no other size.
 */
fun String.coverFor(pixels: Int): String = coverIn(CoverSizes.firstOrNull { it >= pixels } ?: CoverSizes.last())

/** The same cover in every standard size, largest first. */
fun String.coverSizes(): List<String> = CoverSizes.asReversed().map { coverIn(it) }.distinct()

private fun String.coverIn(size: Int): String {
    VideoImage.matchEntire(this)?.let { match ->
        return if (size > SMALL_VIDEO_IMAGE_HEIGHT) "https://i.ytimg.com/vi/${match.groupValues[1]}/hq720.jpg" else this
    }
    val params = GoogleImage.matchEntire(this)?.groupValues?.get(2) ?: return this
    val (width, height) = WidthHeight.matchEntire(params)?.destructured?.toList()?.map { it.toInt() }
        ?: return resize(size, size)
    return if (width <= height) resize(width = size) else resize(height = size)
}
