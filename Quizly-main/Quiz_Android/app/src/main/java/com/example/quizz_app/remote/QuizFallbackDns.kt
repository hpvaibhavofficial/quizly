package com.example.quizz_app.remote

import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Uses the system resolver first; if it fails with [UnknownHostException] (e.g. EAI_NODATA on
 * some Android Private DNS / carrier setups), falls back to Google DNS-over-HTTPS using bootstrap
 * IPs so we do not depend on broken system DNS to reach the DoH endpoint.
 */
object QuizFallbackDns {

    private val dnsOverHttps: DnsOverHttps by lazy {
        val bootstrap = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
        DnsOverHttps.Builder()
            .client(bootstrap)
            .url("https://dns.google/dns-query".toHttpUrl())
            .bootstrapDnsHosts(
                InetAddress.getByName("8.8.8.8"),
                InetAddress.getByName("8.8.4.4")
            )
            .build()
    }

    val instance: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            try {
                return Dns.SYSTEM.lookup(hostname)
            } catch (e: UnknownHostException) {
                try {
                    return dnsOverHttps.lookup(hostname)
                } catch (_: Exception) {
                    throw e
                }
            }
        }
    }
}
