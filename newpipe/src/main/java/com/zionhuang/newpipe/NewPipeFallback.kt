package com.zionhuang.newpipe

import com.zionhuang.innertube.models.ResponseContext
import com.zionhuang.innertube.models.response.PlayerResponse
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.TimeUnit

/**
 * Last-resort stream resolver based on NewPipeExtractor, used when the InnerTube clients
 * all fail (e.g. LOGIN_REQUIRED / bot check). Returns a synthetic [PlayerResponse] so the
 * rest of the playback code does not need to change.
 */
object NewPipeFallback {
    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val downloader = object : Downloader() {
        override fun execute(request: Request): Response {
            val body = request.dataToSend()?.toRequestBody()
            val builder = okhttp3.Request.Builder()
                .url(request.url())
                .method(request.httpMethod(), body ?: if (request.httpMethod() == "POST") ByteArray(0).toRequestBody() else null)
            request.headers().forEach { (name, values) ->
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            client.newCall(builder.build()).execute().use { response ->
                if (response.code == 429) throw ReCaptchaException("reCaptcha Challenge requested", request.url())
                return Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    response.body?.string(),
                    response.request.url.toString()
                )
            }
        }
    }

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (!initialized) synchronized(this) {
            if (!initialized) {
                NewPipe.init(downloader, Localization("pt", "BR"))
                initialized = true
            }
        }
    }

    /** Blocking. Returns null when nothing playable was found. */
    fun player(videoId: String): PlayerResponse? = runCatching {
        ensureInit()
        val info = StreamInfo.getInfo("https://www.youtube.com/watch?v=$videoId")
        val formats = info.audioStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .mapNotNull { stream ->
                val item = stream.itagItem ?: return@mapNotNull null
                val length = item.contentLength.takeIf { it > 0 } ?: return@mapNotNull null
                val mime = stream.format?.mimeType ?: return@mapNotNull null
                val bitrate = stream.bitrate.takeIf { it > 0 } ?: stream.averageBitrate
                PlayerResponse.StreamingData.Format(
                    itag = stream.itag,
                    url = stream.content,
                    mimeType = "$mime; codecs=\"${stream.codec}\"",
                    bitrate = bitrate,
                    width = null,
                    height = null,
                    contentLength = length,
                    quality = "tiny",
                    fps = null,
                    qualityLabel = null,
                    averageBitrate = stream.averageBitrate,
                    audioQuality = null,
                    approxDurationMs = null,
                    audioSampleRate = item.sampleRate,
                    audioChannels = item.audioChannels,
                    loudnessDb = null,
                    lastModified = null,
                )
            }
        if (formats.isEmpty()) return null
        PlayerResponse(
            responseContext = ResponseContext(null, null),
            playabilityStatus = PlayerResponse.PlayabilityStatus("OK", null),
            playerConfig = null,
            streamingData = PlayerResponse.StreamingData(
                formats = null,
                adaptiveFormats = formats,
                expiresInSeconds = 6 * 60 * 60 - 300,
            ),
            videoDetails = null,
        )
    }.onFailure { java.util.logging.Logger.getLogger("NewPipeFallback").warning("failed for $videoId: $it") }.getOrNull()
}
