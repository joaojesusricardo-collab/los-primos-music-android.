package com.zionhuang.music.ui.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeUtilsTest {
    private val video = "https://i.ytimg.com/vi/BOn-sXalHxI/hqdefault.jpg?sqp=-oaymwEWCMACELQBIAQqCggAEOADGC0guwJIWg&rs=AMzJL3k"

    @Test
    fun `song covers are resized on every image host`() {
        for (host in listOf("lh3.googleusercontent.com", "yt3.googleusercontent.com")) {
            assertEquals("https://$host/abc_-1=w544-h544-p-l90-rj", "https://$host/abc_-1=w120-h120-l90-rj".resize(544, 544))
        }
    }

    @Test
    fun `square sizes keep their other parameters`() {
        assertEquals("https://yt3.googleusercontent.com/abc=s544", "https://yt3.googleusercontent.com/abc=s1200".resize(544, 544))
        assertEquals("https://yt3.ggpht.com/abc=s544-c-k-no-rj", "https://yt3.ggpht.com/abc=s88-c-k-no-rj".resize(544, 544))
    }

    @Test
    fun `a missing side keeps the proportion`() {
        assertEquals("https://lh3.googleusercontent.com/abc=w1000-h500-p-l90-rj", "https://lh3.googleusercontent.com/abc=w200-h100-l90-rj".resize(height = 500))
    }

    @Test
    fun `cover is sharp at the size it is shown`() {
        val cover = "https://yt3.googleusercontent.com/abc=w120-h120-l90-rj"
        assertEquals("https://yt3.googleusercontent.com/abc=w226-h226-p-l90-rj", cover.coverFor(144))
        assertEquals("https://yt3.googleusercontent.com/abc=w544-h544-p-l90-rj", cover.coverFor(384))
        assertEquals("https://yt3.googleusercontent.com/abc=w1080-h1080-p-l90-rj", cover.coverFor(1440))
    }

    @Test
    fun `video image changes only when the small one is not enough`() {
        assertEquals(video, video.coverFor(192))
        assertEquals("https://i.ytimg.com/vi/BOn-sXalHxI/hq720.jpg", video.coverFor(1080))
    }

    @Test
    fun `other images stay as they are`() {
        assertEquals("content://media/1", "content://media/1".coverFor(1080))
        assertEquals("https://example.com/a.jpg", "https://example.com/a.jpg".coverFor(1080))
    }
}
