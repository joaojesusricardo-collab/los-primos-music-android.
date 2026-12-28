package com.zionhuang.innertube

import okhttp3.Call
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy

/** Puts one IP family first; the other stays as fallback for networks without it. */
class PreferredFamilyDns(private val ipv6: Boolean) : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        Dns.SYSTEM.lookup(hostname).sortedByDescending { (it is Inet6Address) == ipv6 }
}

/**
 * Fetches streams over the IP family their URL was issued to (its `ip` parameter): the bot check can
 * refuse one family and trust the other, and a URL may be refused when it is fetched from the other one.
 */
class StreamCallFactory(
    proxy: Proxy?,
    private val onForbidden: (url: String) -> Unit = {},
) : Call.Factory {
    private val ipv4Client = OkHttpClient.Builder()
        .proxy(proxy)
        .dns(PreferredFamilyDns(ipv6 = false))
        .addInterceptor { chain ->
            chain.proceed(chain.request()).also {
                if (it.code == 403) onForbidden(chain.request().url.toString())
            }
        }
        .build()
    private val ipv6Client = ipv4Client.newBuilder()
        .dns(PreferredFamilyDns(ipv6 = true))
        .build()

    override fun newCall(request: Request): Call =
        (if (request.url.queryParameter("ip")?.contains(':') == true) ipv6Client else ipv4Client).newCall(request)
}
