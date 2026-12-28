package com.zionhuang.music.utils

import coil.intercept.Interceptor
import coil.network.HttpException
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageResult
import coil.size.pxOrElse
import com.zionhuang.music.ui.utils.coverFor
import com.zionhuang.music.ui.utils.coverSizes
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.util.Collections

/**
 * Loads each cover in the size it is shown at. The URLs that YouTube gives, also the ones already saved in the
 * library, are mostly for small thumbnails.
 */
class CoverSizeInterceptor : Interceptor {
    private val missing = Collections.synchronizedSet(mutableSetOf<String>())

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val original = request.data.toString()
        val cover = original.coverFor(maxOf(chain.size.width.pxOrElse { 0 }, chain.size.height.pxOrElse { 0 }))
        if (cover == original || cover in missing) return chain.proceed(request)

        val result = chain.proceed(request.newBuilder().data(cover).build())
        if (result !is ErrorResult) return result
        if ((result.throwable as? HttpException)?.response?.code == HTTP_NOT_FOUND) {
            missing += cover
        } else {
            // Offline: any size that was already downloaded is better than none
            for (other in original.coverSizes() - cover) {
                val cached = chain.proceed(request.newBuilder().data(other).networkCachePolicy(CachePolicy.DISABLED).build())
                if (cached !is ErrorResult) return cached
            }
        }
        return chain.proceed(request)
    }
}
